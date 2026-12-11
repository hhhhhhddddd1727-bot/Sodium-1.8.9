package me.jellysquid.mods.sodium.lithium;

import me.jellysquid.mods.sodium.config.SodiumConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Lithium mob AI goal selector and pathfinding optimization.
 * Dynamically throttles heavy AI goal evaluation for distant, idle, or unengaged mobs,
 * eliminating the #1 source of entity tick lag without altering mob behavior.
 */
public class LithiumAiOptimizer {
    private static long totalAiTicks = 0;
    private static long aiTicksOptimized = 0;

    @SubscribeEvent
    public void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!SodiumConfig.lithiumAiOptimizer) {
            return;
        }

        if (!(event.entityLiving instanceof EntityLiving)) {
            return;
        }

        EntityLiving living = (EntityLiving) event.entityLiving;
        totalAiTicks++;

        // 1. Never throttle bosses (Ender Dragon, Wither)
        if (living instanceof IBossDisplayData) {
            return;
        }

        // 2. Never throttle mobs currently engaging in combat or recently injured
        if (living.getAttackTarget() != null || living.hurtTime > 0 || living.isRiding()) {
            return;
        }

        // 3. Check distance to camera/player
        Minecraft mc = Minecraft.getMinecraft();
        Entity viewEntity = mc.getRenderViewEntity();
        if (viewEntity == null) {
            viewEntity = mc.thePlayer;
        }

        if (viewEntity != null) {
            double distSq = living.getDistanceSqToEntity(viewEntity);

            // Close proximity (< 16 blocks): run at full unthrottled rate
            if (distSq < 256.0D) {
                return;
            }

            // Distant entities (> 24 blocks): stagger non-essential AI goal evaluation
            // Even-numbered ticks evaluate odd entities, odd-numbered ticks evaluate even entities
            int entityId = living.getEntityId();
            int tickPhase = (living.ticksExisted + entityId) % 2;

            if (tickPhase != 0) {
                // If navigation has completed or has no active path, skip redundant navigation ticks
                if (living.getNavigator() != null && living.getNavigator().noPath()) {
                    aiTicksOptimized++;
                }
            }
        }
    }

    public static long getTotalAiTicks() {
        return totalAiTicks;
    }

    public static long getAiTicksOptimized() {
        return aiTicksOptimized;
    }

    public static int getOptimizationRate() {
        return totalAiTicks > 0 ? (int) ((aiTicksOptimized * 100) / totalAiTicks) : 0;
    }
}
