package dev.eotp.core.botanical;

/** One illuminated flower earns one pulse per server tick, even at an intersection. */
final class GammaCharge {
    static final int CAPACITY = 6000;
    static final int PER_TICK = 50;
    private long illuminatedTick = Long.MIN_VALUE;

    int accept(long tick, int stored) {
        if (tick == illuminatedTick) return 0;
        illuminatedTick = tick;
        return Math.clamp(CAPACITY - stored, 0, PER_TICK);
    }
}
