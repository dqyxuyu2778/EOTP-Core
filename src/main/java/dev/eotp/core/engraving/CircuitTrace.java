package dev.eotp.core.engraving;

import java.util.BitSet;
import java.util.List;
import java.util.Set;

/** 5x5 socket lattice. Physical incisions are undirected, the laser keeps its separate stroke order. */
public final class CircuitTrace {
    public static final int SIZE = 5, POINTS = SIZE * SIZE, FINISH = POINTS * POINTS;
    public enum Result { IGNORED, ADDED, COMPLETE, BROKEN }

    private final Set<Integer> target;
    private final BitSet cuts = new BitSet(FINISH);
    private boolean broken;

    private CircuitTrace(Set<Integer> target) { this.target = target; }
    public static CircuitTrace freehand() { return new CircuitTrace(null); }
    public static CircuitTrace board(Set<Integer> allowed) {
        if (allowed.isEmpty()) throw new IllegalArgumentException("Missing board drawing");
        return new CircuitTrace(Set.copyOf(allowed));
    }

    public int count() { return cuts.cardinality(); }
    public int[] edges() { return cuts.stream().toArray(); }
    public boolean complete() { return !broken && target != null && count() == target.size(); }
    public boolean matches(Set<Integer> drawing) {
        return !broken && count() == drawing.size() && drawing.stream().allMatch(cuts::get);
    }
    static int edge(int a, int b) { return Math.min(a, b) * POINTS + Math.max(a, b); }

    /** Returns zero for a segment that cannot be walked along the lattice. */
    static int step(int a, int b) {
        if (a < 0 || a >= POINTS || b < 0 || b >= POINTS || a == b) return 0;
        int dx = b % SIZE - a % SIZE;
        int dy = b / SIZE - a / SIZE;
        if (dx != 0 && dy != 0 && Math.abs(dx) != Math.abs(dy)) return 0;
        return Integer.signum(dx) + SIZE * Integer.signum(dy);
    }

    public Result connect(int a, int b) {
        if (broken || complete() || a == b || a < 0 || a >= POINTS || b < 0 || b >= POINTS) return Result.IGNORED;
        int step = step(a, b);
        if (step == 0) return target == null ? Result.IGNORED : fail();
        int before = count();
        for (int v = a; v != b; v += step) {
            int id = edge(v, v + step);
            if (target != null && !target.contains(id)) return fail();
            cuts.set(id);
        }
        if (complete()) return Result.COMPLETE;
        return before == count() ? Result.IGNORED : Result.ADDED;
    }

    private Result fail() {
        broken = true;
        cuts.clear();
        return Result.BROKEN;
    }

    /** Validate an entire snapshot before restoring it. A forged completion flag alone never qualifies. */
    public boolean restore(int[] ids, boolean engraved) {
        if (broken || !cuts.isEmpty() || ids.length > 72) return false;
        var verified = new BitSet(FINISH);
        for (int id : ids) {
            int a = id / POINTS, b = id % POINTS;
            if (id < 0 || a >= b || step(a, b) != b - a || verified.get(id)
                    || (target != null && !target.contains(id))) return false;
            verified.set(id);
        }
        if (engraved != (target != null && verified.cardinality() == target.size())) return false;
        cuts.or(verified);
        return true;
    }
}
