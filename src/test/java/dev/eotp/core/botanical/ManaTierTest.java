package dev.eotp.core.botanical;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ManaTierTest {
    @Test void scalesNativeInputsExactlyOnceAndCannotOverflow() {
        assertEquals(400_000_000, ManaTier.first(100_000_000));
        assertEquals(25_600, ManaTier.first(6400));
        assertEquals(2560, ManaTier.first(640));
        assertEquals(0, ManaTier.first(0));
        assertEquals(492, ManaTier.first(123));
        assertEquals(Integer.MAX_VALUE, ManaTier.first(Integer.MAX_VALUE));
    }

    @Test void gammaDoesNotCountCrossingBeamsTwiceOrBankMissedTicks() {
        var flower = new GammaCharge();
        int stored = 0;
        for (long now = 0; now < 120; now++) {
            stored += flower.accept(now,stored);
            assertEquals(0,flower.accept(now,stored));
            assertEquals((now+1)*50, stored);
        }
        assertEquals(6000, stored);
        assertEquals(0, flower.accept(120,stored));
        assertEquals(0, flower.accept(120,0));
        assertEquals(1, flower.accept(121,5999));
        assertEquals(50, flower.accept(90000,0));
        assertEquals(50, new GammaCharge().accept(90000,0));
    }
}
