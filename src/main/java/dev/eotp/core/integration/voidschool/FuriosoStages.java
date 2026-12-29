package dev.eotp.core.integration.voidschool;

/** Global 60 Hz exposure indices in the approved film. End points are exclusive. */
final class FuriosoStages {
    private static final int[] CUT = {0, 50, 113, 197, 252, 309, 363, 438, 510, 858};
    static final int SCYTHE = CUT.length - 2;
    static final int FRAMES = CUT[CUT.length - 1];
    static final int PERMUTATIONS = 40320;

    private FuriosoStages() {}
    static int start(int stage) { return CUT[stage]; }
    static int end(int stage) { return CUT[stage + 1]; }

    /** A mixed-radix index selects one of 8! decks uniformly with one server RNG draw. */
    static int weapon(int deck, int step) {
        if (step < 0 || step > 8 || deck < 0 || deck >= PERMUTATIONS)
            throw new IllegalArgumentException("Invalid Furioso round");
        if (step == 8) return 8;
        int[] pool = {0, 1, 2, 3, 4, 5, 6, 7};
        for (int draw = 0; draw < step; draw++) {
            int size = pool.length - draw;
            int index = deck % size;
            deck /= size;
            pool[index] = pool[size - 1];
        }
        return pool[deck % (pool.length - step)];
    }
}
