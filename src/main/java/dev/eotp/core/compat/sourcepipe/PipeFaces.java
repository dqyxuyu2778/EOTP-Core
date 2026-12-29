package dev.eotp.core.compat.sourcepipe;

import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

/** Immutable mesh snapshot. The packed key is not a blockstate and never stores a network handle. */
final class PipeFaces {
    static final ModelProperty<Integer> APPEARANCE = new ModelProperty<>();
    private PipeFaces() {}

    // Face slots follow Direction.ordinal(), each encoded as a PipeMode ordinal.
    static int key(int connectedMask, int modes, int pipeMask) {
        int bits = 0;
        for (int f = 0; f < 6; f++) {
            int b = 1 << f;
            int mode = (connectedMask & b) == 0 ? PipeMode.NONE.ordinal()
                    : (pipeMask & b) != 0 ? PipeMode.NORMAL.ordinal() : modes >>> (2 * f) & 3;
            bits |= mode << (2 * f);
        }
        return bits;
    }

    static PipeMode mode(int key, Direction face) { return PipeMode.decode(key >>> (face.ordinal() * 2)); }
    static ModelData data(int key) { return ModelData.builder().with(APPEARANCE, key & 4095).build(); }
}
