package dev.eotp.core.integration.creeponia;

import dev.eotp.core.integration.creeponia.fx.BlastMesh.Kind;
import dev.eotp.core.integration.creeponia.fx.HolePulse;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TntContactTest {
    private static HoleCore black(long age) {
        return HoleCore.at(Vec3.ZERO, Kind.BLACK_TNT, age);
    }

    private static HoleCore white(double x, double y, double z, long age) {
        return HoleCore.at(new Vec3(x, y, z), Kind.WHITE_TNT, age);
    }

    @Test void coresGrowIntoContactAfterDetonation() {
        assertFalse(black(0).touches(white(1, 0, 0, 0)));
        assertTrue(black(3).touches(white(1, 0, 0, 3)));
        assertTrue(black(3).touches(white(0, 1, 0, 3)));
        assertTrue(black(7).touches(white(1.875, 0, 0, 7)));
        assertTrue(black(8).touches(white(-1, 0, 1, 8)));
        assertTrue(black(9).touches(white(2.92, 0, 0, 9)));
        assertFalse(black(9).touches(white(3, 0, 0, 9)));
    }

    @Test void sameSphereAsRendererAlongEntireLifetime() {
        for (var kind : new Kind[]{Kind.BLACK_TNT, Kind.WHITE_TNT}) {
            for (int t = 0; t < kind.ticks; t++) {
                var core = HoleCore.at(new Vec3(-5, -60, 8), kind, t);
                var visible = HolePulse.of(kind, t, 0x1981);
                assertEquals(visible.radius(), core.radius(), 0);
                assertEquals(new Vec3(-5, -60 + visible.core().y(), 8), core.center());
            }
        }
    }

    @Test void noContactFromRingsBoxCornersOrFadedLight() {
        for (int age = 0; age < 42; age++) {
            assertFalse(black(age).touches(white(2.93, 0, 0, age)));
            assertFalse(black(age).touches(white(2.1, 0, 2.1, age)));
        }
        assertFalse(black(12).touches(white(0, 0, 0, 30)));
        assertFalse(black(39).touches(white(0, 0, 0, 12)));
        assertFalse(black(-1).touches(white(0, 0, 0, 12)));
        assertFalse(black(42).touches(white(0, 0, 0, 12)));
        assertFalse(black(12).touches(white(0, 0, 0, 36)));
    }

    @Test void staggeredBlastsRequireSimultaneousContact() {
        assertFalse(black(12).touches(white(1, 0, 0, 0)));
        assertTrue(black(15).touches(white(1, 0, 0, 3)));
        assertFalse(black(12).touches(white(1, 3, 0, 4)));
    }

    @Test void tangencyAndUnequalRadiiGiveTheSameContactInBothOrders() {
        HoleCore a = new HoleCore(new Vec3(-1, 10, 0), 1);
        HoleCore b = new HoleCore(new Vec3(.5, 10, 0), .5);
        assertTrue(a.touches(b));
        assertEquals(new Vec3(0, 10, 0), a.contact(b));
        assertEquals(a.contact(b), b.contact(a));
        assertFalse(a.touches(new HoleCore(new Vec3(.50001, 10, 0), .5)));
    }
}
