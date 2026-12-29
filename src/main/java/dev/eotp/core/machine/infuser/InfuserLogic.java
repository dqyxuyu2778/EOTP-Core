package dev.eotp.core.machine.infuser;

/** Position-independent UI and server rules. Faces are ordered as on the front of the machine. */
final class InfuserLogic {
    static final int TANK_MB = 1000, CAPACITY_FE = 8000, LIMIT = 8;
    static final int ITEM = 0, FLUID = 1, POWER = 2;
    static final int OFF = 0, INPUT = 1, MATERIAL = 2, OUTPUT = 3, BOTH = 4;
    static final int REDSTONE = 64, AUTO = 65, DUMP = 66, REMOVE_SPEED = 67, REMOVE_ENERGY = 68;
    static final int CLEAR = 72, TRANSFER = 80;
    private static final int BITS = 18, MASK = (1 << BITS) - 1;
    private static final long EJECT = 1L << 36;
    static final long DEFAULTS = (INPUT | MATERIAL << 3 | OUTPUT << 9) | (1L << 21) | (63L << 24);
    private InfuserLogic() {}

    static long sanitize(long config) {
        long clean = config & ((1L << 39) - 1);
        for (int i = 0; i < 6; i++) if (mode(clean, ITEM, i) > BOTH) clean &= ~(7L << (3 * i));
        if (redstone(clean) == 3) clean &= ~(3L << 37);
        return clean;
    }
    static int mode(long config, int type, int face) {
        if (type == ITEM) return (int) (config >>> (3 * face)) & 7;
        return (int) (config >>> ((type == FLUID ? 18 : 24) + face)) & 1;
    }
    static int redstone(long config) { return (int) (config >>> 37) & 3; }
    static int destinations(long config) { return (int) (config >>> 30) & 63; }
    static boolean auto(long config) { return (config & EJECT) != 0; }
    static boolean enabled(long config, boolean powered) {
        return switch (redstone(config)) { case 1 -> powered; case 2 -> !powered; default -> true; };
    }
    static boolean outputs(long config, int face) {
        int io = mode(config, ITEM, face), routes = destinations(config);
        return auto(config) && (io == OUTPUT || io == BOTH) && (routes == 0 || (routes & (1 << face)) != 0);
    }
    static boolean allowed(int mode, int slot, boolean extracting) {
        return switch (slot) {
            case 0 -> !extracting && (mode == INPUT || mode == BOTH);
            case 1 -> !extracting && (mode == MATERIAL || mode == BOTH);
            case 2 -> extracting && (mode == OUTPUT || mode == BOTH);
            default -> false;
        };
    }
    static int faceCommand(int type, int index, boolean backwards) {
        return (type * 6 + index) + (backwards ? 18 : 0);
    }
    static long change(long config, int action) {
        if (action >= 0 && action < 36) {
            int type = action % 18 / 6, i = action % 6;
            if (type != ITEM) return config ^ (1L << ((type == FLUID ? 18 : 24) + i));
            int next = (mode(config, type, i) + (action >= 18 ? 4 : 1)) % 5;
            return (config & ~(7L << (3*i))) | (long) next << (3*i);
        }
        if (action >= TRANSFER && action < TRANSFER + 6) return config ^ (1L << (30 + action - TRANSFER));
        return switch (action) {
            case CLEAR -> config & ~((long) MASK);
            case CLEAR + FLUID -> config & ~(63L << 18);
            case CLEAR + POWER -> config & ~(63L << 24);
            case REDSTONE -> (config & ~(3L << 37)) | (long)((redstone(config) + 1) % 3) << 37;
            case AUTO -> config ^ EJECT;
            default -> config;
        };
    }
    static final int MAIN = 0, SIDES = 1, TRANSFER_TAB = 2, UPGRADES = 3, SHOW = 100;
    static boolean accept(int tab, int id) {
        return switch (tab) {
            case MAIN -> id == DUMP || id == REDSTONE;
            case SIDES -> id == AUTO || id >= 0 && id < 36 || id >= CLEAR && id <= CLEAR + POWER;
            case TRANSFER_TAB -> id == AUTO || id >= TRANSFER && id < TRANSFER + 6;
            case UPGRADES -> id == REMOVE_SPEED || id == REMOVE_ENERGY;
            default -> false;
        };
    }

    static int movable(int available, int installed, int limit, int requested, boolean compatible) {
        return compatible ? Math.max(0, Math.min(requested, Math.min(available, limit - installed))) : 0;
    }
    static int effectiveEnergy(int speed, int energy) { return Math.min(speed, energy); }
    record Rates(double speed, double power) {
        static final Rates BASE = new Rates(1,1);
        int fee(int fe) { return Math.max(1, (int) Math.ceil(fe * power)); }
    }
    static boolean canWork(boolean enabled, boolean space, int stored, int required) {
        return enabled && space && required > 0 && stored >= required;
    }
    static double advance(double progress, double speed, int duration) {
        return dev.eotp.core.machine.processing.WorkCycle.next(progress, speed, duration);
    }
}
