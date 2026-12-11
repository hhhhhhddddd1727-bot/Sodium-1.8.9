package me.jellysquid.mods.sodium.lithium;

import me.jellysquid.mods.sodium.config.SodiumConfig;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Lithium central optimization coordinator.
 * Coordinates tick optimizations for mob AI, fast collisions, chunk caching, and hoppers.
 */
public class LithiumManager {
    private static final LithiumAiOptimizer AI_OPTIMIZER = new LithiumAiOptimizer();
    private static long currentTick = 0;
    private static boolean installed = false;

    public static void install() {
        if (installed) return;
        MinecraftForge.EVENT_BUS.register(AI_OPTIMIZER);
        MinecraftForge.EVENT_BUS.register(new LithiumManager());
        installed = true;
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            currentTick++;
            if (currentTick % 20 == 0) {
                LithiumHopperOptimizer.clearExpiredCaches(currentTick);
            }
            if (currentTick % 100 == 0) {
                LithiumChunkOptimizer.clearCache();
            }
        }
    }

    public static String getStatusSummary() {
        return String.format("Lithium: AI %d%%, Coll %d%%, Chunk %d%%",
                LithiumAiOptimizer.getOptimizationRate(),
                LithiumCollisionManager.getEfficiencyPercent(),
                LithiumChunkOptimizer.getHitPercent());
    }

    public static boolean isInstalled() {
        return installed;
    }
}
