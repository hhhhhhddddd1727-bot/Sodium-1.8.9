package me.jellysquid.mods.sodium.lithium;

/**
 * High-performance vector, coordinate packing, and distance math routines from Lithium.
 * Avoids expensive square roots, floating-point casts, and object allocations in hot loops.
 */
public class LithiumMath {

    public static double distanceSq(double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        double dz = z1 - z2;
        return dx * dx + dy * dy + dz * dz;
    }

    public static boolean isWithinDistanceSq(double x1, double y1, double z1, double x2, double y2, double z2, double maxDistSq) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        double dz = z1 - z2;
        return (dx * dx + dy * dy + dz * dz) <= maxDistSq;
    }

    public static int manhattanDistance(int x1, int y1, int z1, int x2, int y2, int z2) {
        return Math.abs(x1 - x2) + Math.abs(y1 - y2) + Math.abs(z1 - z2);
    }

    public static int fastFloor(double value) {
        int i = (int) value;
        return value < (double) i ? i - 1 : i;
    }

    public static int clamp(int val, int min, int max) {
        return val < min ? min : (val > max ? max : val);
    }

    public static float clampFloat(float val, float min, float max) {
        return val < min ? min : (val > max ? max : val);
    }

    /**
     * Bit-packs a 3D block coordinate into a single 64-bit primitive long key.
     * Prevents BlockPos object allocations in internal caches.
     */
    public static long packBlockPos(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (y & 0xFFF) << 26) | (long) (z & 0x3FFFFFF);
    }

    public static int unpackX(long packed) {
        return (int) (packed >> 38);
    }

    public static int unpackY(long packed) {
        return (int) (packed << 26 >> 52);
    }

    public static int unpackZ(long packed) {
        return (int) (packed << 38 >> 38);
    }
}
