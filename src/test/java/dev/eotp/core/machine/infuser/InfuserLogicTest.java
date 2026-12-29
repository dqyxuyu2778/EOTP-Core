package dev.eotp.core.machine.infuser;

import static dev.eotp.core.machine.infuser.InfuserLogic.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class InfuserLogicTest {
    @Test void defaultAccessIsScopedAndUnconfiguredFacesAreClosed() {
        assertEquals(INPUT, mode(DEFAULTS, ITEM, 0));
        assertEquals(MATERIAL, mode(DEFAULTS, ITEM, 1));
        assertEquals(OUTPUT, mode(DEFAULTS, ITEM, 3));
        for (int i = 0; i < 6; i++) {
            if (i != 0 && i != 1 && i != 3) assertEquals(OFF, mode(DEFAULTS, ITEM, i));
            assertEquals(i == 3 ? 1 : 0, mode(DEFAULTS, FLUID, i));
            assertEquals(1, mode(DEFAULTS, POWER, i));
            assertFalse(outputs(DEFAULTS, i));
        }
    }
    @Test void channelEditsAreIsolatedReversibleAndSurviveSanitization() {
        long state = change(change(DEFAULTS, AUTO), REDSTONE);
        for (int ch = 0; ch < 3; ch++) {
            for (int face = 0; face < 6; face++) {
                int forward = faceCommand(ch, face, false), backward = faceCommand(ch, face, true);
                int count = ch == ITEM ? 5 : 2;
                long start = state;
                for (int k = 0; k < count; k++) {
                    long next = change(state, forward);
                    assertEquals((1 + mode(state, ch, face)) % count, mode(next, ch, face));
                    assertEquals(state, change(next, backward));
                    for (int a = 0; a < 3; a++) for (int b = 0; b < 6; b++)
                        if (a != ch || b != face) assertEquals(mode(state, a, b), mode(next, a, b));
                    assertEquals(next, sanitize(next));
                    state = next;
                }
                assertEquals(start, state);
            }
            long cleared = change(state, CLEAR + ch);
            for (int a = 0; a < 3; a++) for (int b = 0; b < 6; b++)
                assertEquals(a == ch ? 0 : mode(state, a, b), mode(cleared, a, b));
        }
        assertEquals(state, change(state, Integer.MIN_VALUE));
        assertEquals(state, change(state, Integer.MAX_VALUE));
        assertEquals(0, redstone(sanitize(-1L)));
        assertEquals(0, mode(sanitize(-1L), ITEM, 2));
    }
    @Test void automationNeverSeesPowerItemsOrInstalledUpgrades() {
        for (int mode = OFF; mode <= BOTH; mode++) {
            for (int slot = 0; slot < 8; slot++) {
                assertEquals(slot == 2 && (mode == OUTPUT || mode == BOTH), allowed(mode, slot, true));
                assertEquals(slot == 0 && (mode == INPUT || mode == BOTH) ||
                        slot == 1 && (mode == MATERIAL || mode == BOTH), allowed(mode, slot, false));
            }
        }
    }
    @Test void autoOutputHonorsBothTheItemChannelAndOptionalDestinations() {
        long flags = change(DEFAULTS, AUTO);
        assertTrue(outputs(flags, 3));
        flags = change(flags, TRANSFER + 0);
        assertFalse(outputs(flags, 3));
        assertFalse(outputs(flags, 0));
        flags = change(change(flags, faceCommand(ITEM, 0, false)), faceCommand(ITEM, 0, false));
        assertTrue(outputs(flags, 0));
        flags = change(flags, TRANSFER + 3);
        assertTrue(outputs(flags, 3));
        assertTrue(outputs(flags, 0));
        assertFalse(outputs(change(flags, AUTO), 3));
        assertEquals(0, destinations(change(change(flags, TRANSFER + 3), TRANSFER + 0)));
    }
    @Test void redstoneOnlyPaysWhenTheMachineCanAdvance() {
        long high = change(DEFAULTS, REDSTONE), low = change(high, REDSTONE);
        assertTrue(enabled(DEFAULTS, true) && enabled(DEFAULTS, false));
        assertTrue(enabled(high, true) && !enabled(high, false));
        assertTrue(enabled(low, false) && !enabled(low, true));
        assertEquals(DEFAULTS, change(low, REDSTONE));
        assertFalse(canWork(enabled(low, true), true, 50, 20));
        assertFalse(canWork(true, false, 50, 20));
        assertFalse(canWork(true, true, 19, 20));
        assertTrue(canWork(true, true, 20, 20));
        assertFalse(canWork(true, true, 20, 0));
        assertEquals(20, Rates.BASE.fee(20));
        assertEquals(21, new Rates(3, 1.03).fee(20));
        assertEquals(200, advance(198, 9, 200));
        assertEquals(3.75, advance(1.25, 2.5, 20));
    }
    @Test void uninstallationNeverConvertsOneKindOfUpgradeIntoAnother() {
        assertEquals(1, movable(8, 0, 64, 1, true));
        assertEquals(0, movable(8, 3, 64, 1, false));
        assertEquals(0, movable(8, 8, LIMIT, 8, true));
        assertEquals(2, movable(5, 6, LIMIT, 8, true));
        assertEquals(0, movable(5, 9, LIMIT, 8, true));
        assertEquals(0, movable(0, 3, 64, 1, true));
        for (int s = 0; s <= LIMIT; s++) for (int e = 0; e <= LIMIT; e++) {
            assertEquals(e <= s ? e : s, effectiveEnergy(s, e));
        }
    }
    @Test void menuOnlyAcceptsActionsFromTheRightPanel() {
        assertTrue(accept(UPGRADES, REMOVE_SPEED) && accept(UPGRADES, REMOVE_ENERGY));
        assertTrue(accept(MAIN, DUMP) && accept(MAIN, REDSTONE));
        for (int panel = 0; panel <= UPGRADES; panel++) {
            assertFalse(accept(panel, -1));
            assertFalse(accept(panel, SHOW));
            assertFalse(accept(panel, Integer.MAX_VALUE));
            assertEquals(panel == MAIN, accept(panel, DUMP));
            assertEquals(panel == UPGRADES, accept(panel, REMOVE_ENERGY));
            assertEquals(panel == TRANSFER_TAB || panel == SIDES, accept(panel, AUTO));
            for (int i = 0; i < 6; i++) {
                assertEquals(panel == TRANSFER_TAB, accept(panel, TRANSFER + i));
                assertEquals(panel == SIDES, accept(panel, faceCommand(POWER, i, true)));
            }
        }
    }
}
