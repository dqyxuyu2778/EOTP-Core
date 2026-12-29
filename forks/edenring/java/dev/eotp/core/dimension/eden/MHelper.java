package dev.eotp.core.dimension.eden;

import net.minecraft.util.RandomSource;

public final class MHelper {
    public static final float PI2 = (float) (Math.PI * 2);
    public static int randRange(int min, int max, RandomSource random) {
        return min + random.nextInt(max - min + 1);
    }
    public static double randRange(double min, double max, RandomSource random) {
        return min + random.nextDouble() * (max - min);
    }
    public static float randRange(float min, float max, RandomSource random) {
        return min + random.nextFloat() * (max - min);
    }
    public static int floor(double x) {
        return x < 0 ? (int) (x - 1) : (int) x;
    }
    public static int min(int a, int b) {
        return a < b ? a : b;
    }
    public static int min(int a, int b, int c) {
        return min(a, min(b, c));
    }
    public static int max(int a, int b) {
        return a > b ? a : b;
    }
    public static float min(float a, float b) {
        return a < b ? a : b;
    }
    public static float max(float a, float b) {
        return a > b ? a : b;
    }
    public static float max(float a, float b, float c) {
        return max(a, max(b, c));
    }
    public static int max(int a, int b, int c) {
        return max(a, max(b, c));
    }
    public static float lengthSqr(float x, float y, float z) {
        return x * x + y * y + z * z;
    }
    public static double lengthSqr(double x, double y, double z) {
        return x * x + y * y + z * z;
    }
    public static float length(float x, float y, float z) {
        return (float) Math.sqrt(lengthSqr(x, y, z));
    }
    public static double length(double x, double y, double z) {
        return Math.sqrt(lengthSqr(x, y, z));
    }
    public static float lengthSqr(float x, float y) {
        return x * x + y * y;
    }
    public static double lengthSqr(double x, double y) {
        return x * x + y * y;
    }
    public static float length(float x, float y) {
        return (float) Math.sqrt(lengthSqr(x, y));
    }
    public static double length(double x, double y) {
        return Math.sqrt(lengthSqr(x, y));
    }
    public static float dot(float x1, float y1, float z1, float x2, float y2, float z2) {
        return x1 * x2 + y1 * y2 + z1 * z2;
    }
    public static float dot(float x1, float y1, float x2, float y2) {
        return x1 * x2 + y1 * y2;
    }
    public static int getSeed(int seed, int x, int y) {
        int h = seed + x * 374761393 + y * 668265263;
        h = (h ^ (h >> 13)) * 1274126177;
        return h ^ (h >> 16);
    }
    public static int getSeed(int seed, int x, int y, int z) {
        int h = seed + x * 374761393 + y * 668265263 + z;
        h = (h ^ (h >> 13)) * 1274126177;
        return h ^ (h >> 16);
    }

    private static final net.minecraft.core.Vec3i[] RANDOM_OFFSETS = new net.minecraft.core.Vec3i[26];
    public static <T> void shuffle(T[] array, RandomSource random) {
        for (int i = 0; i < array.length; i++) {
            int i2 = random.nextInt(array.length);
            T element = array[i];
            array[i] = array[i2];
            array[i2] = element;
        }
    }
    public static net.minecraft.core.Vec3i[] getOffsets(RandomSource random) {
        final net.minecraft.core.Vec3i[] offsets = RANDOM_OFFSETS.clone();
        shuffle(offsets, random);
        return offsets;
    }

    static {
        int index = 0;
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    if (x != 0 || y != 0 || z != 0) {
                        RANDOM_OFFSETS[index++] = new net.minecraft.core.Vec3i(x, y, z);
                    }
                }
            }
        }
    }
}
