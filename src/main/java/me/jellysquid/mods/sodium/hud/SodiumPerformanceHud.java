package me.jellysquid.mods.sodium.hud;

import me.jellysquid.mods.sodium.SodiumMod;
import me.jellysquid.mods.sodium.config.SodiumConfig;
import me.jellysquid.mods.sodium.culling.EntityCullingManager;
import me.jellysquid.mods.sodium.culling.TileEntityCullingManager;
import me.jellysquid.mods.sodium.render.MemoryOptimizer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Arrays;

public class SodiumPerformanceHud {
    private static final int FRAME_HISTORY_SIZE = 256;
    private static final long[] frameTimes = new long[FRAME_HISTORY_SIZE];
    private static int frameIndex = 0;
    private static long lastFrameTimestamp = System.nanoTime();

    private static int minFps = 0;
    private static int maxFps = 0;
    private static int onePercentLowFps = 0;
    private static long lastStatCalcTime = 0;

    public static void recordFrame() {
        long now = System.nanoTime();
        long delta = now - lastFrameTimestamp;
        lastFrameTimestamp = now;

        if (delta > 0) {
            frameTimes[frameIndex] = delta;
            frameIndex = (frameIndex + 1) % FRAME_HISTORY_SIZE;
        }

        long currentTime = System.currentTimeMillis();
        if (currentTime - lastStatCalcTime > 500) {
            calculateFpsStats();
            lastStatCalcTime = currentTime;
        }
    }

    private static void calculateFpsStats() {
        long[] sortedDeltas = new long[FRAME_HISTORY_SIZE];
        int count = 0;
        for (int i = 0; i < FRAME_HISTORY_SIZE; i++) {
            if (frameTimes[i] > 0) {
                sortedDeltas[count++] = frameTimes[i];
            }
        }

        if (count < 10) return;

        Arrays.sort(sortedDeltas, 0, count);

        // Best frame (shortest delta) -> Max FPS
        long minDelta = sortedDeltas[0];
        // Worst frame (longest delta) -> Min FPS
        long maxDelta = sortedDeltas[count - 1];

        // Mathematically exact 1% Low FPS: average frame time of the slowest 1% of frames in buffer
        int numLowFrames = Math.max(1, (int) Math.ceil(count * 0.01));
        long sumSlowest = 0;
        for (int i = count - numLowFrames; i < count; i++) {
            sumSlowest += sortedDeltas[i];
        }
        long avgSlowestDelta = sumSlowest / numLowFrames;

        if (minDelta > 0) maxFps = (int) (1_000_000_000L / minDelta);
        if (maxDelta > 0) minFps = (int) (1_000_000_000L / maxDelta);
        if (avgSlowestDelta > 0) onePercentLowFps = (int) (1_000_000_000L / avgSlowestDelta);
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT) {
            return;
        }

        if (!SodiumConfig.showPerformanceHud) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.showDebugInfo) {
            // Do not overlap with F3 debug screen
            return;
        }

        FontRenderer fr = mc.fontRendererObj;
        ScaledResolution sr = new ScaledResolution(mc);

        int fps = Minecraft.getDebugFPS();
        float frameTimeMs = fps > 0 ? (1000.0f / (float) fps) : 0.0f;

        int totalEnt = EntityCullingManager.getLastTotalEntities();
        int culledEnt = EntityCullingManager.getLastCulledEntities();
        int entPct = totalEnt > 0 ? (culledEnt * 100 / totalEnt) : 0;

        int totalTe = TileEntityCullingManager.getLastTotalTileEntities();
        int culledTe = TileEntityCullingManager.getLastCulledTileEntities();
        int tePct = totalTe > 0 ? (culledTe * 100 / totalTe) : 0;

        long allocMb = MemoryOptimizer.getAllocatedMemoryMb();
        long maxMb = MemoryOptimizer.getMaxMemoryMb();
        int memPct = MemoryOptimizer.getMemoryUsagePercent();

        String lineTitle = "\u00A7a\u00A7lSODIUM\u00A7r \u00A7b+LITHIUM \u00A77v" + SodiumMod.VERSION;
        String lineFps = "\u00A7fFPS: \u00A7a" + fps + " \u00A77(1% Low: \u00A7e" + onePercentLowFps + "\u00A77, " + String.format("%.1f", frameTimeMs) + "ms)";
        String lineEntities = "\u00A7fEntities Culled: \u00A7b" + culledEnt + "/" + totalEnt + " \u00A77(" + entPct + "%)";
        String lineTileEntities = "\u00A7fTiles Culled: \u00A7b" + culledTe + "/" + totalTe + " \u00A77(" + tePct + "%)";
        String lineLithium = "\u00A7fLithium TPS: \u00A7aActive \u00A77(AI: \u00A7b" + me.jellysquid.mods.sodium.lithium.LithiumAiOptimizer.getOptimizationRate() + "%\u00A77, Coll: \u00A7b" + me.jellysquid.mods.sodium.lithium.LithiumCollisionManager.getEfficiencyPercent() + "%\u00A77)";
        String lineMemory = "\u00A7fMem: \u00A7a" + allocMb + "MB\u00A77/" + maxMb + "MB (" + memPct + "%)";

        String[] lines = new String[]{lineTitle, lineFps, lineEntities, lineTileEntities, lineLithium, lineMemory};

        int maxWidth = 0;
        for (String s : lines) {
            int w = fr.getStringWidth(s);
            if (w > maxWidth) maxWidth = w;
        }

        int boxWidth = maxWidth + 10;
        int boxHeight = (lines.length * 11) + 6;

        int x = 6;
        int y = 6;
        if (SodiumConfig.hudPosition == 1) {
            x = sr.getScaledWidth() - boxWidth - 6;
        }

        // Draw translucent dark card
        Gui.drawRect(x, y, x + boxWidth, y + boxHeight, 0xAA181A1F);
        // Draw Sodium green left accent bar
        Gui.drawRect(x, y, x + 2, y + boxHeight, 0xFF2ECC71);

        for (int i = 0; i < lines.length; i++) {
            fr.drawStringWithShadow(lines[i], x + 6, y + 4 + (i * 11), 0xFFFFFF);
        }
    }
}
