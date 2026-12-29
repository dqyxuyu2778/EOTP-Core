package dev.eotp.core.p2p;

import java.util.HashSet;
import java.util.Set;

/** A cone can sample the same input more than once; distinct dragons are separate native contacts. */
final class BreathPulse {
    private final Set<Integer> dragons = new HashSet<>();
    private long tick = Long.MIN_VALUE;

    boolean first(long now, int entity) {
        if (now != tick) {
            dragons.clear();
            tick = now;
        }
        return dragons.add(entity);
    }
}
