package dev.eotp.core.fusion;

import static dev.eotp.core.fusion.FusionCurtain.mix;
import net.minecraft.world.phys.Vec3;

/** A free liquid jet with a gravitational sag, capillary waves and a rounded head.
 * All geometry is in the core's local frame. There are no spawned particles or simulation state. */
final class FusionJuice {
    private FusionJuice() {}
    private static final double TAU = Math.PI * 2;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Vec3 NORTH = new Vec3(0, 0, -1);
    private static double sat(double x) { return Math.clamp(x, 0., 1.); }
    private static double bell(double x) { return 1 / (1 + x * x); }

    record Path(Vec3 start, Vec3 axis, Vec3 h, Vec3 v, double sag, double time, double seed, double length) {
        Vec3 center(double u) {
            double envelope = 4 * u * (1 - u);
            double wave = (u * length - time * 3.8) * 2.25 + seed;
            double sway = (.052 * Math.sin(wave * .64) + .024 * Math.cos(wave * 1.21)) * envelope;
            double gravity = -sag * (.44 + .91 * u) + .046 * Math.sin(wave * .78 + seed) + .019 * Math.cos(wave * 1.58);
            return start.scale(1 - u).add(h.scale(sway)).add(v.scale(gravity * envelope));
        }
    }
    private record Point(Vec3 p, int rgb, double alpha) {
        void emit(FusionLightning.Vertex out) { out.vertex(p, rgb, alpha); }
    }

    static void draw(FusionLightning.Vertex out, Vec3 from, Vec3 eye, FusionStyle style, int port,
                     double seconds, double age, double power, int samples) {
        double len = from.length();
        if (age <= 0 || len < .1 || samples < 1) return;
        Vec3 axis = from.reverse().scale(1 / len);
        Vec3 h = Math.abs(axis.y) > .999 ? NORTH : UP.cross(axis).normalize();
        Vec3 v = axis.cross(h);
        double seed = port * 2.575;
        double sag = Math.min(.65, len * .088) * (1 - Math.abs(axis.y));
        var path = new Path(from, axis, h, v, sag, seconds, seed, len);
        double head = sat(age / (.29 + len * .067));
        double radius = (.064 + .059 * Math.sqrt(sat(power))) * Math.min(1, age * 8);
        double speed = 3.3 + .55 * Math.sin(seed);
        double cap = Math.min(.44 * head, radius * 1.8 / len);
        int n = samples >= 36 ? 14 : samples >= 20 ? 10 : 8;
        int steps = Math.max(6, (int)Math.ceil((samples * 1.12 + Math.min(len, 6)) * head));
        Point[] ring = new Point[n], next = new Point[n];
        for (int i = 0; i <= steps + 3; i++) {
            double u = i <= steps ? (head - cap) * i / steps : head - cap + cap * (i - steps) / 3;
            Vec3 center = path.center(u);
            Vec3 look = eye.subtract(center);
            double view = Math.atan2(look.dot(v), look.dot(h));
            double wave = (len * u - speed * seconds) * 3.45 + seed;
            double corrugation = Math.sin(wave) + .48 * Math.sin(wave * 1.77 - .9) + .28 * Math.cos(wave * 3.18);
            double envelope = 4 * u * (1 - u);
            double round = i < steps ? 1 : Math.sqrt(Math.max(0, 1 - (i-steps) * (i-steps)/9.));
            double profile = (.84 + .14 * Math.cos(u * 5) + .128 * corrugation
                    + .21 * bell((u - head + cap) * len * 9)) * round;
            double r = radius * profile;
            for (int j = 0; j < n; j++) {
                double a = TAU * j / n;
                double ca = Math.cos(a), sa = Math.sin(a);
                double flute = .073 * Math.sin(3 * a + wave) + .047 * Math.cos(2 * a - wave * .62);
                double w = r * (1 + envelope * flute);
                Vec3 p = center.add(h.scale(w * ca)).add(v.scale(w * sa * (.91 + .05 * Math.cos(wave))));
                // The lower side concentrates warm transmitted light. The upper edge carries narrow moving reflections.
                double rel = a - view, c = Math.cos(rel);
                double edge = Math.pow(1 - Math.abs(c), 2);
                double curl = .13 * Math.sin(wave * .81 + a) + .045 * Math.sin(2.13 * wave);
                double sky = bell((sa - curl - .66) * 9) * (.71 + .29 * Math.sin(wave * .83));
                double streak = bell((Math.sin(rel) + .13 + curl) * 13) * (.62 + .38 * Math.cos(wave));
                double glint = sat(1.35 * sky + .80 * streak + edge * .79);
                double band = .5 + .5 * Math.sin(4 * a + wave * .71 + 2 * flute);
                int base = mix(style.shadow(),style.primary(),sat(.62 + .44 * sa + .18 * corrugation));
                base = mix(base,style.secondary(),sat(.18 + .35 * band - .32 * sa));
                int rgb = mix(base,style.highlight(),glint);
                next[j] = new Point(p, rgb, sat(.42 + .23 * band + .41 * glint + .16 * edge));
            }
            if (i > 0) for (int j = 0; j < n; j++) {
                int k = (j + 1) % n;
                ring[j].emit(out);
                ring[k].emit(out);
                next[k].emit(out);
                next[j].emit(out);
            }
            Point[] old = ring; ring = next; next = old;
        }
        FusionFlecks.draw(out, path, eye, style, head, radius, samples);
    }
}
