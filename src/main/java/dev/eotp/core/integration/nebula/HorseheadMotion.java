package dev.eotp.core.integration.nebula;

/** Display-only clock, in ticks. No player, inventory or server state. */
final class HorseheadMotion {
    static final int PERIOD = 80;
    static final float WIDTH = 80, HEIGHT = 54, ORIGIN_X = 45, ORIGIN_Y = 33, BLOCK = 14.75f;
    static final float YAW = 23f, TILT = 15f;
    static final int SPARKS = 7;
    private HorseheadMotion() {}
    static float ease(float t, float a, float b) {
        float x = Math.clamp((t - a) / (b - a), 0f, 1f);
        return x * x * (3f - 2f * x);
    }
    static float cycle(float t) { return (float) (Math.PI * 2 * t / PERIOD); }
    static float nod(float t) { return ease(t, 14, 26) - ease(t, 30, 44); }
    static float pitch(float t) { return (float)(2 * Math.sin(2 * cycle(t)) + 12 * nod(t)); }
    static float turn(float t) { return (float)(-7 + 3 * Math.sin(cycle(t)) + 7 * nod(t)); }
    static float press(float t) { return ease(t, 17, 22) - ease(t, 23, 28); }
    static float reach(float t) { return ease(t, 5, 23) - ease(t, 29, 42); }
    static float handX(float t) { return 11.5f + 7.0f * reach(t); }
    static float handY(float t) { return 26f - 9.5f * reach(t) + (float)Math.sin(cycle(t)) * .48f; }
    static float handSize(float t) { return 1 - ease(t, 30, 44) + ease(t, 66, 77); }
    static float inputSize(float t) { return 1 - ease(t, 22, 26) + ease(t, 66, 77); }
    static float travel(float t) { return ease(t, 34, 63); }
    static float outputSize(float t) { return ease(t, 26, 32) - ease(t, 60, 67); }
    static float outX(float t) { return handX(t) + (69 - handX(t)) * travel(t); }
    static float outY(float t) {
        float p = travel(t);
        float bend = (float)Math.sin(Math.PI * p);
        return handY(t) + (25.5f - handY(t)) * p + 13f * bend + 2f * bend * bend;
    }
    static float clickY(float t) { return 10f + press(t) * 1.55f; }
    static float sparkAge(float t, int i) { return (t - 22 - (i % 3) * 1.5f) / 13f; }
    static float sparkX(float a, int i) { return 22f + (float)Math.cos(i * Math.PI * 2 / SPARKS) * (2f + a * 9f); }
    static float sparkY(float a, int i) { return 16f + (float)Math.sin(i * Math.PI * 2 / SPARKS) * (2f + a * 8f) - 3f * a; }
    static int sparkColor(int i) { return switch (i % 3) { case 0 -> 0xFFFFF5BF; case 1 -> 0xFFAEEDFF; default -> 0xFFFFB2E5; }; }
}

