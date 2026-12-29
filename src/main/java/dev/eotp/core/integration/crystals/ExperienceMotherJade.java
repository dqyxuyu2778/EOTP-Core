package dev.eotp.core.integration.crystals;

import dev.eotp.core.EOTPCore;
import dev.shadowsoffire.apothic_enchanting.table.EnchantmentTableStats;
import dev.shadowsoffire.apothic_enchanting.util.TooltipUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;

/** Jade requests one sample for the targeted crystal. Client rendering never walks the shelf ring. */
@WailaPlugin
public final class ExperienceMotherJade implements IWailaPlugin {
    private static final ResourceLocation UID = EOTPCore.id("experience_crystal_stats");
    private static final String KEY = UID.toString();

    @Override public void register(IWailaCommonRegistration registration) {
        if (ModList.get().isLoaded("apothic_enchanting"))
            registration.registerBlockDataProvider(Data.INSTANCE, CrystalTypes.MotherBlock.class);
    }

    @Override public void registerClient(IWailaClientRegistration registration) {
        if (ModList.get().isLoaded("apothic_enchanting"))
            registration.registerBlockComponent(Display.INSTANCE, CrystalTypes.MotherBlock.class);
    }

    private static boolean experience(BlockAccessor a) {
        return a.getBlock() instanceof CrystalTypes.MotherBlock mother && "experience".equals(mother.definition.id());
    }

    private enum Data implements IServerDataProvider<BlockAccessor> {
        INSTANCE;
        @Override public ResourceLocation getUid() { return UID; }
        @Override public boolean shouldRequestData(BlockAccessor a) { return experience(a); }

        // Display only. Concurrent viewers of one mother share one short-lived response.
        // No Level, chunk or BE is reachable from the values, and growth never uses this cache.
        private record Window(long start, long generation, Long2ObjectOpenHashMap<CompoundTag> rows) {}
        private final WeakHashMap<LevelChunk, Window> windows = new WeakHashMap<>();

        @Override public void appendServerData(CompoundTag data, BlockAccessor a) {
            var pos = a.getPosition();
            if (!experience(a) || !(a.getLevel() instanceof ServerLevel level) || !level.getServer().isSameThread()
                    || !DepthGrowthRecipe.shelvesLoaded(level, pos)) return;
            var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk == null) return;
            var display = extension;
            long now = level.getGameTime(), generation = display != null ? display.serverVersion() : 0L;
            var window = windows.get(chunk);
            if (window == null || now < window.start || now - window.start >= 10 || window.generation != generation) {
                window = new Window(now, generation, new Long2ObjectOpenHashMap<>(2));
                windows.put(chunk, window);
            }
            var saved = window.rows.get(pos.asLong());
            if (saved != null) {
                data.put(KEY, saved.copy());
                return;
            }
            var row = new CompoundTag();
            if (display != null) {
                if (!display.sample(level, pos, row)) return;
            } else {
                var stats = EnchantmentTableStats.gatherStats(level, pos);
                row.putFloat("eterna", stats.tableEterna());
                row.putFloat("quanta", stats.quanta());
                row.putFloat("arcana", stats.arcana());
                row.putInt("clues", stats.clues());
            }
            window.rows.put(pos.asLong(), row.copy());
            data.put(KEY, row);
        }
    }

    private enum Display implements IBlockComponentProvider {
        INSTANCE;
        private static final int PAGE = 3;
        private CompoundTag previous;
        private long version;
        private final List<Component> header = new ArrayList<>();
        private final List<Component> details = new ArrayList<>();

        @Override public ResourceLocation getUid() { return UID; }

        @Override public void appendTooltip(ITooltip tooltip, BlockAccessor a, IPluginConfig config) {
            if (!experience(a)) return;
            tooltip.remove(JadeIds.MC_TOTAL_ENCHANTMENT_POWER);
            var row = a.getServerData().getCompound(KEY);
            if (row.isEmpty()) return;
            var display = extension;
            boolean extended = display != null && row.contains("snapshot");
            long revision = extended ? display.version() : -1;
            if (revision != version || !row.equals(previous)) {
                previous = row.copy();
                version = revision;
                header.clear();
                details.clear();
                if (extended) display.describe(row, header, details);
                else nativeLines(header, row.getFloat("eterna"), row.getFloat("quanta"),
                        row.getFloat("arcana"), row.getInt("clues"));
            }
            for (var line : header) tooltip.add(line);
            int pages = Math.ceilDiv(details.size(), PAGE);
            int page = pages > 1 && a.showDetails() ? (int) ((Util.getMillis() / 2600) % pages) : 0;
            for (int i = page * PAGE; i < Math.min(details.size(), (page + 1) * PAGE); ++i)
                tooltip.add(details.get(i));
            if (pages > 1) tooltip.add(a.showDetails() ? Component.literal((page + 1) + " / " + pages)
                    : Component.translatable("jade.eotp_core.crystal_more", details.size() - PAGE));
        }

    }

    public static void nativeLines(List<Component> rows, float eterna, float quanta, float arcana, int clues) {
        TooltipUtil.appendTableStats(new EnchantmentTableStats(eterna, quanta, arcana, clues, Set.of(), false, false),
                rows::add);
    }

    public interface Extension {
        long version();
        long serverVersion();
        boolean sample(ServerLevel level, net.minecraft.core.BlockPos pos, CompoundTag row);
        void describe(CompoundTag row, List<Component> header, List<Component> details);
    }

    private static volatile Extension extension;
    public static void registerDisplay(Extension display) {
        extension = java.util.Objects.requireNonNull(display);
    }
}
