package dev.eotp.core.integration.revelation;

import dev.eotp.core.machine.processing.WorkCycle;
import java.util.ArrayList;
import java.util.List;

/** The machine, comparator, JEI timings and the offline signal test share these rules. */
final class RitualLogic {
    private RitualLogic() {}
    static final int WINDUP = 40;
    static final int SUCCESS_TICKS = 10;
    static final List<String> METALS = List.of("neptune", "valkyrie", "phoenix");
    static final int[] FRAMES = {601, 591, 772};
    enum Phase { IDLE, READY, RAYS, ACTIVE, DONE }
    enum Page { REVEAL, CRAFT, SUMMON }

    static int cinematic(String sigil) { return METALS.indexOf(sigil); }

    static Page page(String action) {
        return switch (action) {
            case "reveal" -> Page.REVEAL;
            case "item", "block" -> Page.CRAFT;
            case "summon" -> Page.SUMMON;
            default -> throw new IllegalArgumentException("Altar action " + action);
        };
    }
    static int duration(String action, String sigil) {
        if (page(action) == Page.REVEAL) {
            int index = cinematic(sigil);
            if (index < 0) throw new IllegalArgumentException("Missing revelation cinematic " + sigil);
            return (FRAMES[index] * 2 + 2) / 3;
        }
        return switch(sigil) {
            case "stormflash" -> 168;
            case "festive" -> 204;
            case "eots" -> 310;
            default -> 70;
        };
    }
    /** Slots 1...8 are a multiset. Empty positions are ignored but duplicate offerings are not. */
    static <T> boolean matches(T center, List<T> required, T onAltar, List<T> occupied) {
        if (!center.equals(onAltar) || required.size() != occupied.size()) return false;
        var remaining = new ArrayList<>(required);
        for (T item : occupied) if (!remaining.remove(item)) return false;
        return remaining.isEmpty();
    }

    static boolean canStart(Phase phase, Page page, boolean byHand, boolean powered) {
        return phase == Phase.READY && (byHand || (powered && page != Page.REVEAL));
    }
    static Phase running(long now, long ritualAt) {
        return now < ritualAt ? Phase.RAYS : Phase.ACTIVE;
    }
    static boolean elapsed(long now, long ritualAt, int duration) {
        return WorkCycle.due(now, ritualAt, duration);
    }
    static int comparator(Phase phase, Page page) {
        return switch (phase) {
            case IDLE -> 0;
            case READY -> page == Page.REVEAL ? 0 : 1;
            case RAYS -> 2;
            case ACTIVE -> 3;
            case DONE -> 15;
        };
    }
}
