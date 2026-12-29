package dev.eotp.core.optical.client;

import static dev.eotp.core.optical.VeilOptics.*;
import static java.lang.Math.*;

/**
 * Two folded, unequal shock fronts and grains carried by their illuminated rims.
 * Local +Y runs from the emitter to the real end of the section. All vertices
 * use OpticalRays' existing depth-tested emissive buffer, without a particle queue.
 */
public final class VeilFilaments {
    private static final double TURN = 2 * PI;

    private VeilFilaments() {}

    public static void draw(BeamGeometry.Sink sink, float length, float tick, boolean layered) {
        if (!(length > .001f && length <= 128) || !Float.isFinite(tick)) return;
        double clock = (tick % 120.0) / 120;
        int steps = min(288, max(6, (int)ceil(length * 10)));
        double scale = min(1, 36.0 / length);
        Row a = new Row(), b = new Row();
        for (int lane = 0; lane < 2; lane++) {
            boolean blue = lane == 0;
            int color = blue ? CYAN : CORAL;
            int light = blue ? ICE : PEACH;
            int shade = blue ? 0x277DB3 : 0xBC395D;
            a.sample(0, length, clock, scale, lane, layered);
            for (int i = 1; i <= steps; i++) {
                double y = (double)length * i / steps;
                b.sample(y, length, clock, scale, lane, layered);
                // The veil fades along its inside edge. Its outer edge has two fine strands.
                face(sink, a, b, -1.00, -.05, shade, color, 6, layered ? 52 : 83, false);
                face(sink, a, b, -.97, -.84, shade, color, 76, 154, false);
                face(sink, a, b, -.16, .16, color, color, 188, 230, false);
                face(sink, a, b, -.08, .08, light, light, 212, 230, true);
                Row old = a;
                a = b;
                b = old;
            }
            int count = min(48, max(2, (int)ceil(length * (blue ? 1.8 : 1.3))));
            for (int i = 0; i < count; i++) {
                double h = (i + .23 + .37 * lane) / count + clock * (blue ? 2 : 1);
                double y = (h - floor(h)) * length;
                a.sample(y, length, clock, scale, lane, layered);
                double age = min(y, length - y);
                if (age <= .005) continue;
                double beat = .5 + .5 * cos(i * 7.43 - clock * TURN * 3);
                double offset = (.013 + .033 * sin(i * 2.23 + clock * TURN)) * a.fade;
                double width = min(age * .36, (.009 + .016 * beat) * a.fade);
                double x = a.x + a.u * offset, z = a.z + a.v * offset;
                double tail = min(age, width * (2 + beat * 3));
                // Crossed quads stay visible edge-on and remain wholly inside this section.
                for (int k = 0; k < 2; k++) {
                    double dx = width * (k == 0 ? a.u : -a.v), dz = width * (k == 0 ? a.v : a.u);
                    vertex(sink, x, y - tail, z, color | 0x29000000);
                    vertex(sink, x - dx, y, z - dz, light | 0xEE000000);
                    vertex(sink, x, y + width * 1.1, z, 0xFFF9FFFF);
                    vertex(sink, x + dx, y, z + dz, light | 0xEE000000);
                }
            }
        }
    }

    private static final class Row {
        double x, y, z, u, v, width, fade, opacity;

        void sample(double at, float length, double clock, double scale, int lane, boolean layered) {
            y = at;
            fade = min(1, min(y, length - y) / .41);
            double q = y * scale, time = TURN * clock;
            double wave = q * 2.13 - time * 2 + lane * 1.53;
            double angle = q * .87 - time + lane * PI + .29 * sin(wave) + .11 * sin(wave * 2);
            double radius = (layered ? .218 : .158) + .035 * sin(wave + .97) + .015 * sin(wave * 2);
            x = fade * radius * cos(angle);
            z = fade * radius * sin(angle);
            double fold = angle + .83 + .45 * cos(wave);
            u = cos(fold);
            v = sin(fold);
            width = fade * (.071 + .018 * cos(wave)) * (lane == 0 ? 1 : .81);
            opacity = (.88 + .12 * sin(wave * 2)) * min(1, fade * 2);
        }

        void edge(BeamGeometry.Sink sink, double d, int rgb, int alpha, boolean cross) {
            double r = width * d;
            vertex(sink, x + r * (cross ? -v : u), y, z + r * (cross ? u : v),
                    ((int)(alpha * opacity) << 24) | rgb);
        }
    }

    private static void face(BeamGeometry.Sink sink, Row a, Row b, double low, double high,
                             int start, int end, int alpha, int beta, boolean cross) {
        a.edge(sink, low, start, alpha, cross);
        b.edge(sink, low, start, alpha, cross);
        b.edge(sink, high, end, beta, cross);
        a.edge(sink, high, end, beta, cross);
    }

    private static void vertex(BeamGeometry.Sink s, double x, double y, double z, int rgba) {
        s.vertex((float)x, (float)y, (float)z, rgba);
    }
}
