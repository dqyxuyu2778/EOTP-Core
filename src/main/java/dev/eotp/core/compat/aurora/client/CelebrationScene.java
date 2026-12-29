package dev.eotp.core.compat.aurora.client;

/** The Ponder world, Botania muzzle and JEI hit boxes share this projection. */
final class CelebrationScene {
    static final String SPREADER = "botania:mana_spreader";
    static final float PITCH = -15.5F, YAW = -30F;
    static final int SPREADER_SIZE = 24;
    static final int DISTANCE = 3, UNIT = 18, GROUND = 11, PERIOD = 40;
    private static final float X_STEP = UNIT * (float)Math.cos(Math.toRadians(YAW));
    private static final float Y_STEP = UNIT * (float)(Math.sin(Math.toRadians(PITCH)) * Math.sin(Math.toRadians(YAW)));
    private static final float CENTER_Y = GROUND - .5F * UNIT * (float)Math.cos(Math.toRadians(PITCH));

    // Botania places the lens at local Z=.094. The link's central gem starts at X=4.5/16.
    static final float MUZZLE = -DISTANCE + .5F - .094F;
    static final float IMPACT = 4.5F / 16F - .5F;
    static float x(float offset) { return SourcelinkPage.LINK_X + X_STEP * offset; }
    static float y(float offset) { return CENTER_Y + Y_STEP * offset; }

    static void draw(SourcelinkDiagram.Paint out, int t) {
        out.stage(SourcelinkPage.LINK_X, GROUND, UNIT);
        out.block(-DISTANCE, 0, 0, SPREADER, -1);
        out.block(0, 0, 0, SourcelinkPage.CELEBRATION.id, -1);
        int frame = t % PERIOD;
        if (frame < 21) {
            // Only decorative wisps. Never launch a client entity or tick a live mana network.
            float charge = Math.min(1, (frame + 1) / 6F);
            for (int i = 3; i >= 0; i--) {
                int flight = frame - 6 - i;
                if (flight < 0 && i > 0) continue;
                float offset = MUZZLE + (IMPACT - MUZZLE) * Math.max(0, flight) / 15F;
                out.wisp(x(offset), y(offset), (7.5F - 1.55F * i) * charge, 0x20ff20);
            }
            float head = MUZZLE + (IMPACT - MUZZLE) * Math.max(0, frame - 6) / 15F;
            out.wisp(x(head), y(head), 3.6F * charge, 0xf8fff2);
        } else if (frame < 38) {
            int age = frame - 21;
            float x = x(IMPACT), y = y(IMPACT);
            if (age < 7) {
                out.wisp(x, y, 13F - age * 1.5F, 0xffcf57);
                out.wisp(x, y, 7F - age, 0xfffbd5);
            }
            if (age > 0) {
                // Keep the tiny fireworks readable against the red crystal. Warm white heads
                // travel in front of coloured tails; no world particles survive the JEI frame.
                double radius = 1.5 + 11.5 * (1 - Math.pow(.78, age));
                float fade = Math.min(1F, (17-age) / 7F);
                for (int i = 0; i < 8; ++i) {
                    if (age >= 13 && (i & 1) != 0) continue;
                    double angle = i * Math.PI / 4;
                    float dx = (float)(radius * Math.cos(angle));
                    float dy = (float)(.77 * radius * Math.sin(angle));
                    float fall = age * age / 94F;
                    int rgb = switch (i % 4) {
                        case 0 -> 0xffa72a;
                        case 1 -> 0xf23760;
                        case 2 -> 0x16bfaa;
                        default -> 0xff6840;
                    };
                    out.wisp(x + dx*.76F, y + dy*.76F + fall, 2.45F * fade, rgb);
                    out.wisp(x + dx, y + dy + fall, 4.25F * fade, rgb);
                    if (age <= 10) out.wisp(x + dx, y + dy + fall, 1.9F, 0xfffddb);
                }
            }
        }
    }

    private CelebrationScene() {}
}
