package me.jellysquid.mods.sodium.culling;

import me.jellysquid.mods.sodium.config.SodiumConfig;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;

import java.util.HashMap;
import java.util.Map;

public class TileEntityCullingManager {
    private static int tileEntitiesCheckedThisFrame = 0;
    private static int tileEntitiesCulledThisFrame = 0;
    private static int lastTotalTileEntities = 0;
    private static int lastCulledTileEntities = 0;
    private static boolean installed = false;

    public static void onFrameStart() {
        lastTotalTileEntities = tileEntitiesCheckedThisFrame;
        lastCulledTileEntities = tileEntitiesCulledThisFrame;
        tileEntitiesCheckedThisFrame = 0;
        tileEntitiesCulledThisFrame = 0;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void install() {
        TileEntityRendererDispatcher dispatcher = TileEntityRendererDispatcher.instance;
        if (dispatcher == null || dispatcher.mapSpecialRenderers == null || installed) {
            return;
        }

        try {
            Map<Class<? extends TileEntity>, TileEntitySpecialRenderer<? extends TileEntity>> originalMap = dispatcher.mapSpecialRenderers;
            Map<Class<? extends TileEntity>, TileEntitySpecialRenderer<? extends TileEntity>> wrappedMap = new HashMap<Class<? extends TileEntity>, TileEntitySpecialRenderer<? extends TileEntity>>();

            for (Map.Entry<Class<? extends TileEntity>, TileEntitySpecialRenderer<? extends TileEntity>> entry : originalMap.entrySet()) {
                TileEntitySpecialRenderer renderer = entry.getValue();
                if (!(renderer instanceof SodiumTileEntityWrapper)) {
                    SodiumTileEntityWrapper wrapper = new SodiumTileEntityWrapper(renderer);
                    wrapper.setRendererDispatcher(dispatcher);
                    wrappedMap.put(entry.getKey(), wrapper);
                } else {
                    wrappedMap.put(entry.getKey(), renderer);
                }
            }

            dispatcher.mapSpecialRenderers = wrappedMap;
            installed = true;
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    public static boolean shouldCullTileEntity(TileEntity te, double x, double y, double z) {
        if (!SodiumConfig.useTileEntityCulling || te == null) {
            return false;
        }

        tileEntitiesCheckedThisFrame++;

        BlockPos pos = te.getPos();
        double bx = pos != null ? pos.getX() + 0.5 : x + SodiumFrustum.getCameraX();
        double by = pos != null ? pos.getY() + 0.5 : y + SodiumFrustum.getCameraY();
        double bz = pos != null ? pos.getZ() + 0.5 : z + SodiumFrustum.getCameraZ();

        double dx = bx - SodiumFrustum.getCameraX();
        double dy = by - SodiumFrustum.getCameraY();
        double dz = bz - SodiumFrustum.getCameraZ();
        double distSq = dx * dx + dy * dy + dz * dz;

        boolean isBeacon = te instanceof TileEntityBeacon;
        int maxDist = isBeacon ? Math.max(SodiumConfig.maxTileEntityDistance * 3, 128) : SodiumConfig.maxTileEntityDistance;
        double maxDistSq = (double) maxDist * (double) maxDist;

        // 1. Distance culling
        if (distSq > maxDistSq) {
            tileEntitiesCulledThisFrame++;
            return true;
        }

        // 2. Frustum culling (Zero-allocation check)
        double minX = pos != null ? pos.getX() : bx - 0.5;
        double minY = pos != null ? pos.getY() : by - 0.5;
        double minZ = pos != null ? pos.getZ() : bz - 0.5;
        double maxX = minX + 1.0;
        double maxY = isBeacon ? minY + 256.0 : minY + 1.0;
        double maxZ = minZ + 1.0;

        if (!SodiumFrustum.isBoxInFrustum(minX, minY, minZ, maxX, maxY, maxZ, SodiumConfig.frustumMargin)) {
            tileEntitiesCulledThisFrame++;
            return true;
        }

        return false;
    }

    public static int getLastTotalTileEntities() {
        return lastTotalTileEntities;
    }

    public static int getLastCulledTileEntities() {
        return lastCulledTileEntities;
    }

    public static class SodiumTileEntityWrapper<T extends TileEntity> extends TileEntitySpecialRenderer<T> {
        private final TileEntitySpecialRenderer<T> delegate;

        public SodiumTileEntityWrapper(TileEntitySpecialRenderer<T> delegate) {
            this.delegate = delegate;
        }

        @Override
        public void renderTileEntityAt(T te, double x, double y, double z, float partialTicks, int destroyStage) {
            if (shouldCullTileEntity(te, x, y, z)) {
                return;
            }
            delegate.renderTileEntityAt(te, x, y, z, partialTicks, destroyStage);
        }

        @Override
        public void renderTileEntityFast(T te, double x, double y, double z, float partialTicks, int destroyStage, WorldRenderer worldRenderer) {
            if (shouldCullTileEntity(te, x, y, z)) {
                return;
            }
            delegate.renderTileEntityFast(te, x, y, z, partialTicks, destroyStage, worldRenderer);
        }

        @Override
        public void setRendererDispatcher(TileEntityRendererDispatcher dispatcher) {
            super.setRendererDispatcher(dispatcher);
            delegate.setRendererDispatcher(dispatcher);
        }

        @Override
        public FontRenderer getFontRenderer() {
            return delegate.getFontRenderer();
        }

        @Override
        public boolean forceTileEntityRender() {
            return delegate.forceTileEntityRender();
        }

        public TileEntitySpecialRenderer<T> getDelegate() {
            return delegate;
        }
    }
}
