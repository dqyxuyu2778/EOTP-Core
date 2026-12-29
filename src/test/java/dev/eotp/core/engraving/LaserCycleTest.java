package dev.eotp.core.engraving;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class LaserCycleTest {
    @Test void eachSpeedPaysForTheSameWorkWithoutRoundingTheLastTickUp() {
        int[] ticks = {100, 67, 40, 20, 4};
        for (int cards = 0; cards < ticks.length; cards++) {
            int work = 0, time = 0, cost = 0;
            int rate = LaserCycle.speed(cards);
            assertTrue(rate > 0);
            while (work < LaserCycle.STEPS) {
                int paid = Math.min(rate, LaserCycle.STEPS - work);
                work += paid;
                cost += paid * 10;
                time++;
            }
            assertEquals(ticks[cards], time);
            assertEquals(2000, cost);
        }
    }

    @Test void remainingItemsNeverGetCreatedOrDeletedByPartialNetworkInsertion() {
        for (int offered = 0; offered <= 64; offered++)
            for (long taken = 0; taken <= offered; taken++)
                assertEquals(offered, taken + LaserCycle.remaining(offered,taken));
        assertEquals(0, LaserCycle.remaining(64,Long.MAX_VALUE));
        assertEquals(64, LaserCycle.remaining(64,-1));
    }

    @Test void aSavedJobCannotJumpToCompletionOnMigration() {
        assertEquals(0, LaserCycle.fromLegacy(-20));
        assertEquals(100, LaserCycle.fromLegacy(32));
        assertEquals(196, LaserCycle.fromLegacy(63));
        assertEquals(196, LaserCycle.fromLegacy(9000));
    }
}
