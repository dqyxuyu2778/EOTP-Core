package dev.eotp.core.integration.resonance;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SourceResonanceTest {
    private static final ResourceLocation A = ResourceLocation.parse("test:a");
    private static final ResourceLocation B = ResourceLocation.parse("test:b");
    private static int count(SourceResonance data, long now) {
        return SourceResonance.activeTypes(data, now, BlockPos.ZERO, SourceResonance.MAX_TYPES);
    }

    @Test void sameTickActivationRefreshAndCrossChunkRange() {
        var data = new SourceResonance(new CompoundTag());
        assertTrue(data.record(new BlockPos(0, 9, 0), A, 0));
        assertEquals(0, count(data, 0));
        assertTrue(data.record(new BlockPos(-8, 0, 0), A, 0));
        assertEquals(1, count(data, 0));
        assertTrue(data.record(new BlockPos(0, 0, 8), A, 0));
        assertTrue(data.record(new BlockPos(0, 0, -8), B, 0));
        assertEquals(2, count(data, 0));
        assertEquals(1, SourceResonance.activeTypes(data, 0, BlockPos.ZERO, 1));
        assertEquals(2, count(data, 0));
        assertEquals(2, count(data, 399));
        assertFalse(data.record(new BlockPos(-8, 0, 0), A, 399));
        assertEquals(1, count(data, 400));
        assertTrue(data.record(new BlockPos(0, 0, -8), B, 400));
        assertFalse(data.record(new BlockPos(0, 0, -8), B, 400));
        assertEquals(2, count(data, 400));
        assertEquals(1, count(data, 799));
        assertEquals(0, count(data, 800));
    }

    @Test void capRatesSaveRestoreAndDimensionIsolation() {
        var data = new SourceResonance(new CompoundTag());
        var elsewhere = new SourceResonance(new CompoundTag());
        for (int i = 0; i < 9; i++) {
            assertEquals(4 << (2 * Math.min(i, 6)), SourceResonance.rate(count(data, 52)));
            data.record(new BlockPos(i, 0, 0), ResourceLocation.parse("test:source_" + i), 52);
        }
        var saved = data.save(new CompoundTag(), null);
        assertEquals(9, saved.getList("emitters", Tag.TAG_COMPOUND).size());
        var restored = new SourceResonance(saved);
        assertEquals(16384, SourceResonance.rate(count(restored, 451)));
        assertEquals(4, SourceResonance.rate(count(elsewhere, 451)));
        assertEquals(4, SourceResonance.rate(count(restored, 452)));
    }

    @Test void boundedSweepKeepsExpiredRecordsInvisibleAndEventuallyRemovesThem() {
        var data = new SourceResonance(new CompoundTag());
        for (int i = 0; i < 1024; i++) data.record(new BlockPos(i * 16, 0, 0), A, 0);
        data.sweep(400);
        data.sweep(400);
        assertEquals(1021, data.save(new CompoundTag(), null).getList("emitters", Tag.TAG_COMPOUND).size());
        for (int i = 0; i < 1024; i++)
            assertEquals(0, SourceResonance.activeTypes(data, 400, new BlockPos(i * 16, 0, 0), 6));
        assertTrue(data.record(BlockPos.ZERO, B, 400));
        assertEquals(1, count(data, 400));
        for (int tick = 401; tick <= 799; tick++) data.sweep(tick);
        assertEquals(1, data.save(new CompoundTag(), null).getList("emitters", Tag.TAG_COMPOUND).size());
        assertEquals(1, count(data, 799));
        assertEquals(0, count(data, 800));
        for (int tick = 800; tick <= 1200; tick++) data.sweep(tick);
        assertTrue(data.save(new CompoundTag(), null).getList("emitters", Tag.TAG_COMPOUND).isEmpty());
    }

    @Test void liveQueriesAgreeWithIndependentTimelineAcrossSaveAndReload() {
        record Key(BlockPos pos, ResourceLocation type) {}
        var all = new HashMap<Key, Long>();
        var random = new Random(5691);
        var data = new SourceResonance(new CompoundTag());
        for (long tick = 100; tick < 1900; tick += 3) {
            data.sweep(tick);
            var pos = new BlockPos(random.nextInt(50) - 25, random.nextInt(4), random.nextInt(50) - 25);
            var type = ResourceLocation.parse("test:t" + random.nextInt(8));
            var previous = all.put(new Key(pos, type), tick + 400);
            assertEquals(previous == null || previous <= tick, data.record(pos, type, tick));
            if (tick % 79 == 0) data = new SourceResonance(data.save(new CompoundTag(), null));
            for (int n = 0; n < 3; n++) {
                var center = new BlockPos(random.nextInt(50) - 25, 1, random.nextInt(50) - 25);
                var kinds = new HashSet<ResourceLocation>();
                for (var entry : all.entrySet())
                    if (entry.getValue() > tick && center.distSqr(entry.getKey().pos()) <= 64)
                        kinds.add(entry.getKey().type());
                for (int limit : new int[]{1, 6, 6})
                    assertEquals(Math.min(limit, kinds.size()), SourceResonance.activeTypes(data, tick, center, limit));
            }
        }
    }
}
