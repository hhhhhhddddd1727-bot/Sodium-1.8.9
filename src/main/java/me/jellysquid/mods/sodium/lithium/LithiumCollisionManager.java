package me.jellysquid.mods.sodium.lithium;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Lithium fast spatial collision detector and zero-allocation AABB math.
 * Replaces expensive bounding box allocations and skips redundant block collision iterations.
 */
public class LithiumCollisionManager {
    private static long collisionChecksSaved = 0;
    private static long totalCollisionChecks = 0;

    private static final ThreadLocal<List<AxisAlignedBB>> BOX_CACHE = new ThreadLocal<List<AxisAlignedBB>>() {
        @Override
        protected List<AxisAlignedBB> initialValue() {
            return new ArrayList<AxisAlignedBB>(64);
        }
    };

    /**
     * Checks if a bounding box intersects coordinate bounds using direct primitive comparisons.
     * Zero memory allocation.
     */
    public static boolean intersects(AxisAlignedBB bb, double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        return bb.minX < maxX && bb.maxX > minX &&
               bb.minY < maxY && bb.maxY > minY &&
               bb.minZ < maxZ && bb.maxZ > minZ;
    }

    /**
     * Checks if two bounding boxes intersect without instantiating intermediary objects.
     */
    public static boolean intersects(AxisAlignedBB a, AxisAlignedBB b) {
        return a.minX < b.maxX && a.maxX > b.minX &&
               a.minY < b.maxY && a.maxY > b.minY &&
               a.minZ < b.maxZ && a.maxZ > b.minZ;
    }

    /**
     * Fast-path check: returns true if a block is non-collidable (air, fluids, plants),
     * allowing collision scanners to early-out without querying voxel collision boxes.
     */
    public static boolean isNonCollidable(Block block) {
        if (block == null) return true;
        Material m = block.getMaterial();
        return m == Material.air || m == Material.water || m == Material.lava ||
               m == Material.plants || m == Material.vine || m == Material.fire ||
               !block.isCollidable();
    }

    /**
     * Fast entity-to-entity radial distance filter.
     * Returns false immediately if bounding centers are further apart than the sum of their radii,
     * skipping expensive full AABB tests.
     */
    public static boolean couldEntitiesCollide(Entity a, Entity b) {
        totalCollisionChecks++;
        double maxRadius = (a.width + b.width) * 0.5D + 0.1D;
        double maxRadiusSq = maxRadius * maxRadius;

        double dx = a.posX - b.posX;
        double dy = a.posY - b.posY;
        double dz = a.posZ - b.posZ;

        if ((dx * dx + dz * dz) > maxRadiusSq) {
            collisionChecksSaved++;
            return false;
        }

        double maxHeight = (a.height + b.height) * 0.5D + 0.1D;
        if (dy * dy > maxHeight * maxHeight) {
            collisionChecksSaved++;
            return false;
        }

        return true;
    }

    public static List<AxisAlignedBB> getPooledBoxList() {
        List<AxisAlignedBB> list = BOX_CACHE.get();
        list.clear();
        return list;
    }

    public static void recordCheck() {
        totalCollisionChecks++;
    }

    public static void recordSaved() {
        collisionChecksSaved++;
    }

    public static long getCollisionChecksSaved() {
        return collisionChecksSaved;
    }

    public static long getTotalCollisionChecks() {
        return totalCollisionChecks;
    }

    public static int getEfficiencyPercent() {
        return totalCollisionChecks > 0 ? (int) ((collisionChecksSaved * 100) / totalCollisionChecks) : 0;
    }
}
