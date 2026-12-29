package dev.eotp.core.botanical;

/** Capacities are signed ints in Botania. Scale the base once, before any lens or node bonuses. */
public final class ManaTier {
    public static final int LEVEL_ONE = 4;
    private ManaTier() {}

    public static int first(int nativeValue) {
        return (int) Math.min(Integer.MAX_VALUE, (long) nativeValue * LEVEL_ONE);
    }
}
