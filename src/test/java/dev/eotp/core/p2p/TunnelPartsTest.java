package dev.eotp.core.p2p;

import com.rekindled.embers.api.power.IEmberCapability;
import com.rekindled.embers.power.DefaultEmberCapability;
import java.util.*;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TunnelPartsTest {
    private static final double EPS = 1e-8;

    @Test void shaftOnlyAcceptsSixEndFaces() {
        int accepted = 0;
        for (var face : Direction.values()) for (var axis : Direction.Axis.values()) {
            boolean end = ShaftLink.parallel(face, axis);
            assertEquals(Math.abs(axis.choose(face.getStepX(), face.getStepY(), face.getStepZ())) == 1, end);
            if (end) accepted++;
        }
        assertEquals(6, accepted);
    }

    @Test void allPortOrientationsKeepMagnitudeAndOpposingFacesKeepDirection() {
        for (var face : Direction.values()) {
            assertEquals(1, ShaftLink.ratio(face, face.getOpposite()));
            assertEquals(-1, ShaftLink.ratio(face, face));
            for (var second : Direction.values()) {
                assertEquals(1, Math.abs(ShaftLink.ratio(face, second)));
                assertEquals(-ShaftLink.ratio(face, second), ShaftLink.ratio(face, second.getOpposite()));
                assertEquals(ShaftLink.ratio(second, face), ShaftLink.ratio(face, second));
            }
        }
    }

    @Test void rayMarchingCountsEachRealDragonOncePerTick() {
        var hits = new BreathPulse();
        assertTrue(hits.first(22, 7));
        assertTrue(hits.first(22, 8));
        for (int i = 0; i < 100; ++i) {
            assertFalse(hits.first(22, 7));
            assertFalse(hits.first(22, 8));
        }
        assertTrue(hits.first(23, 7));
        assertTrue(hits.first(23, 8));
    }

    private static DefaultEmberCapability tank(double cap, double n) {
        var t = new DefaultEmberCapability();
        t.setEmberCapacity(cap);
        t.setEmber(n);
        return t;
    }
    @Test void emberSimulationAndPartialOutputsUseNativeFractions() {
        var a = tank(9.75, 9.5);
        var b = tank(300, 2);
        var c = tank(7, 1);
        List<IEmberCapability> all = List.of(b, c, a);
        assertEquals(7.75, EmberFlow.insert(all, 7.75, false), EPS);
        assertEquals(9.5, a.getEmber(), EPS);
        assertEquals(2, b.getEmber(), EPS);
        assertEquals(1, c.getEmber(), EPS);
        assertEquals(7.75, EmberFlow.insert(all, 7.75, true), EPS);
        assertEquals(9.75, a.getEmber(), EPS);
        assertEquals(5.75, b.getEmber(), EPS);
        assertEquals(4.75, c.getEmber(), EPS);
        assertEquals(4.75, EmberFlow.extract(c, 40, false), EPS);
        assertEquals(4.75, c.getEmber(), EPS);
        assertEquals(4.75, EmberFlow.extract(c, 40, true), EPS);
        assertEquals(0, c.getEmber(), EPS);
    }
    @Test void emberHandlesMissingFullBrokenAndNonFiniteCases() {
        var a = tank(9, 9);
        assertEquals(0, EmberFlow.insert(List.of(), 1, true));
        assertEquals(0, EmberFlow.extract(null, 1, true));
        assertEquals(0, EmberFlow.insert(List.of(a), 5, true));
        for (double bad : new double[]{-1, 0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertEquals(0, EmberFlow.insert(List.of(a), bad, true));
            assertEquals(0, EmberFlow.extract(a, bad, true));
        }
        assertEquals(9, a.getEmber(), EPS);
        var broken = new DefaultEmberCapability() {
            @Override public double addAmount(double n, boolean execute) { return Double.NaN; }
            @Override public double removeAmount(double n, boolean execute) { return Double.POSITIVE_INFINITY; }
        };
        assertEquals(0, EmberFlow.insert(List.of(broken), 1.0, true));
        assertEquals(0, EmberFlow.extract(broken, 1.0, true));
    }
    @Test void emberConservesEnergyOverManySplitLayouts() {
        var r = new Random(235);
        for (int i = 0; i < 2000; i++) {
            var sinks = new ArrayList<IEmberCapability>();
            double before = 0, free = 0;
            for (int j = r.nextInt(10); j > 0; j--) {
                double cap = r.nextDouble() * 500, n = cap * r.nextDouble();
                sinks.add(tank(cap, n));
                before += n;
                free += cap - n;
            }
            double wanted = r.nextDouble() * 550;
            double possible = EmberFlow.insert(sinks, wanted, false);
            assertEquals(Math.min(free, wanted), possible, EPS);
            assertEquals(before, sinks.stream().mapToDouble(IEmberCapability::getEmber).sum(), EPS);
            double moved = EmberFlow.insert(sinks, wanted, true);
            assertEquals(possible, moved, EPS);
            assertEquals(before + moved, sinks.stream().mapToDouble(IEmberCapability::getEmber).sum(), EPS);
            double pulled = sinks.stream().mapToDouble(c -> EmberFlow.extract(c, 501, true)).sum();
            assertEquals(before + moved, pulled, EPS);
        }
    }
}
