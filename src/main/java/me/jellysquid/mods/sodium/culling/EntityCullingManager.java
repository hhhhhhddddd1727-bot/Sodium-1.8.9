package me.jellysquid.mods.sodium.culling;

import me.jellysquid.mods.sodium.config.SodiumConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.util.AxisAlignedBB;

public class EntityCullingManager {
    private static int entitiesCheckedThisFrame = 0;
    private static int entitiesCulledThisFrame = 0;
    private static int lastTotalEntities = 0;
    private static int lastCulledEntities = 0;

    public static void onFrameStart() {
        lastTotalEntities = entitiesCheckedThisFrame;
        lastCulledEntities = entitiesCulledThisFrame;
        entitiesCheckedThisFrame = 0;
        entitiesCulledThisFrame = 0;
    }

    public static boolean shouldCullEntity(EntityLivingBase entity, double renderX, double renderY, double renderZ) {
        if (!SodiumConfig.useEntityCulling) {
            return false;
        }

        Minecraft mc = Minecraft.getMinecraft();
        if (entity == null || entity == mc.thePlayer) {
            return false;
        }

        entitiesCheckedThisFrame++;

        // Keep boss entities visible from farther away
        boolean isBoss = entity instanceof IBossDisplayData;
        int maxDist = isBoss ? Math.max(SodiumConfig.maxEntityDistance * 2, 128) : SodiumConfig.maxEntityDistance;
        double maxDistSq = (double) maxDist * (double) maxDist;

        double dx = entity.posX - SodiumFrustum.getCameraX();
        double dy = entity.posY - SodiumFrustum.getCameraY();
        double dz = entity.posZ - SodiumFrustum.getCameraZ();
        double distSq = dx * dx + dy * dy + dz * dz;

        // 1. Distance culling
        if (distSq > maxDistSq) {
            entitiesCulledThisFrame++;
            return true;
        }

        // 2. Do not cull ridden entities if player is riding them
        if (entity.isRiding() && entity.ridingEntity == mc.thePlayer) {
            return false;
        }
        if (mc.thePlayer != null && mc.thePlayer.ridingEntity == entity) {
            return false;
        }

        // 3. Frustum culling
        AxisAlignedBB aabb = entity.getEntityBoundingBox();
        if (aabb != null && !SodiumFrustum.isBoxInFrustum(aabb, SodiumConfig.frustumMargin)) {
            entitiesCulledThisFrame++;
            return true;
        }

        return false;
    }

    public static boolean shouldCullNametag(EntityLivingBase entity) {
        if (!SodiumConfig.cullNametags) {
            return false;
        }

        Minecraft mc = Minecraft.getMinecraft();
        if (entity == null || entity == mc.thePlayer) {
            return false;
        }

        double dx = entity.posX - SodiumFrustum.getCameraX();
        double dy = entity.posY - SodiumFrustum.getCameraY();
        double dz = entity.posZ - SodiumFrustum.getCameraZ();
        double distSq = dx * dx + dy * dy + dz * dz;

        // Nametags beyond 48 blocks are barely legible anyway
        if (distSq > 48.0 * 48.0) {
            return true;
        }

        AxisAlignedBB aabb = entity.getEntityBoundingBox();
        if (aabb != null && !SodiumFrustum.isBoxInFrustum(aabb, SodiumConfig.frustumMargin)) {
            return true;
        }

        return false;
    }

    public static int getLastTotalEntities() {
        return lastTotalEntities;
    }

    public static int getLastCulledEntities() {
        return lastCulledEntities;
    }
}
