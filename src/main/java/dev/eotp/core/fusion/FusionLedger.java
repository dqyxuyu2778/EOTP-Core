package dev.eotp.core.fusion;

import java.util.Arrays;

/** FE is conserved even when the total is not divisible by the number of injectors. */
final class FusionLedger {
    private final long cost;
    private final long[] paid;
    private long total;
    FusionLedger(long cost, int inputs, long[] saved) {
        if (cost < 0 || inputs < 1 || inputs > FusionLayout.MATERIAL_LIMIT) throw new IllegalArgumentException();
        this.cost = cost;
        this.paid = new long[inputs];
        if (saved.length == inputs) {
            for (int i = 0; i < inputs; i++) {
                paid[i] = Math.clamp(saved[i], 0L, target(i));
                total += paid[i];
            }
        }
    }
    int count() { return paid.length; }
    long cost() { return cost; }
    long target(int i) { return cost / paid.length + (i < cost % paid.length ? 1 : 0); }
    long stored(int i) { return paid[i]; }
    boolean charged() { return total == cost; }
    int percent() { return charged() ? 100 : Math.min(99,(int)(100.0 * total / cost)); }
    long[] save() { return Arrays.copyOf(paid, paid.length); }
    int accept(int i, int offered, boolean simulate) {
        if (i < 0 || i >= paid.length || offered <= 0) return 0;
        int accepted = (int)Math.min(target(i) - paid[i], offered);
        if (!simulate) {
            paid[i] += accepted;
            total += accepted;
        }
        return accepted;
    }
}
