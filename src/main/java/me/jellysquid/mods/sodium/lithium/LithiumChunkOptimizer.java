package me.jellysquid.mods.sodium.lithium;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

/**
 * Lithium fast block state and chunk section accessor cache.
 * Avoids redundant world boundary checks and coordinates unpacking in hot collision loops.
 */
public class LithiumChunkOptimizer {
    private static final int CACHE_SIZE = 256;
    private static final int CACHE_MASK = CACHE_SIZE - 1;

    private static final long[] CACHED_KEYS = new long[CACHE_SIZE];
    private static final IBlockState[] CACHED_STATES = new IBlockState[CACHE_SIZE];

    private static long totalLookups = 0;
    private static long cacheHits = 0;

    /**
     * Fast-path cached block state lookup for frequent collision and physics checks.
     */
    public static IBlockState getFastBlockState(World world, BlockPos pos) {
        if (world == null || pos == null) {
            return Blocks.air.getDefaultState();
        }

        totalLookups++;
        long key = LithiumMath.packBlockPos(pos.getX(), pos.getY(), pos.getZ());
        int slot = (int) (key ^ (key >>> 16)) & CACHE_MASK;

        if (CACHED_KEYS[slot] == key && CACHED_STATES[slot] != null) {
            cacheHits++;
            return CACHED_STATES[slot];
        }

        IBlockState state = world.getBlockState(pos);
        CACHED_KEYS[slot] = key;
        CACHED_STATES[slot] = state;
        return state;
    }

    public static void clearCache() {
        for (int i = 0; i < CACHE_SIZE; i++) {
            CACHED_KEYS[i] = 0;
            CACHED_STATES[i] = null;
        }
    }

    public static long getTotalLookups() {
        return totalLookups;
    }

    public static long getCacheHits() {
        return cacheHits;
    }

    public static int getHitPercent() {
        return totalLookups > 0 ? (int) ((cacheHits * 100) / totalLookups) : 0;
    }
}
