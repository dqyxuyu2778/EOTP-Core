package dev.eotp.core.fusion;

import static dev.eotp.core.fusion.FusionCurtain.mix;
import net.minecraft.world.phys.Vec3;

/** Detached droplets follow short ballistic paths. Small air bubbles ride on the stream surface. */
final class FusionFlecks {
    private FusionFlecks() {}
    private static final double TAU = 2 * Math.PI;

    static void draw(FusionLightning.Vertex out, FusionJuice.Path path, Vec3 eye, FusionStyle style,
                     double head, double radius, int samples) {
        int count = samples >= 36 ? 28 : samples >= 20 ? 13 : 5;
        for (int i = 0; i < count; i++) {
            double seed = i * 2.399963 + path.seed();
            double f = path.time() * (2.63 + .69 * Math.sin(seed)) / path.length() + i * .618033 + .06 * path.seed();
            double u = f - Math.floor(f);
            if (u > head - .005) continue;
            double envelope = Math.sin(Math.PI * u);
            boolean bubble = i % 3 == 0;
            double launch = .47 + .24 * Math.sin(seed * 2.74);
            double t = Math.clamp((u - launch + .34) / .60, 0., 1.);
            double arc = 4 * t * (1 - t);
            Vec3 base = path.center(u);
            double theta = seed + path.time() * .47;
            Vec3 c;
            if (bubble) {
                var toward = eye.subtract(base);
                theta = Math.atan2(toward.dot(path.v()),toward.dot(path.h())) + .81 * Math.sin(theta);
                c = base.add(path.h().scale(radius * Math.cos(theta))).add(path.v().scale(radius * Math.sin(theta)));
            } else {
                if (arc <= .001) continue;
                double fan = (.18 + .31 * (.5 + .5 * Math.cos(seed * 3.12))) * arc;
                c = base.add(path.h().scale(fan * Math.sin(theta)))
                        .add(path.v().scale(fan * Math.cos(theta) + arc * (.19 - .58 * t)));
            }
            double size = (bubble ? .182 : .22 + .139 * Math.cos(3.65 * seed)) * radius
                    * Math.min(1, 8 * (head - u)) * Math.min(1, envelope * 3) * (bubble ? 1 : Math.sqrt(arc));
            if (size < .005) continue;
            double stretch = bubble ? 1 : 1.05 + .83 * (.5 + .5 * Math.sin(2.3 * seed));
            bead(out, path, c, eye, style, size, stretch, bubble, samples >= 36 ? 7 : 5);
        }
    }

    private static void bead(FusionLightning.Vertex out, FusionJuice.Path path, Vec3 c, Vec3 eye,
                             FusionStyle style, double size, double stretch, boolean bubble, int sides) {
        Vec3 view = eye.subtract(c).normalize();
        Vec3[] prev = new Vec3[sides], next = new Vec3[sides];
        int[] before = new int[sides], after = new int[sides];
        double alpha = bubble ? .72 : .91;
        for (int j = 0; j <= 4; j++) {
            double u = Math.sin((j-2) * Math.PI * .25);
            double width = Math.sqrt(1 - u * u);
            for (int k = 0; k < sides; k++) {
                double theta = TAU * k / sides;
                Vec3 normal = path.h().scale(Math.cos(theta)*width).add(path.v().scale(Math.sin(theta)*width))
                        .add(path.axis().scale(u));
                Vec3 p = c.add(normal.scale(size)).add(path.axis().scale(size * u * (stretch - 1)));
                double sheen = Math.clamp(normal.dot(view) * .75 + normal.y * .62, 0., 1.);
                int base = mix(style.shadow(),style.secondary(),.31 + .56 * (1 - Math.abs(normal.dot(view))));
                int color = mix(base,style.highlight(),bubble ? (.90 - .84 * Math.abs(normal.dot(view))) : Math.min(1, Math.pow(sheen,4) * 1.38 + .24 * (1 - Math.abs(normal.dot(view)))));
                after[k] = color;
                next[k] = p;
            }
            if (j>0) for(int k = 0; k < sides; k++) {
                int l = (k + 1) % sides;
                out.vertex(prev[k],before[k],alpha);
                out.vertex(prev[l],before[l],alpha);
                out.vertex(next[l],after[l],alpha);
                out.vertex(next[k],after[k],alpha);
            }
            var points = prev; prev = next; next = points;
            var colors = before; before = after; after = colors;
        }
    }
}
