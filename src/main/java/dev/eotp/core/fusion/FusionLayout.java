package dev.eotp.core.fusion;

import java.util.List;
import java.util.stream.IntStream;

/** Geometry shared by JEI, the LDLib2 screen and the offline layout tests. All coordinates are GUI pixels. */
public final class FusionLayout {
    public static final int WIDTH = 164, HEIGHT = 111;
    public static final int CORE_X = 74, INPUT_Y = 24, OUTPUT_Y = 70;
    public static final int SCREEN_W = 176, SCREEN_H = 236, CENTER_X = SCREEN_W / 2, CENTER_Y = 76;
    public static final int MATERIAL_LIMIT = 54;
    public static final int INVENTORY_X = CENTER_X - 81, CRAFT_X = CENTER_X - 40;
    private FusionLayout() {}

    public record Point(int x, int y) {}
    public record Entry(int index, int side, int column, int x, int y) {}
    public static final int LABEL_Y = 5, ENERGY_Y = 91, COST_Y = 101;
    public record Rail(int left, int top, int width, int height) {}
    public static final Rail CENTRAL = new Rail(72,22,20,66);
    private static final List<Rail> TWO = List.of(new Rail(12,2,20,107), new Rail(132,2,20,107));
    private static final List<Rail> FOUR = List.of(new Rail(23,2,18,107), new Rail(3,2,18,107),
                                                   new Rail(123,2,18,107), new Rail(143,2,18,107));
    /** Count excludes the catalyst. Storage order follows the DE recipe indices. */
    public static List<Rail> rails(int count) {
        if (count < 1 || count > MATERIAL_LIMIT) throw new IllegalArgumentException("Invalid injector count");
        return count <= 12 ? TWO : FOUR;
    }
    public static boolean scroll(int count) { return count > 24; }
    public static List<Entry> jei(int count) {
        List<Rail> bank = rails(count);
        int columns = bank.size();
        int last = (count-1) / columns;
        int pitch = last == 0 ? 0 : 84 / last;
        int top = last == 0 ? 47 : 5;
        return IntStream.range(0,count).mapToObj(i -> {
            int col = i % columns;
            var rail = bank.get(col);
            int x = rail.left() + (rail.width() - 16)/2;
            return new Entry(i, Integer.signum(x - CORE_X), col, x, top + (i/columns)*pitch);
        }).toList();
    }
    // The 176 px chassis has room for two banks per side. Six rows each.
    // Subsequent pairs occupy 21 px per side, never wider than 302 at 54 materials.
    private static int banks(int count) {
        if (count < 0 || count > MATERIAL_LIMIT) throw new IllegalArgumentException("Invalid injector count");
        return Math.ceilDiv(count, 12);
    }
    public static int margin(int count) { return Math.max(0, banks(count) - 2) * 21; }
    public static int screenWidth(int count) { return SCREEN_W + 2 * margin(count); }

    /** Each input is a 16x16 world-injector view. Its bounds include no real inventory slots. */
    public static Point gui(int i, int count) {
        if (i < 0 || i >= count) throw new IllegalArgumentException("Invalid injector index");
        int cols = banks(count) * 2;
        int col = i % cols, row = i / cols;
        int radius = cols == 2 ? 63 : 51 + 21 * (col / 2);
        int height = (count + cols - 1 - col) / cols;
        return new Point(screenWidth(count) / 2 - 8 + (col % 2 == 0 ? radius : -radius),
                         CENTER_Y - 8 + (2 * row - height + 1) * (height == 6 ? 9 : 11));
    }
}
