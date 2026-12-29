package dev.eotp.core.botanical;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PlateTintTest {
    @Test void clientUsesTheNativeProgressWithoutChangingItsRange() {
        float[] rgb = new float[3];
        PlateTint.blend(rgb, 0x0000FF, 0xFF0080, -.5F);
        assertArrayEquals(new float[] {0, 0, 1}, rgb, .0001F);
        PlateTint.blend(rgb, 0x0000FF, 0xFF0080, .5F);
        assertArrayEquals(new float[] {.5F, 0, 191.5F/255F}, rgb, .0001F);
        PlateTint.blend(rgb, 0x0000FF, 0xFF0080, 2F);
        assertArrayEquals(new float[] {1, 0, 128F/255F}, rgb, .0001F);
    }
}
