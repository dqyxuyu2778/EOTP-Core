package dev.eotp.core.dimension.eden;

final class LayerOptions {
    final float distance, scale;
    final float coverage = 0.9999F - 0.5F * 2;
    final int minY, maxY;
    LayerOptions(float distance, float scale, int variation) {
        this.distance = distance;
        this.scale = scale;
        this.minY = 128 - variation;
        this.maxY = 128 + variation;
    }
}
