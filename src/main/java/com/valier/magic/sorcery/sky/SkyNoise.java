package com.valier.magic.sorcery.sky;

/**
 * The sky spread: how good a spot is for gathering starlight, 0..1, smooth across the land. Two layers of value noise
 * (cells of 64 and 16 blocks), seeded by the sky seed only, so clients can show it with the Resonating Wand.
 */
public final class SkyNoise {

    private SkyNoise() {}

    public static double spread(long skySeed, int x, int z) {
        double v = 0.7 * layer(skySeed, x, z, 64) + 0.3 * layer(skySeed ^ 0x5DEECE66DL, x, z, 16);
        // Stretch the middle a little, so very good and very bad spots both exist.
        v = (v - 0.5) * 1.6 + 0.5;
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }

    private static double layer(long seed, int x, int z, int cell) {
        int cx = Math.floorDiv(x, cell), cz = Math.floorDiv(z, cell);
        double fx = (x - cx * (double) cell) / cell, fz = (z - cz * (double) cell) / cell;
        double sx = fx * fx * (3 - 2 * fx), sz = fz * fz * (3 - 2 * fz);
        double a = corner(seed, cx, cz), b = corner(seed, cx + 1, cz), c = corner(seed, cx, cz + 1),
            d = corner(seed, cx + 1, cz + 1);
        double top = a + (b - a) * sx, bottom = c + (d - c) * sx;
        return top + (bottom - top) * sz;
    }

    private static double corner(long seed, int cx, int cz) {
        long z = seed ^ (cx * 0x9E3779B97F4A7C15L) ^ (cz * 0xC2B2AE3D27D4EB4FL);
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z = z ^ (z >>> 31);
        return (z >>> 11) * 0x1.0p-53;
    }
}
