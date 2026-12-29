package dev.eotp.core.integration.voidschool;

import dev.eotp.core.integration.holy.ConvergenceWave;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

final class RealtimeEffectsTest {
    @Test
    void oneCycleLaunchesEachGateOnceInFifteenEightShotWaves() {
        var gates = new HashSet<Integer>();
        for (int wave = 0; wave < 15; wave++) {
            int delta = ArsenalTempo.volleyTick(wave + 1) - ArsenalTempo.volleyTick(wave);
            assertTrue(delta == 5 || delta == 6);
            var aim = FrontBarrage.plan(wave, List.of(new FrontBarrage.Point(4, 0, 1, 12)));
            assertEquals(1, aim.stream().filter(p -> p.id() == 4).count());
            var selected = new HashSet<FrontBarrage.Point>();
            for (int shot = 0; shot < 8; shot++) {
                int slot = VoidArsenalGeometry.slot(wave, shot);
                assertTrue(gates.add(slot));
                assertTrue(selected.add(FrontBarrage.pick(aim, slot, wave)));
            }
        }
        assertEquals(120, gates.size());
        assertEquals(85, ArsenalTempo.volleyTick(15) - ArsenalTempo.volleyTick(0));
    }

    @Test
    void outOfBoundsTargetsDoNotNarrowTheBarrage() {
        var outside = List.of(new FrontBarrage.Point(1, 0, 0, -1),
                new FrontBarrage.Point(2, 0, 0, 25), new FrontBarrage.Point(3, 12, 0, 1),
                new FrontBarrage.Point(4, 0, -7.1, 12), new FrontBarrage.Point(5, 0, 12.1, 12));
        for (int wave = 0; wave < 128; wave++) {
            var lanes = FrontBarrage.plan(wave, outside);
            assertEquals(FrontBarrage.plan(wave, List.of()), lanes);
            assertEquals(8, new HashSet<>(lanes).size());
            for (var p : lanes) {
                assertEquals(-1, p.id());
                assertTrue(FrontBarrage.contains(p.x(), p.y(), p.z()));
            }
        }
    }

    @Test
    void expandingFrontTimingsMatchTheRadiusAndDistantViewsStayStill() {
        assertEquals(0.0, ConvergenceWave.radius(-0.01));
        double previous = 0;
        for (int i = 0; i <= 320; i++) {
            double t = i / 100.0;
            double radius = ConvergenceWave.radius(t);
            assertTrue(radius >= previous);
            assertEquals(t, ConvergenceWave.arrival(radius), 0.00011);
            assertEquals(0.0, ConvergenceWave.shake(t, 52, false));
            previous = radius;
        }
        assertEquals(7.5, previous, 1e-7);
        assertEquals(previous, ConvergenceWave.radius(3.45), 1e-7);
        for (int i = 346; i <= 455; i++) {
            double radius = ConvergenceWave.radius(i / 100.0);
            assertTrue(radius <= previous && radius >= 0);
            previous = radius;
        }
        assertEquals(0.0, previous);
    }
}
