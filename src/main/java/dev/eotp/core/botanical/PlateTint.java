package dev.eotp.core.botanical;

/** State shared by the native plate and the native client particle packet. */
public interface PlateTint {
    void eotp$tint(int start, int end);
    int eotp$start();
    int eotp$end();
    static void blend(float[] out, int from, int to, float progress) {
        float t = Math.clamp(progress, 0F, 1F);
        for (int i=0; i<3; ++i) {
            int shift = 16 - 8*i;
            out[i] = (((from >>> shift) & 255) * (1F-t) + ((to >>> shift) & 255) * t) / 255F;
        }
    }
}
