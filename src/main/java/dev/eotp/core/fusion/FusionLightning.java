package dev.eotp.core.fusion;

import net.minecraft.world.phys.Vec3;

/** Short, forked arcs on the core's own eight corner caps and eight inner contacts. */
final class FusionLightning {
    private FusionLightning() {}

    @FunctionalInterface
    interface Vertex {
        void vertex(Vec3 point, int rgb, double alpha);
    }

    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Vec3 EAST = new Vec3(1, 0, 0);
    private static final int WHITE = 0xfaffff;

    // Stable for the lifetime of one discharge, independent of frame rate and render order.
    private static long hash(long z) {
        z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
        z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
        return z ^ (z >>> 31);
    }

    private static double noise(long key) {
        return (hash(key) >>> 11) * 0x1.0p-52 - 1;
    }

    private static Vec3 contact(int id, boolean outer) {
        double side = (outer ? 7 : 5) / 16.;
        double y = (outer ? 7 : 3.5) / 16.;
        return new Vec3((id & 1) == 0 ? -side : side, (id & 2) == 0 ? -y : y,
                (id & 4) == 0 ? -side : side);
    }

    static void draw(Vertex out, FusionControl.Stage phase, double ticks, long corePos, int main, int rim) {
        if (phase != FusionControl.Stage.CRAFTING || ticks < 0 || ticks >= FusionCore.WORK_TICKS) return;
        double progress = ticks / FusionCore.WORK_TICKS;
        double strike = Math.exp(-ticks * .62);
        double peak = Math.clamp((progress - .68) / .24, 0, 1);
        double collapse = Math.clamp((progress - .93) / .07, 0, 1);
        double gain = (1 + .30 * strike + .22 * peak) * (1 - .73 * collapse);
        // Three staggered arcs feed the floating catalyst. Two more jump between outer caps.
        // Geometry is bounded per core, never multiplied by the number of attached injectors.
        for (int i = 0; i < 5; ++i) {
            boolean outer = i >= 3;
            double clock = ticks / (outer ? 4.8 : 3.6) + i * .337;
            int cycle = (int) clock;
            double age = clock - cycle;
            long key = hash(corePos + 0x632be59bd9b4e019L * (1 + cycle * 5L + i));
            int pin = (int) key & 7;
            Vec3 start = contact(pin, outer);
            Vec3 end, bend;
            double power = Math.min(1, gain * (.30 + .70 * (1 - age) * (1 - age)));
            if (outer) {
                // Bridge a single edge. The arch only extends out of the cage, never to a lens.
                int bit = 1 << (int)((key >>> 13 & 0xffff) % 3);
                end = contact(pin ^ bit, true);
                Vec3 radial = start.add(end).normalize();
                Vec3 wide = end.subtract(start).normalize().cross(radial);
                bend = radial.scale((.34 + .10 * noise(key + 1) + .12 * strike + .09 * peak)
                        * (1 - .64 * collapse)).add(wide.scale(.15 * noise(key + 2)));
                if (i == 4 && age > .72 && peak < .5) continue;
            } else {
                end = start.scale(.28 - .18 * collapse);
                bend = start.cross(UP).normalize().scale(.085 * noise(key + 1));
            }
            int color = (i & 1) == 0 ? main : rim;
            stroke(out, start, end, bend, key, outer ? 14 : 9, outer ? .073 : .049,
                    (.008 + .004 * power) * (1 + .25 * strike), power, color, true);
        }
    }

    private static void stroke(Vertex out, Vec3 start, Vec3 end, Vec3 bend, long key, int count,
                               double scatter, double radius, double power, int color, boolean branch) {
        Vec3 axis = end.subtract(start).normalize();
        Vec3 h = axis.cross(Math.abs(axis.y) < .92 ? UP : EAST).normalize();
        Vec3 v = axis.cross(h);
        Vec3 prev = start;
        double w = radius;
        for (int j = 1; j <= count; ++j) {
            double u = (double) j / count;
            double shape = 4 * u * (1 - u);
            double jitter = (.33 + .67 * shape) * scatter;
            long point = key + 11L * j;
            Vec3 next = j == count ? end : start.lerp(end, u).add(bend.scale(shape))
                    .add(h.scale(noise(point) * jitter)).add(v.scale(noise(point + 1) * jitter));
            double nextWidth = radius * (1 + .25 * noise(point + 2)) * (branch ? 1 : 1 - u * .95);
            // Crossed profiles keep a white core and a soft tinted rim from either side.
            strip(out, prev, next, h, w, nextWidth, power, color);
            strip(out, prev, next, v, w, nextWidth, power, color);
            if (branch && j == count / 2) {
                Vec3 tip = next.add(axis.scale(.10)).add(h.scale(.18 * noise(key + 3)))
                        .add(v.scale(noise(key + 5) > 0 ? .14 : -.14));
                stroke(out, next, tip, Vec3.ZERO, hash(key + 9), 5, .028, radius * .58, power * .77, color, false);
            }
            prev = next;
            w = nextWidth;
        }
    }

    private static void strip(Vertex out, Vec3 a, Vec3 b, Vec3 axis, double wa, double wb, double power, int color) {
        Vec3 s = axis.scale(wa), t = axis.scale(wb);
        Vec3 u = a.subtract(s), v = b.subtract(t), w = b.add(t), x = a.add(s);
        out.vertex(u, WHITE, power);
        out.vertex(v, WHITE, power);
        out.vertex(w, WHITE, power);
        out.vertex(x, WHITE, power);
        Vec3 ga = s.scale(5.8), gb = t.scale(5.8);
        double edge = .62 * power;
        out.vertex(a.subtract(ga), color, 0);
        out.vertex(b.subtract(gb), color, 0);
        out.vertex(v, color, edge);
        out.vertex(u, color, edge);
        out.vertex(x, color, edge);
        out.vertex(w, color, edge);
        out.vertex(b.add(gb), color, 0);
        out.vertex(a.add(ga), color, 0);
    }
}
