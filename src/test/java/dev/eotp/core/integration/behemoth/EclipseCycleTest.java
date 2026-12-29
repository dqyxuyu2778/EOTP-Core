package dev.eotp.core.integration.behemoth;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EclipseCycleTest {
    @Test void playsOpeningOnceAndRepeatsEveryShotAndBothCoronaHits() {
        int opening = 0, shots = 0, corona = 0;
        for (long age = 0; age < 60 + 262L * 5; age++) {
            int t = EclipseField.Cycle.frame(age);
            if (t < 60) opening++;
            if (t >= 100 && t <= 228 && (t - 100) % 16 == 0) shots++;
            if (t == 283 || t == 291) corona++;
        }
        assertEquals(60, opening);
        assertEquals(45, shots);
        assertEquals(10, corona);
        assertEquals(1, EclipseField.Cycle.round(322));
        assertEquals(60, EclipseField.Cycle.frame(60 + 262L * 20000000));
    }

    @Test void ringsStayInFullyExpandedKeyframesAfterOpening() {
        for (long age = 64; age < 6000; age++) {
            float t = EclipseField.Cycle.orbit(age, .75f);
            assertTrue(t >= 64 && t < 205);
        }
    }
}
