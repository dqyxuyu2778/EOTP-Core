package dev.eotp.core.botanical;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

/** One transient batch per server level. Nothing survives the end of a tick. */
final class CreepPairs<F, E> {
    static final int CAPACITY = 6_500 * 8;
    static final int MARKED = 3;

    static int mana(boolean firstMarked, boolean secondMarked) {
        return firstMarked || secondMarked ? MARKED : CAPACITY;
    }

    record Charge<E>(E entity, int id, String kind, double distanceSquared) {}
    record Visit<F, E>(F flower, long position, List<Charge<E>> choices) {}
    record Pair<F, E>(Visit<F, E> visit, Charge<E> first, Charge<E> second) {
        double distance() { return first.distanceSquared + second.distanceSquared; }
    }

    private long tick = Long.MIN_VALUE;
    private long closed = Long.MIN_VALUE;
    private final Map<Long, Visit<F, E>> visits = new HashMap<>();

    void offer(long now, F flower, long position, List<Charge<E>> charges) {
        if (closed == now || charges.size() < 2) return;
        if (now != tick) {
            visits.clear();
            tick = now;
        }
        var choices = new ArrayList<>(charges);
        choices.sort(Comparator.<Charge<E>>comparingDouble(Charge::distanceSquared)
                .thenComparingInt(Charge::id));
        // Repeated ticks from special soil or node acceleration still give one visit.
        visits.put(position, new Visit<>(flower, position, choices));
    }

    int settle(long now, BiPredicate<F, Charge<E>> stillValid, Consumer<Pair<F, E>> consume) {
        if (visits.isEmpty()) return 0;
        if (tick != now) {
            visits.clear();
            return 0;
        }
        closed = now;
        var claimed = new HashSet<Integer>();
        var queue = new PriorityQueue<>(Comparator.<Pair<F, E>>comparingDouble(Pair::distance)
                .thenComparingDouble(pair -> pair.second.distanceSquared)
                .thenComparingLong(pair -> pair.visit.position));
        for (var visit : visits.values()) {
            var choice = choose(visit, claimed, stillValid);
            if (choice != null) queue.add(choice);
        }
        visits.clear();
        int committed = 0;
        while (!queue.isEmpty()) {
            var offered = queue.remove();
            // A closer flower or another mod may already have taken one member.
            var available = choose(offered.visit, claimed, stillValid);
            if (available == null) continue;
            if (available.first != offered.first || available.second != offered.second) {
                queue.add(available);
                continue;
            }
            claimed.add(available.first.id);
            claimed.add(available.second.id);
            consume.accept(available);
            committed++;
        }
        return committed;
    }

    private Pair<F, E> choose(Visit<F, E> visit, Set<Integer> claimed,
                              BiPredicate<F, Charge<E>> stillValid) {
        Charge<E> first = null;
        for (var choice : visit.choices) {
            if (claimed.contains(choice.id) || !stillValid.test(visit.flower, choice)) continue;
            if (first == null) first = choice;
            else if (first.id != choice.id && !first.kind.equals(choice.kind))
                return new Pair<>(visit, first, choice);
        }
        return null;
    }
}
