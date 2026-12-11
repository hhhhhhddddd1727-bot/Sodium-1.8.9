package me.jellysquid.mods.sodium.render;

import me.jellysquid.mods.sodium.config.SodiumConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.util.BlockPos;

public class MemoryOptimizer {
    private static final ThreadLocal<BlockPos.MutableBlockPos> POOLED_POS = new ThreadLocal<BlockPos.MutableBlockPos>() {
        @Override
        protected BlockPos.MutableBlockPos initialValue() {
            return new BlockPos.MutableBlockPos(0, 0, 0);
        }
    };

    private static long lastGcTime = 0;
    private static long allocatedMemoryMb = 0;
    private static long maxMemoryMb = 0;
    private static long freeMemoryMb = 0;
    private static int memoryUsagePercent = 0;

    public static BlockPos.MutableBlockPos getPooledPos(int x, int y, int z) {
        if (!SodiumConfig.memoryAllocReducer) {
            return new BlockPos.MutableBlockPos(x, y, z);
        }
        BlockPos.MutableBlockPos pos = POOLED_POS.get();
        pos.set(x, y, z);
        return pos;
    }

    public static void updateMemoryStats() {
        Runtime runtime = Runtime.getRuntime();
        long max = runtime.maxMemory();
        long total = runtime.totalMemory();
        long free = runtime.freeMemory();
        long used = total - free;

        allocatedMemoryMb = used / (1024L * 1024L);
        maxMemoryMb = max / (1024L * 1024L);
        freeMemoryMb = free / (1024L * 1024L);

        if (max > 0) {
            memoryUsagePercent = (int) ((used * 100L) / max);
        }
    }

    public static void onClientTick() {
        if (!SodiumConfig.memoryAllocReducer) {
            return;
        }

        updateMemoryStats();

        // System.gc() explicitly omitted: modern JVMs handle heap collection dynamically,
        // and explicit System.gc() calls trigger 100-200ms Stop-The-World pauses that destroy 1% low FPS.
    }

    public static long getAllocatedMemoryMb() {
        return allocatedMemoryMb;
    }

    public static long getMaxMemoryMb() {
        return maxMemoryMb;
    }

    public static int getMemoryUsagePercent() {
        return memoryUsagePercent;
    }
}
