package dev.eotp.core.fusion;

/** Palettes are resolved once at startup. No resource lookups or JSON parsing during rendering. */
record FusionStyle(Mode mode, int primary, int secondary, int highlight, int shadow) {
    enum Mode { AURORA, PEARL, JUICE, SPECTRAL, PRISM, COLOUR_TRIPLET }
    int ring() { return mode == Mode.PEARL ? highlight : primary; }
    int accent() { return highlight; }
}

