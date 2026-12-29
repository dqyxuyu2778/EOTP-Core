package dev.eotp.core.integration.stardust;

import static dev.eotp.core.integration.stardust.CrystalCycle.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

final class ResonanceTest {
    private static final BlockPos ORIGIN = new BlockPos(-15, 95, 255);
    private static final BlockPos[] AT = {ORIGIN.west(3), ORIGIN.above(3), ORIGIN.below(3), ORIGIN.east(3)};
    private static class Field implements World {
        int room = 4000, deposits, reads, draws;
        boolean liquid = true;
        boolean busy;
        final Map<BlockPos,String> input = new HashMap<>();
        Field() { for (int i = 0; i < 4; i++) input.put(AT[i], MATURE.get(i)); }
        @Override public boolean roomFor(int n) { return room >= n; }
        @Override public boolean hasSource(BlockPos p) { return liquid && ORIGIN.below().equals(p); }
        @Override public String loadedMature(BlockPos p) { ++reads; return input.get(p); }
        @Override public boolean commitBatch(List<BlockPos> targets, int n) {
            if (busy || !liquid || room < n) return false;
            for (int i = 0; i < 4; i++) assertEquals(MATURE.get(i), input.get(targets.get(i)));
            targets.forEach(input::remove);
            deposits += n;
            room -= n;
            return true;
        }
        @Override public void consumeSourceIfUnchanged(BlockPos p) {
            assertEquals(ORIGIN.below(),p);
            liquid = false;
        }
        boolean run(int time, int result) {
            return check(time, ORIGIN, this, () -> { draws++; return result; });
        }
    }

    @Test void oneSetAndOneSourceRollEveryTwentyTicks() {
        int used = 0;
        for (int draw = 0; draw < 20; draw++) {
            Field f = new Field();
            f.input.put(ORIGIN.north(), MATURE.get(1));
            for (int t = 0; t < 20; t++) assertFalse(f.run(t,draw));
            assertEquals(0, f.reads);
            assertTrue(f.run(20,draw));
            assertEquals(Map.of(AT[1],MATURE.get(1)), f.input);
            assertEquals(100,f.deposits);
            assertFalse(f.run(40,draw));
            assertEquals(1,f.draws);
            if (!f.liquid) used++;
        }
        assertEquals(1,used);
    }

    @Test void missingImmatureOrOutOfBoundsNeverCommits() {
        assertEquals(341, new HashSet<>(OFFSETS).size());
        for (int i = 0; i < 4; i++) {
            for (String wrong : List.of("minecraft:amethyst_cluster","eotp_core:crystal_bud/taro/large",
                    "eternal_starlight:blooming_red_starlight_crystal_cluster", "eotp_core:budding_black_sugar", "unloaded")) {
                Field f = new Field();
                f.input.put(AT[i],wrong);
                assertFalse(f.run(20,0));
                assertEquals(4,f.input.size());
                assertEquals(0,f.draws);
            }
            for (int side = 0; side < 3; side++) for (int dx : new int[]{-4, 4}) {
                Field f = new Field();
                f.input.put(ORIGIN.offset(side==0?dx:0, side==1?dx:0, side==2?dx:0), f.input.remove(AT[i]));
                assertFalse(f.run(40,1));
            }
            for (int x : new int[]{-3,3}) for (int y : new int[]{-3,3}) for (int z : new int[]{-3,3}) {
                Field f = new Field();
                f.input.put(ORIGIN.offset(x,y,z), f.input.remove(AT[i]));
                assertTrue(f.run(20,2));
            }
        }
    }

    @Test void fullTankOrLostClaimNeverConsumes() {
        Field f = new Field();
        f.liquid = false;
        assertFalse(f.run(20,0));
        f.liquid = true;
        f.room = 99;
        assertFalse(f.run(40,0));
        assertEquals(0,f.reads);
        f.room = 100;
        f.busy = true;
        assertFalse(f.run(60,0));
        assertTrue(f.liquid);
        assertEquals(4,f.input.size());
        assertEquals(0,f.draws);
        f.busy = false;
        assertTrue(f.run(80,0));
        assertEquals(0,f.room);
        assertFalse(f.liquid);
    }

    @Test void rollbackIfAnyCellOrTheDepositIsRejected() {
        for (int fail = 0; fail <= 5; fail++) {
            int at = fail;
            var removed = new ArrayList<Integer>();
            var attempts = new AtomicInteger();
            assertEquals(fail == 5, commitAll(4, i -> i != at && removed.add(i),
                    i -> assertEquals(i,removed.removeLast().intValue()),
                    () -> { attempts.incrementAndGet(); return at != 4; }));
            assertEquals(fail >= 4 ? 1 : 0, attempts.get());
            assertEquals(fail == 5 ? 4 : 0, removed.size());
        }
    }

    @Test void burstPacketsKeepAllCoordinatesAndCrystalKinds() {
        for (BlockPos p : OFFSETS) for (int i = 0; i < MATURE.size(); i++) {
            int id = eventId(i,p.getY()), arg = eventParam(p.getX(),p.getZ());
            assertTrue(validEvent(id,arg));
            assertTrue(id <= 255 && arg <= 255);
            assertNotEquals(SOURCE_FLASH,id);
            assertEquals(i,(id>>>3)-1);
            assertEquals(ORIGIN.offset(p), fromEvent(ORIGIN,id,arg));
            Vec3 start = p.getCenter(), end = new Vec3(.5,.725,.5);
            assertTrue(mote(start,end,i,13).distanceTo(end)<1e-8);
            assertTrue(Double.isFinite(mote(start,end,i,7).lengthSqr()));
        }
        assertFalse(validEvent(40,0));
        assertFalse(validEvent(8,63));
        assertFalse(validEvent(15,0));
    }
}
