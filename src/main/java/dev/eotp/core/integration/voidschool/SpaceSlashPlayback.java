package dev.eotp.core.integration.voidschool;

import dev.eotp.core.integration.holy.SpaceSlashTrack;
import dev.eotp.core.integration.voidschool.SpaceSlashField.P;
import java.io.IOException;
import java.io.InputStream;

/** One visual clock per cast. Playback contains no game state and never changes combat ticks. */
final class SpaceSlashPlayback {
    // The short pauses at the pressure cuts are part of the performance (60 Hz, inclusive).
    private static final int[] HOLDS = {
            53,54, 56,58, 181,183, 185,186, 191,192, 193,195, 199,201,
            278,280, 281,282, 473,474, 475,477, 479,480, 481,483, 485,489
    };

    private record Echo(int pose, int start, int end, int fade, double offset) {}
    private static final Echo[] ECHOES = {
            new Echo(26, 29, 75, 46, .16), new Echo(286, 293, 329, 37, .36),
            new Echo(319, 329, 352, 24, .75), new Echo(330, 352, 367, 23, -.46),
            new Echo(352, 367, 428, 61, -.514)
    };
    private final SpaceSlashRig blade, silhouette;

    SpaceSlashPlayback(InputStream weapon, InputStream imprint) throws IOException {
        blade = new SpaceSlashRig(weapon);
        silhouette = new SpaceSlashRig(imprint);
    }

    SpaceSlashRig.Arm arm(float time, boolean left) {
        return silhouette.arm(time, left);
    }

    static float visualTime(double time) {
        if (!(time >= 0 && time < SpaceSlashTrack.FRAMES)) return -1;
        for (int i = 0; i < HOLDS.length; i += 2) {
            if (time < HOLDS[i]) break;
            if (time < HOLDS[i+1] + 1) return HOLDS[i];
        }
        return (float) Math.min(time, SpaceSlashTrack.FRAMES - 1);
    }

    static boolean hasLens(float f) {
        return (f > 55 && f < 262) || (f > 477 && f < SpaceSlashTrack.FRAMES);
    }

    static float stab(float f) {
        int n = (int)f;
        float a = f - n;
        return SpaceSlashTrack.stab(n) * (1-a) + SpaceSlashTrack.stab(n+1) * a;
    }

    static float burst(float f) {
        int n = (int)f;
        float a = f - n;
        return SpaceSlashTrack.burst(n) * (1-a) + SpaceSlashTrack.burst(n+1) * a;
    }

    P tip(float f) {
        return blade.point(Math.clamp(f,181,187),1,-33.5,2.973,0);
    }

    void draw(double rawFrame, SpaceSlashRig.Sink out, P eye, boolean showBodyEcho) {
        float f = visualTime(rawFrame);
        if (f < 0) return;
        // Do not freeze the held model several blocks behind the live, moving player during the dash.
        blade.draw((float)rawFrame, out);
        SpaceSlashField.draw(f, blade, out, eye, true);
        for (Echo echo : ECHOES) {
            if (f >= echo.start && f < echo.end) {
                drawEcho(echo, f, out, eye, showBodyEcho);
                break;
            }
        }
    }

    // An untextured pose imprint and a ghost edge. Neither the preview actor nor its skin is loaded.
    private void drawEcho(Echo cut, float f, SpaceSlashRig.Sink out, P eye, boolean showBodyEcho) {
        P right = (Math.abs(eye.y()) > .999 ? SpaceSlashField.Z : SpaceSlashField.Y).cross(eye).unit();
        P p = eye.mul(-.401).move(right, cut.offset);
        int flag = Math.round(f*100) | ((20|128)<<16);
        double fade = (cut.start == 29 ? 23 : 31) * (1.0 - (f-cut.start)/cut.fade);
        out.beginPass(SpaceSlashField.HAZE);
        SpaceSlashRig.Sink ghost = new SpaceSlashRig.Sink() {
            @Override public void beginPass(int material) {}
            @Override public void vertex(float x, float y, float z, int rgb, float u, float v) {
                float luma = (((rgb>>16)&255)+((rgb>>8)&255)+(rgb&255))/765f;
                int opacity = (int)Math.max(1, fade * (luma+.36));
                out.vertex((float)(x+p.x()), (float)(y+p.y()), (float)(z+p.z()),
                        flag | (opacity<<24), luma, y);
            }
        };
        if (showBodyEcho) silhouette.draw(cut.pose, ghost);
        blade.draw(cut.pose, ghost);
    }
}
