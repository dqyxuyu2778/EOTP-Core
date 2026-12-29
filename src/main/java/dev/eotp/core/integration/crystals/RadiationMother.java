package dev.eotp.core.integration.crystals;

import dev.eotp.core.EOTPCore;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Cola keeps the normal budding behavior. Radiation is sampled once per ticking chunk, not per rock. */
final class RadiationMother extends CrystalTypes.MotherBlock {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, EOTPCore.MOD_ID);
    // Transient and server-only. No chunk tickets, block entities, or persisted timestamps.
    private static final Supplier<AttachmentType<Tracker>> TRACKER = ATTACHMENTS.register(
            "crystal_exposure", () -> AttachmentType.builder(Tracker::new).build());

    RadiationMother(CrystalCatalog.Mother definition) {
        super(definition);
    }

    static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
        NeoForge.EVENT_BUS.addListener(RadiationMother::tickLevel);
        NeoForge.EVENT_BUS.addListener(RadiationMother::unload);
    }

    void watch(ServerLevel level, BlockPos pos) {
        level.getData(TRACKER).chunks.computeIfAbsent(ChunkPos.asLong(pos), ignored -> new Exposure(this))
                .place(pos, level.getGameTime());
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!old.is(this) && level instanceof ServerLevel server) watch(server, pos);
    }

    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!next.is(this) && level instanceof ServerLevel server) {
            Tracker tracker = server.getExistingDataOrNull(TRACKER);
            if (tracker != null) tracker.remove(pos);
        }
        super.onRemove(state, level, pos, next, moved);
    }

    private static void unload(ChunkEvent.Unload event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk)) return;
        Tracker tracker = level.getExistingDataOrNull(TRACKER);
        if (tracker != null) tracker.chunks.remove(chunk.getPos().toLong());
    }

    private static void tickLevel(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !level.tickRateManager().runsNormally()) return;
        Tracker tracker = level.getExistingDataOrNull(TRACKER);
        if (tracker != null && !tracker.chunks.isEmpty()) tracker.tick(level);
    }

    /** Earliest valid time is bounded by both uninterrupted irradiation and each placement. */
    static final class Exposure {
        final RadiationMother source;
        final LinkedHashMap<BlockPos, Long> placed = new LinkedHashMap<>();
        private RadiationRecipe active;
        private long last = Long.MIN_VALUE;
        private long since;

        Exposure(RadiationMother source) { this.source = source; }

        void place(BlockPos pos, long now) {
            placed.putIfAbsent(pos.immutable(), now);
        }

        void sample(long now, RadiationRecipe rule, List<Change> ready) {
            if (rule == null) {
                active = null;
                return;
            }
            if (rule != active || now != last + 1) since = now;
            active = rule;
            last = now;
            if (now - since + 1 < rule.duration()) return;
            // Positions are in placement order. A newly added neighbour cannot borrow time.
            for (var entry : placed.entrySet()) {
                if (now - entry.getValue() < rule.duration()) break;
                ready.add(new Change(entry.getKey(), entry.getValue(), rule));
            }
        }
    }

    record Change(BlockPos pos, long placedAt, RadiationRecipe rule) {
        boolean stillValid(Exposure window) {
            return window != null && window.source == rule.mother()
                    && window.placed.getOrDefault(pos, Long.MAX_VALUE) == placedAt;
        }
    }

    static final class Tracker {
        final Long2ObjectOpenHashMap<Exposure> chunks = new Long2ObjectOpenHashMap<>();
        final List<Change> ready = new ArrayList<>();
        private RecipeManager.CachedCheck<RadiationRecipe.Site, RadiationRecipe> lookup;

        void remove(BlockPos pos) {
            long key = ChunkPos.asLong(pos);
            var window = chunks.get(key);
            if (window == null) return;
            window.placed.remove(pos);
            if (window.placed.isEmpty()) chunks.remove(key);
        }

        void tick(ServerLevel level) {
            long now = level.getGameTime();
            if (lookup == null) lookup = RecipeManager.createCheck(RadiationRecipe.TYPE.get());
            var it = chunks.long2ObjectEntrySet().fastIterator();
            while (it.hasNext()) {
                var entry = it.next();
                long key = entry.getLongKey();
                var window = entry.getValue();
                var chunk = level.shouldTickBlocksAt(key) ? level.getChunkSource()
                        .getChunkNow(ChunkPos.getX(key), ChunkPos.getZ(key)) : null;
                double ambient = chunk == null ? 0 : NuclearCraft.ambient(chunk);
                RadiationRecipe recipe = ambient > 0 && Double.isFinite(ambient)
                        ? lookup.getRecipeFor(new RadiationRecipe.Site(window.source, ambient), level)
                            .map(RecipeHolder::value).orElse(null)
                        : null;
                window.sample(now, recipe, ready);
            }
            // Replacements synchronously run onRemove and can also cause neighbour changes.
            for (var change : ready) {
                var pos = change.pos();
                if (!change.stillValid(chunks.get(ChunkPos.asLong(pos)))) continue;
                var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
                if (chunk == null || !chunk.getBlockState(pos).is(change.rule().mother())) {
                    remove(pos);
                    continue;
                }
                level.setBlockAndUpdate(pos, change.rule().result().defaultBlockState());
            }
            ready.clear();
        }
    }

    private static final class NuclearCraft {
        static double ambient(LevelChunk chunk) {
            var source = com.nred.nuclearcraft.radiation.RadiationHelper.getRadiationSource(chunk);
            return source == null ? 0 : source.getRadiationLevel();
        }
    }
}
