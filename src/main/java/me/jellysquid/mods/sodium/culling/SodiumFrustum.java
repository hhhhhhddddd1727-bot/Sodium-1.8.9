package me.jellysquid.mods.sodium.culling;

import net.minecraft.client.renderer.culling.ClippingHelper;
import net.minecraft.client.renderer.culling.ClippingHelperImpl;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.AxisAlignedBB;

/**
 * Zero-allocation camera frustum manager.
 * Reuses a single Frustum instance and supports direct primitive double checks
 * without allocating AxisAlignedBB objects on the heap.
 */
public class SodiumFrustum {
    private static final Frustum CAMERA = new Frustum();
    private static double cameraX;
    private static double cameraY;
    private static double cameraZ;
    private static boolean updatedThisFrame = false;

    public static void onFrameStart() {
        updatedThisFrame = false;
    }

    public static void update(double x, double y, double z) {
        cameraX = x;
        cameraY = y;
        cameraZ = z;
        try {
            ClippingHelper clippingHelper = ClippingHelperImpl.getInstance();
            if (clippingHelper != null) {
                CAMERA.setPosition(x, y, z);
                updatedThisFrame = true;
            }
        } catch (Throwable t) {
            updatedThisFrame = false;
        }
    }

    /**
     * Primitive double box-in-frustum test. Zero object allocation.
     */
    public static boolean isBoxInFrustum(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, float margin) {
        if (!updatedThisFrame) {
            return true;
        }
        try {
            if (margin > 0.0f) {
                return CAMERA.isBoxInFrustum(
                        minX - margin, minY - margin, minZ - margin,
                        maxX + margin, maxY + margin, maxZ + margin
                );
            }
            return CAMERA.isBoxInFrustum(minX, minY, minZ, maxX, maxY, maxZ);
        } catch (Throwable t) {
            return true;
        }
    }

    public static boolean isBoxInFrustum(AxisAlignedBB aabb, float margin) {
        if (aabb == null) return true;
        return isBoxInFrustum(aabb.minX, aabb.minY, aabb.minZ, aabb.maxX, aabb.maxY, aabb.maxZ, margin);
    }

    public static double getCameraX() {
        return cameraX;
    }

    public static double getCameraY() {
        return cameraY;
    }

    public static double getCameraZ() {
        return cameraZ;
    }

    public static boolean isUpdated() {
        return updatedThisFrame;
    }
}
