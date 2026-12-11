package me.jellysquid.mods.sodium.render;

import me.jellysquid.mods.sodium.config.SodiumConfig;

import java.util.concurrent.locks.LockSupport;

/**
 * High-precision, zero-jitter Frame Pacing engine.
 * Eliminates 1% low frame time drops by replacing Thread.sleep (which suffers from
 * Windows 15.6ms thread scheduler quantization) with nanosecond hybrid spin-wait pacing.
 */
public class SmoothFpsManager {
    private static long frameStartNano = System.nanoTime();
    private static long lastFrameDurationNano = 0;

    public static void onFrameStart() {
        frameStartNano = System.nanoTime();
    }

    public static void onFrameEnd() {
        int limit = SodiumConfig.fpsLimit;

        // If Unlimited (>= 510), do not introduce any artificial stalls.
        // Pure unconstrained GPU delivery maximizes throughput.
        if (limit >= 510) {
            lastFrameDurationNano = System.nanoTime() - frameStartNano;
            return;
        }

        if (limit <= 0) return;

        // Target nanoseconds per frame (e.g. 420 FPS = 2,380,952 ns, 500 FPS = 2,000,000 ns)
        long targetFrameNano = 1_000_000_000L / (long) limit;
        long elapsed = System.nanoTime() - frameStartNano;

        if (elapsed < targetFrameNano) {
            long remaining = targetFrameNano - elapsed;

            // If remaining time is large (> 2.5ms), use high-resolution parkNanos
            // but wake up 1.0ms early to avoid Windows scheduler sleep quantization:
            if (remaining > 2_500_000L) {
                LockSupport.parkNanos(remaining - 1_200_000L);
            }

            // Sub-millisecond spin-wait with Thread.yield() to hit target frame pacing exactly
            // without Windows kernel context switch penalty:
            while (System.nanoTime() - frameStartNano < targetFrameNano) {
                Thread.yield();
            }
        }

        lastFrameDurationNano = System.nanoTime() - frameStartNano;
    }

    public static long getLastFrameDurationNano() {
        return lastFrameDurationNano;
    }
}
