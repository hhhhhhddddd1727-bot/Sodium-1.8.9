package me.jellysquid.mods.sodium.config;

import net.minecraftforge.common.config.Configuration;

import java.io.File;

public class SodiumConfig {
    public static Configuration config;

    // General
    public static boolean replaceVanillaSettings = true;
    public static boolean showPerformanceHud = false;
    public static int hudPosition = 0; // 0 = Top-Left, 1 = Top-Right
    public static int fpsLimit = 500; // 30-500 FPS, 510 = Unlimited

    // Performance
    public static boolean useEntityCulling = true;
    public static int maxEntityDistance = 64;
    public static boolean cullNametags = true;

    public static boolean useTileEntityCulling = true;
    public static int maxTileEntityDistance = 48;

    public static boolean useParticleCulling = true;
    public static int maxParticleBudget = 1500;

    public static boolean useCullLeaves = true;
    public static boolean useFastMath = true;

    public static boolean smoothFps = true;
    public static boolean limitUnfocusedFps = true;
    public static int unfocusedTargetFps = 30;

    public static int chunkUpdateLimit = 2;

    // Lithium Optimizations (Physics, AI, Hoppers, Chunks)
    public static boolean lithiumAiOptimizer = true;
    public static boolean lithiumFastCollision = true;
    public static boolean lithiumHopperOptimizer = true;
    public static boolean lithiumChunkCache = true;

    // Advanced
    public static float frustumMargin = 1.0f;
    public static boolean memoryAllocReducer = true;
    public static boolean lightmapCaching = true;

    public static void init(File configFile) {
        if (config == null) {
            config = new Configuration(configFile);
            sync();
        }
    }

