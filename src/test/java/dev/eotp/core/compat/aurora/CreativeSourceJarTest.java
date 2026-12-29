package dev.eotp.core.compat.aurora;

import java.util.HashSet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CreativeSourceJarTest {
    @Test void everyTypeOwnsAUniqueBlockStateAndIngredient() {
        var keys = new HashSet<>();
        var states = new HashSet<>();
        assertNull(SpecialSource.byState(0));
        for (var type : SpecialSource.values()) {
            assertTrue(keys.add(type.id));
            assertTrue(states.add(type.jarState));
            assertTrue(type.jarState > 0 && type.jarState <= SpecialSource.maxJarState());
            assertSame(type, SpecialSource.byState(type.jarState));
        }
        assertEquals(SpecialSource.typeCountIncludingOrdinary(), keys.size() + 1);
    }

    @Test void onlyTheChosenTypeIsInfinite() {
        for (var type : SpecialSource.values()) {
            var tank = AuroraTank.creative(null, type);
            assertFalse(tank.acceptsExternalSpecial());
            assertFalse(tank.canExtract());
            assertFalse(tank.canReceive());
            assertEquals(1_000_000, tank.physicalCapacity());
            assertEquals(0, tank.getSourceCapacity());
            tank.setSource(1_000);
            assertEquals(0, tank.getSource());
            assertEquals(0, tank.receiveSource(1, false));
            assertEquals(0, tank.extractSource(1, false));
            for (var other : SpecialSource.values()) {
                tank.restore(other, 24);
                assertEquals(0, tank.receive(other, 50, false));
                assertEquals(other == type ? 1_000_000 : 0, tank.extract(other, 1_000_000, true));
                for (int i = 0; i < 3; i++)
                    assertEquals(other == type ? 1_000_000 : 0, tank.extract(other, 1_000_000, false));
                assertSame(type, tank.kind());
                assertEquals(tank.physicalCapacity(), tank.specialAmount());
            }
            tank.restore(null, 0);
            assertSame(type, tank.kind());
            assertEquals(0, tank.extract(type, -1, false));
            assertEquals(Integer.MAX_VALUE, tank.extract(type, Long.MAX_VALUE, true));
        }
    }

    @Test void ordinaryJarsRemainFinite() {
        var jar = new AuroraTank(null, false);
        assertEquals(10000, jar.physicalCapacity());
        assertTrue(jar.acceptsExternalSpecial());
        assertEquals(10000, jar.receive(SpecialSource.STEAM, Long.MAX_VALUE, true));
        jar.restore(SpecialSource.BUBBLE, 130);
        assertEquals(130, jar.extract(SpecialSource.BUBBLE, 500, true));
        assertEquals(0, jar.extract(SpecialSource.STEAM, 500, true));
        jar.restore(null, 0);
        assertNull(jar.kind());
        assertEquals(10000, jar.getSourceCapacity());
        assertEquals(20000, new AuroraTank(null, true).physicalCapacity());
    }
}
