package me.jellysquid.mods.sodium.limiter;

import me.jellysquid.mods.sodium.config.SodiumConfig;
import org.lwjgl.opengl.Display;

public class WindowFocusManager {
    private static long lastFrameTime = 0;
    private static boolean wasFocused = true;

    public static void onRenderTick() {
        if (!SodiumConfig.limitUnfocusedFps) {
            return;
        }

        boolean active = Display.isActive();
        if (!active) {
            wasFocused = false;
            int targetFps = Math.max(5, Math.min(60, SodiumConfig.unfocusedTargetFps));
            long targetIntervalMs = 1000L / targetFps;
            long now = System.currentTimeMillis();
            long elapsed = now - lastFrameTime;

            if (elapsed < targetIntervalMs) {
                long sleepMs = targetIntervalMs - elapsed;
                try {
                    Thread.sleep(sleepMs);
                } catch (InterruptedException ignored) {
                }
            }
            lastFrameTime = System.currentTimeMillis();
        } else {
            if (!wasFocused) {
                wasFocused = true;
                lastFrameTime = System.currentTimeMillis();
            }
        }
    }

    public static boolean isWindowFocused() {
        return Display.isActive();
    }
}
