package me.jellysquid.mods.sodium.lithium;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityHopper;

import java.util.HashMap;
import java.util.Map;

/**
 * Lithium hopper tick optimizer and inventory search caching.
 * Prevents redundant entity item searches and avoids polling full or cooldown hoppers.
 */
public class LithiumHopperOptimizer {
    private static long totalHopperTicks = 0;
    private static long hopperTicksOptimized = 0;

    private static final Map<Long, Boolean> INVENTORY_PRESENT_CACHE = new HashMap<Long, Boolean>(128);
    private static long lastCacheClearTick = 0;

    /**
     * Checks if a hopper inventory is 100% full (all slots at max stack size).
     * If true, Lithium skips searching for dropped EntityItems above the hopper.
     */
    public static boolean isHopperFull(IInventory inv) {
        if (inv == null) return false;
        int size = inv.getSizeInventory();
        for (int i = 0; i < size; i++) {
            ItemStack stack = inv.getStackInSlot(i);
            if (stack == null || stack.stackSize < stack.getMaxStackSize()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Checks if a hopper is completely empty (no items in any slot).
     * If true, Lithium skips searching for push destination inventories.
     */
    public static boolean isHopperEmpty(IInventory inv) {
        if (inv == null) return true;
        int size = inv.getSizeInventory();
        for (int i = 0; i < size; i++) {
            if (inv.getStackInSlot(i) != null) {
                return false;
            }
        }
        return true;
    }

    /**
     * Determines if a hopper needs an expensive spatial EntityItem search this tick.
     */
    public static boolean shouldSearchForItems(TileEntityHopper hopper) {
        totalHopperTicks++;

        // Cooldown active: skip searching
        if (hopper.isOnTransferCooldown()) {
            hopperTicksOptimized++;
            return false;
        }

        // Full inventory: skip searching
        if (isHopperFull(hopper)) {
            hopperTicksOptimized++;
            return false;
        }

        return true;
    }

    public static void clearExpiredCaches(long currentTick) {
        if (currentTick - lastCacheClearTick > 20) {
            INVENTORY_PRESENT_CACHE.clear();
            lastCacheClearTick = currentTick;
        }
    }

    public static long getTotalHopperTicks() {
        return totalHopperTicks;
    }

    public static long getHopperTicksOptimized() {
        return hopperTicksOptimized;
    }

    public static int getOptimizationRate() {
        return totalHopperTicks > 0 ? (int) ((hopperTicksOptimized * 100) / totalHopperTicks) : 0;
    }
}
