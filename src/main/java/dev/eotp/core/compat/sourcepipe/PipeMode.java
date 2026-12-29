package dev.eotp.core.compat.sourcepipe;

/** Order follows Mekanism's ConnectionType. Connections to another pipe ignore I/O unless disabled. */
public enum PipeMode {
    NORMAL(true, true), PUSH(false, true), PULL(true, false), NONE(false, false);

    private static final PipeMode[] ORDER = values();
    public final boolean input;
    public final boolean output;

    PipeMode(boolean input, boolean output) {
        this.input = input;
        this.output = output;
    }

    public PipeMode next() { return decode(ordinal() + 1); }
    static PipeMode decode(int bits) { return ORDER[bits & 3]; }
}