    public static void sync() {
        if (config == null) return;

        try {
            config.load();

            loadGeneralOptions();
            loadPerformanceOptions();
            loadLithiumOptions();
            loadAdvancedOptions();

            if (config.hasChanged()) {
                config.save();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        if (config == null) return;
        try {
            saveGeneralOptions();
            savePerformanceOptions();
            saveLithiumOptions();
            saveAdvancedOptions();

            config.save();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void loadGeneralOptions() {
        replaceVanillaSettings = config.getBoolean("replaceVanillaSettings", "general", replaceVanillaSettings,
                "Replace the vanilla Video Settings menu with Sodium Video Settings.");
        showPerformanceHud = config.getBoolean("showPerformanceHud", "general", showPerformanceHud,
                "Display Sodium performance metrics HUD (FPS, 1% low, culled entities, memory).");
        hudPosition = config.getInt("hudPosition", "general", hudPosition, 0, 1,
                "Position of the performance HUD. 0 = Top-Left, 1 = Top-Right.");
        fpsLimit = config.getInt("fpsLimit", "general", fpsLimit, 30, 510,
                "Maximum FPS cap. Set to 500 for high refresh rate monitors, 510 for Unlimited.");
    }

    private static void saveGeneralOptions() {
        config.get("general", "replaceVanillaSettings", replaceVanillaSettings).set(replaceVanillaSettings);
        config.get("general", "showPerformanceHud", showPerformanceHud).set(showPerformanceHud);
        config.get("general", "hudPosition", hudPosition).set(hudPosition);
        config.get("general", "fpsLimit", fpsLimit).set(fpsLimit);
    }

    private static void loadPerformanceOptions() {
        useEntityCulling = config.getBoolean("useEntityCulling", "performance", useEntityCulling,
                "Skip rendering entities that are out of camera view frustum or obstructed.");
        maxEntityDistance = config.getInt("maxEntityDistance", "performance", maxEntityDistance, 16, 128,
                "Maximum distance (in blocks) to render regular entities.");
        cullNametags = config.getBoolean("cullNametags", "performance", cullNametags,
                "Skip rendering nametags when entities are outside line of sight or frustum.");

        useTileEntityCulling = config.getBoolean("useTileEntityCulling", "performance", useTileEntityCulling,
                "Skip rendering chests, signs, banners, and heads outside camera view or far away.");
        maxTileEntityDistance = config.getInt("maxTileEntityDistance", "performance", maxTileEntityDistance, 16, 96,
                "Maximum distance (in blocks) to render tile entities.");

        useParticleCulling = config.getBoolean("useParticleCulling", "performance", useParticleCulling,
                "Skip rendering particles outside the camera view frustum.");
        maxParticleBudget = config.getInt("maxParticleBudget", "performance", maxParticleBudget, 200, 5000,
                "Cap max active particles to prevent FPS drops during huge explosions.");

        useCullLeaves = config.getBoolean("useCullLeaves", "performance", useCullLeaves,
                "Cull hidden interior leaf faces inside tree foliage (Smart Cull Leaves).");
        useFastMath = config.getBoolean("useFastMath", "performance", useFastMath,
                "Use high-performance cache-aligned trigonometry lookup and polynomial math.");

        smoothFps = config.getBoolean("smoothFps", "performance", smoothFps,
                "Stabilizes frame delivery times and smooths out extreme FPS swings (Frame Pacing).");

        limitUnfocusedFps = config.getBoolean("limitUnfocusedFps", "performance", limitUnfocusedFps,
                "Throttle FPS when Minecraft window loses focus (e.g. alt-tabbed) to save GPU/power.");
        unfocusedTargetFps = config.getInt("unfocusedTargetFps", "performance", unfocusedTargetFps, 5, 60,
                "Target frame rate when Minecraft is unfocused / in background.");

        chunkUpdateLimit = config.getInt("chunkUpdateLimit", "performance", chunkUpdateLimit, 1, 10,
                "Max chunk updates scheduled per frame to prevent stuttering while moving.");
    }

    private static void savePerformanceOptions() {
        config.get("performance", "useEntityCulling", useEntityCulling).set(useEntityCulling);
        config.get("performance", "maxEntityDistance", maxEntityDistance).set(maxEntityDistance);
        config.get("performance", "cullNametags", cullNametags).set(cullNametags);
        config.get("performance", "useTileEntityCulling", useTileEntityCulling).set(useTileEntityCulling);
        config.get("performance", "maxTileEntityDistance", maxTileEntityDistance).set(maxTileEntityDistance);
        config.get("performance", "useParticleCulling", useParticleCulling).set(useParticleCulling);
        config.get("performance", "maxParticleBudget", maxParticleBudget).set(maxParticleBudget);
        config.get("performance", "useCullLeaves", useCullLeaves).set(useCullLeaves);
        config.get("performance", "useFastMath", useFastMath).set(useFastMath);
        config.get("performance", "smoothFps", smoothFps).set(smoothFps);
        config.get("performance", "limitUnfocusedFps", limitUnfocusedFps).set(limitUnfocusedFps);
        config.get("performance", "unfocusedTargetFps", unfocusedTargetFps).set(unfocusedTargetFps);
        config.get("performance", "chunkUpdateLimit", chunkUpdateLimit).set(chunkUpdateLimit);
    }

    private static void loadLithiumOptions() {
        lithiumAiOptimizer = config.getBoolean("lithiumAiOptimizer", "lithium", lithiumAiOptimizer,
                "Throttle AI goal evaluation for distant/idle mobs, boosting TPS near mob farms.");
        lithiumFastCollision = config.getBoolean("lithiumFastCollision", "lithium", lithiumFastCollision,
                "Zero-allocation spatial collision checking and early-out bounding box tests.");
        lithiumHopperOptimizer = config.getBoolean("lithiumHopperOptimizer", "lithium", lithiumHopperOptimizer,
                "Cache inventory lookups and skip item searches for full/cooldown hoppers.");
        lithiumChunkCache = config.getBoolean("lithiumChunkCache", "lithium", lithiumChunkCache,
                "Fast block state caching and spatial section queries.");
    }

    private static void saveLithiumOptions() {
        config.get("lithium", "lithiumAiOptimizer", lithiumAiOptimizer).set(lithiumAiOptimizer);
        config.get("lithium", "lithiumFastCollision", lithiumFastCollision).set(lithiumFastCollision);
        config.get("lithium", "lithiumHopperOptimizer", lithiumHopperOptimizer).set(lithiumHopperOptimizer);
        config.get("lithium", "lithiumChunkCache", lithiumChunkCache).set(lithiumChunkCache);
    }

    private static void loadAdvancedOptions() {
        frustumMargin = (float) config.get("advanced", "frustumMargin", (double) frustumMargin,
                "Margin added to camera frustum bounding boxes to prevent edge pop-in.").getDouble();
        memoryAllocReducer = config.getBoolean("memoryAllocReducer", "advanced", memoryAllocReducer,
                "Use thread-local vector and blockpos pooling to reduce Java GC micro-stutters.");
        lightmapCaching = config.getBoolean("lightmapCaching", "advanced", lightmapCaching,
                "Avoid redundant lightmap texture uploads when torch/daylight conditions are unchanged.");
    }

    private static void saveAdvancedOptions() {
        config.get("advanced", "frustumMargin", (double) frustumMargin).set(frustumMargin);
        config.get("advanced", "memoryAllocReducer", memoryAllocReducer).set(memoryAllocReducer);
        config.get("advanced", "lightmapCaching", lightmapCaching).set(lightmapCaching);
    }

    public static void resetDefaults() {
        replaceVanillaSettings = true;
        showPerformanceHud = false;
        hudPosition = 0;
        fpsLimit = 500;
        useEntityCulling = true;
        maxEntityDistance = 64;
        cullNametags = true;
        useTileEntityCulling = true;
        maxTileEntityDistance = 48;
        useParticleCulling = true;
        maxParticleBudget = 1500;
        useCullLeaves = true;
        useFastMath = true;
        smoothFps = true;
        limitUnfocusedFps = true;
        unfocusedTargetFps = 30;
        chunkUpdateLimit = 2;
        lithiumAiOptimizer = true;
        lithiumFastCollision = true;
        lithiumHopperOptimizer = true;
        lithiumChunkCache = true;
        frustumMargin = 1.0f;
        memoryAllocReducer = true;
        lightmapCaching = true;
        save();
    }
}
