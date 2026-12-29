package dev.eotp.core.integration.resonance;

import com.hollingsworth.arsnouveau.common.block.tile.SourcelinkTile;
import java.util.HashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArraySet;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.saveddata.SavedData;

public final class SourceResonance extends SavedData {
    public static final int RADIUS = 8;
    public static final int DURATION = 400;
    private record Emitter(BlockPos pos, ResourceLocation type) {}
    private static final ResourceLocation BLUE_CLOUD = ResourceLocation.fromNamespaceAndPath("aether", "blue_aercloud");
    public static final int MAX_TYPES = 6;
    // Each SavedData belongs to one dimension and event kind. Only position/count pairs
    // live here, never a world, controller, FE reservation or capability.
    private final Long2ObjectLinkedOpenHashMap<Map<Emitter, Long>> chunks = new Long2ObjectLinkedOpenHashMap<>();
    private final Long2IntOpenHashMap samples = new Long2IntOpenHashMap();
    private long sampleTick;
    private int sampleLimit;
    private int sweepRemaining;
    private int sweepBatch;
    private int sweepInterval;
    private long nextSweep;
    private static final Factory<SourceResonance> FACTORY = new Factory<>(SourceResonance::new,
            (tag, provider) -> new SourceResonance(tag));

    private SourceResonance() {}
    SourceResonance(CompoundTag tag) {
        for (var item : tag.getList("emitters", Tag.TAG_COMPOUND)) {
            var entry = (CompoundTag) item;
            var type = ResourceLocation.tryParse(entry.getString("type"));
            if (type != null) put(BlockPos.of(entry.getLong("pos")), type, entry.getLong("until"));
        }
    }

    private Long put(BlockPos pos, ResourceLocation type, long until) {
        return chunks.computeIfAbsent(ChunkPos.asLong(pos), key -> new HashMap<>())
                .put(new Emitter(pos.immutable(), type), until);
    }

    // Write and determine freshness in a single lookup. Extending an already live
    // emitter cannot change the current tick's count. A newly active source can change it immediately.
    boolean record(BlockPos pos, ResourceLocation type, long now) {
        long until = now + DURATION;
        Long previous = put(pos, type, until);
        boolean fresh = previous == null || previous <= now;
        if (fresh && sampleTick == now) samples.clear();
        if (previous == null || previous != until) setDirty();
        return fresh;
    }

    private static SourceResonance at(ServerLevel level, String name) {
        var data = level.getDataStorage().computeIfAbsent(FACTORY, name);
        data.sweep(level.getGameTime());
        return data;
    }

    // Rotate through chunks instead of visiting all of this dimension's records in
    // one tick. Expiration is checked on every query even before physical removal.
    void sweep(long now) {
        if (chunks.isEmpty() || now < nextSweep) return;
        if (sweepRemaining == 0) {
            // Keep one pass's budget stable even if most of its chunks expire.
            sweepRemaining = chunks.size();
            sweepBatch = 1 + (sweepRemaining - 1) / DURATION;
            sweepInterval = Math.max(1, DURATION / sweepRemaining);
        }
        int budget = Math.min(sweepRemaining, sweepBatch);
        sweepRemaining -= budget;
        nextSweep = now + sweepInterval;
        for (int i = 0; i < budget; i++) {
            long key = chunks.firstLongKey();
            var bucket = chunks.getAndMoveToLast(key);
            if (bucket.values().removeIf(until -> until <= now)) setDirty();
            if (bucket.isEmpty()) chunks.remove(key);
        }
    }

    public static int produce(SourcelinkTile tile, int amount) {
        int before = tile.getSource();
        int result = tile.addSource(amount);
        if (tile.getSource() > before) produced(tile);
        return result;
    }

    public static void produced(BlockEntity tile) {
        if (!(tile.getLevel() instanceof ServerLevel level)) return;
        var data = at(level, "eotp_source_resonance");
        data.record(tile.getBlockPos(), BuiltInRegistries.BLOCK.getKey(tile.getBlockState().getBlock()), level.getGameTime());
    }

    public static int output(ServerLevel level, BlockPos center) {
        return rate(sourceTypes(level, center));
    }

    public static int rate(int types) {
        return 4 << (2 * types);
    }

    public static int sourceTypes(ServerLevel level, BlockPos center) {
        return activeTypes(at(level, "eotp_source_resonance"), level.getGameTime(), center, MAX_TYPES);
    }

    public static boolean recordBlueBounce(ServerLevel level, BlockPos pos) {
        var data = at(level, "eotp_blue_aercloud_bounces");
        return data.record(pos, BLUE_CLOUD, level.getGameTime());
    }

    public static boolean recentlyBounced(ServerLevel level, BlockPos center) {
        return activeTypes(at(level, "eotp_blue_aercloud_bounces"), level.getGameTime(), center, 1) > 0;
    }

    static int activeTypes(SourceResonance data, long now, BlockPos center, int limit) {
        if (data.chunks.isEmpty()) return 0;
        if (data.sampleTick != now || data.sampleLimit != limit) {
            data.samples.clear();
            data.sampleTick = now;
            data.sampleLimit = limit;
        }
        long key = center.asLong();
        int sample = data.samples.getOrDefault(key, -1);
        if (sample >= 0) return sample;
        int count = data.countTypes(now, center, limit);
        // Bound memory even if an unusually large number of controllers is observed.
        if (data.samples.size() >= 256) data.samples.clear();
        data.samples.put(key, count);
        return count;
    }

    private int countTypes(long now, BlockPos center, int limit) {
        // Bounce queries need only one match. No empty sets for idle machines.
        ObjectArraySet<ResourceLocation> types = null;
        for (int x = (center.getX()-RADIUS) >> 4; x <= (center.getX()+RADIUS) >> 4; x++) {
            for (int z = (center.getZ()-RADIUS) >> 4; z <= (center.getZ()+RADIUS) >> 4; z++) {
                var bucket = chunks.get(ChunkPos.asLong(x,z));
                if (bucket == null) continue;
                for (var entry : bucket.entrySet()) {
                    var emitter = entry.getKey();
                    if (entry.getValue() > now && center.distSqr(emitter.pos()) <= RADIUS * RADIUS) {
                        if (limit == 1) return 1;
                        if (types == null) types = new ObjectArraySet<>(limit);
                        types.add(emitter.type());
                        if (types.size() == limit) return limit;
                    }
                }
            }
        }
        return types == null ? 0 : types.size();
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        var entries = new ListTag();
        chunks.values().forEach(bucket -> bucket.forEach((emitter, until) -> {
            var entry = new CompoundTag();
            entry.putLong("pos", emitter.pos().asLong());
            entry.putString("type", emitter.type().toString());
            entry.putLong("until", until);
            entries.add(entry);
        }));
        tag.put("emitters", entries);
        return tag;
    }
}
