package dev.eotp.core.compat.emberae;

/** AE uses integer milli-Ember units; the native Ember capability uses doubles. */
public final class EmberAmounts {
    public static final int UNITS_PER_EMBER = 1000;
    public static final long INTERFACE_CAPACITY = 24_000L * UNITS_PER_EMBER;
    private EmberAmounts() {}
    public static long fromNative(double amount) {
        if (!Double.isFinite(amount) || amount <= 0) return 0;
        // Round to the nearest unit first, then compare in native units. Multiplication alone
        // can put exact milli-Ember values (e.g. 1.001) just below their integer boundary.
        long units = Math.round(amount * UNITS_PER_EMBER);
        if (units > 0 && toNative(units) > amount) units--;
        return units;
    }
    public static double toNative(long amount) { return Math.max(0,amount) / (double)UNITS_PER_EMBER; }
}
