package dev.eotp.core.engraving;

/** Pure job decision, shared by scheduling and commit. A bad pair is charged once and then interlocked. */
final class LaserCycle {
    // Retain the former cycle size only for converting paid progress in old chunks.
    static final int TICKS = 64;
    static final int STEPS = 200;
    static int fromLegacy(int ticks) { return Math.clamp(ticks, 0, TICKS - 1) * STEPS / TICKS; }
    static int speed(int cards) {
        return switch (cards) {
            case 1 -> 3;
            case 2 -> 5;
            case 3 -> 10;
            case 4 -> 50;
            default -> 2;
        };
    }
    static int remaining(int offered, long accepted) {
        return offered - (int)Math.clamp(accepted, 0L, (long)offered);
    }
    enum Job { WAIT, PROCESS, MISMATCH }
    private LaserCycle() {}

    static Job decide(CircuitPattern pattern, String board, String silicon,
                      boolean outputEmpty, boolean canStack, boolean fault) {
        if (fault || pattern == null || board == null || silicon == null) return Job.WAIT;
        if (!pattern.board().equals(board) || !pattern.silicon().equals(silicon)) {
            return outputEmpty ? Job.MISMATCH : Job.WAIT;
        }
        return outputEmpty || canStack ? Job.PROCESS : Job.WAIT;
    }
}
