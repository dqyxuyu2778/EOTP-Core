package dev.eotp.core.fusion;

/**
 * Palette-driven curtains in injector-to-core coordinates. The original two
 * presets share the same folds, timing and sample budget.
 */
final class FusionCurtain {
    private FusionCurtain() {}

    private static final double[] HEIGHT = {-.15, -.021, 0, .03, .16, .41, .79, 1.11};
    private static final double[] WEIGHT = {0, .17, .96, .53, .38, .26, .11, 0};

    @FunctionalInterface
    interface Vertex {
        void put(double u, double across, double up, int rgb, double alpha);
    }

    static int mix(int a, int b, double f) {
        double g = 1. - f;
        return ((int)((a >> 16 & 255) * g + (b >> 16 & 255) * f) << 16)
                | ((int)((a >> 8 & 255) * g + (b >> 8 & 255) * f) << 8)
                | (int)((a & 255) * g + (b & 255) * f);
    }

    private static double smooth(double lo, double hi, double x) {
        double f = Math.clamp((x - lo) / (hi - lo), 0., 1.);
        return f * f * (3 - 2 * f);
    }

    private record Column(double u, double x, double y, double slope, double height,
                          int body, int hem, double intensity) {
        void emit(Vertex out, int row) {
            double h = HEIGHT[row];
            out.put(u, x + slope * h, y + height * h, row == 2 ? hem : body, intensity * WEIGHT[row]);
        }
    }

    static void draw(Vertex out, FusionStyle style, int index, double t, double head,
                     double tail, double amount, int steps) {
        double lo = Math.max(tail, 0), hi = Math.min(1, head);
        if (hi - lo < .002 || amount <= 0 || steps < 1) return;
        boolean pearl = style.mode() == FusionStyle.Mode.PEARL;
        double ph = index * 2.575, tr = t * 2.8 - ph;
        for (int layer = 0; layer < 2; layer++) {
            Column prev = null;
            for (int i = 0; i <= steps; i++) {
                double u = lo + (hi - lo) * i / steps;
                double env = Math.pow(Math.max(0, Math.sin(Math.PI * u)), .83);
                double phi = u * 10.8 - t * 3.5 + ph;
                double drift = (Math.sin(phi) + .30 * Math.sin(u * 20 - t * 5 + 1.2 + ph)) * env * .29;
                double vert = env * (.11 + .24 * Math.sin(6.8 * u - t * 2.4 + ph) + .086 * Math.sin(phi * 2));
                double strength = smooth(head, head - .118, u) * smooth(tail, tail + .135, u)
                        * (.71 + .28 * Math.pow(Math.cos(7.1 * u - 3.4 * t + ph), 4)) * amount;
                double low = (.64 + .36 * Math.sin(u * 9.7 - t * 3 + ph)) * env;
                double height = (.07 + (1.14 * env + 1.24 * low) * (.84 + .16 * Math.sin(16 * u - tr * 1.2)))
                        * (layer == 0 ? .94 : .69);
                double pitch = Math.sin(5.4 * u - 1.82 * t + ph + 2.33 * layer) * .41;
                double x = drift * (1 - 1.75 * layer) + (layer == 0 ? -.14 : .12) * env;
                double y = vert * (1 - 1.6 * layer) - (.235 - .18 * layer) * env;
                double blend = .5 + .5 * Math.sin(7 * u - tr + 1.5);
                int body, hem;
                if (pearl) {
                    // A pink foreground veil, deeper iris folds and a single pearl edge.
                    body = layer == 0 ? mix(style.secondary(), style.highlight(), .24 * blend)
                            : mix(style.primary(), style.secondary(), .34 * blend);
                    hem = mix(body, style.highlight(), layer == 0 ? .77 : .40);
                } else {
                    body = layer == 0 ? mix(style.primary(), style.secondary(), blend)
                            : mix(style.highlight(), style.shadow(), blend);
                    hem = body;
                }
                var cur = new Column(u, x, y, pitch * height, height, body, hem, strength);
                if (prev != null) {
                    for (int j = 1; j < HEIGHT.length; j++) {
                        prev.emit(out, j - 1);
                        cur.emit(out, j - 1);
                        cur.emit(out, j);
                        prev.emit(out, j);
                    }
                }
                prev = cur;
            }
        }
    }
}

