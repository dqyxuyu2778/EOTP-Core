package dev.eotp.core.compat.chemlib;

/** Logical coordinates at one third of ChemLib's native texture resolution. */
record TableLayout(int left, int top, float scale) {
    static final int WIDTH = 504, HEIGHT = 264, CELL = 28;

    static TableLayout fit(int width, int height) {
        float zoom = Math.min(1f, Math.min(Math.max(1, width - 12) / (float) WIDTH,
                Math.max(1, height - 36) / (float) HEIGHT));
        return new TableLayout(Math.round((width - WIDTH * zoom) / 2),
                Math.round((height + 14 - HEIGHT * zoom) / 2), zoom);
    }

    /** Numbered display positions are independent of the element's atomic number. */
    static Slot slot(int n) {
        if (n < 1 || n > 118) throw new IllegalArgumentException("Table slot " + n);
        if (n < 3) return new Slot(n == 1 ? 0 : 17 * CELL, 0);
        if (n < 19) {
            int period = (n - 3) / 8, col = (n - 3) % 8;
            return new Slot((col < 2 ? col : col + 10) * CELL, (period + 1) * CELL);
        }
        if (n < 55) return new Slot((n - 19) % 18 * CELL, (3 + (n - 19) / 18) * CELL);
        int row = (n - 55) / 32, col = (n - 55) % 32;
        if (col >= 2 && col < 17) return new Slot(col * CELL, 208 + row * CELL);
        return new Slot((col < 2 ? col : col - 14) * CELL, (5 + row) * CELL);
    }

    boolean contains(Slot slot, int mouseX, int mouseY) {
        double x = (mouseX - left) / scale - slot.x;
        double y = (mouseY - top) / scale - slot.y;
        return x >= 0 && x < CELL && y >= 0 && y < CELL;
    }

    record Slot(int x, int y) {}
}
