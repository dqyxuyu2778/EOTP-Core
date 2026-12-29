package dev.eotp.core.integration.voidschool;

import java.util.HashSet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FuriosoStagesTest {
    @Test void everyRoundIsAUniquePermutationWithTheScytheLast() {
        var orders = new HashSet<Integer>();
        for (int deck = 0; deck < FuriosoStages.PERMUTATIONS; deck++) {
            int mask = 0;
            int order = 0;
            for (int step = 0; step < 8; step++) {
                int weapon = FuriosoStages.weapon(deck, step);
                assertTrue(weapon >= 0 && weapon < 8);
                mask |= 1 << weapon;
                order = (order << 3) | weapon;
            }
            assertEquals(255, mask);
            assertTrue(orders.add(order));
            assertEquals(8, FuriosoStages.weapon(deck, 8));
        }
        assertEquals(40320, orders.size());
    }
}
