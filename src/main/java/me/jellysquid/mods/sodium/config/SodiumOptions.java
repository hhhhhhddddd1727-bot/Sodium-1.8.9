package me.jellysquid.mods.sodium.config;

public class SodiumOptions {

    public static class OptionInfo {
        public final String name;
        public final String description;
        public final String performanceImpact;
        public final String recommendation;

        public OptionInfo(String name, String description, String performanceImpact, String recommendation) {
            this.name = name;
            this.description = description;
            this.performanceImpact = performanceImpact;
            this.recommendation = recommendation;
        }
    }

    public static final OptionInfo ENTITY_CULLING = new OptionInfo(
            "Entity Culling",
            "Skips rendering living entities that are outside the camera view frustum or behind walls. Dramatically boosts FPS in crowded areas and PvP lobbies.",
            "★★★★★ High Boost",
            "Enabled"
    );

    public static final OptionInfo MAX_ENTITY_DISTANCE = new OptionInfo(
            "Entity Render Distance",
            "Sets the maximum block distance at which entities are rendered. Reducing this helps significantly in multiplayer servers with high player counts.",
            "★★★★☆ Moderate Boost",
            "64 Blocks"
    );

    public static final OptionInfo TILE_ENTITY_CULLING = new OptionInfo(
            "Tile Entity Culling",
            "Culls distant and off-screen tile entities such as chests, signs, banners, mob spawners, and beacons. Essential for Skyblock and large storage rooms.",
            "★★★★★ High Boost",
            "Enabled"
    );

    public static final OptionInfo MAX_TILE_ENTITY_DISTANCE = new OptionInfo(
            "Tile Entity Distance",
            "The maximum block distance to render tile entities. Lowering this provides major performance gains in bases with hundreds of chests.",
            "★★★★☆ Moderate Boost",
            "48 Blocks"
    );

    public static final OptionInfo PARTICLE_CULLING = new OptionInfo(
            "Particle Culling",
            "Stops rendering particles that are not visible on your screen, and caps extreme particle bursts caused by explosions or potion effects.",
            "★★★☆☆ Noticeable Boost",
            "Enabled"
    );

    public static final OptionInfo CULL_LEAVES = new OptionInfo(
            "Smart Cull Leaves",
            "Culls hidden interior faces of leaves enclosed inside tree foliage. Keeps trees looking lush while eliminating thousands of redundant quads in forests.",
            "★★★★☆ Moderate Boost",
            "Enabled"
    );

    public static final OptionInfo FAST_MATH = new OptionInfo(
            "Sodium Fast Math",
            "Replaces vanilla trigonometry tables with optimized, CPU-cache-aligned math routines. Reduces CPU cache misses during animation processing.",
            "★★★☆☆ Noticeable Boost",
            "Enabled"
    );

    public static final OptionInfo SMOOTH_FPS = new OptionInfo(
            "Smooth FPS (Frame Pacing)",
            "Stabilizes frame delivery times and suppresses extreme FPS swings (e.g. from 1000 down to 200). Eliminates micro-stuttering and GPU frame queue stalls.",
            "★★★★★ Smoothness",
            "Enabled"
    );

    public static final OptionInfo LIMIT_UNFOCUSED_FPS = new OptionInfo(
            "Throttle Unfocused FPS",
            "Clamps frame rate to a low target when the Minecraft window loses focus (alt-tabbed). Saves power, reduces GPU heat and laptop fan noise.",
            "★★★★★ Energy Saver",
            "Enabled (30 FPS)"
    );

    public static final OptionInfo CHUNK_UPDATE_LIMIT = new OptionInfo(
            "Chunk Updates Limit",
            "Limits the number of chunk updates processed per frame to eliminate micro-stuttering while traveling fast through worlds.",
            "★★★★☆ Smooths FPS",
            "2 Updates"
    );

    public static final OptionInfo MEMORY_ALLOC_REDUCER = new OptionInfo(
            "Memory Alloc Reducer",
            "Reuses thread-local vectors and block positions during rendering, reducing Java Garbage Collector pressure and eliminating GC freeze spikes.",
            "★★★★☆ Reduces Stutter",
            "Enabled"
    );

    public static final OptionInfo LIGHTMAP_CACHING = new OptionInfo(
            "Lightmap Caching",
            "Skips redundant dynamic lightmap texture uploads when ambient lighting conditions haven't changed.",
            "★★★☆☆ Noticeable Boost",
            "Enabled"
    );

    public static final OptionInfo PERFORMANCE_HUD = new OptionInfo(
            "Performance HUD",
            "Displays a sleek on-screen overlay showing real-time FPS, 1% Low FPS, frame time, culled entity statistics, and memory usage.",
            "Informational",
            "Personal Preference"
    );

    public static final OptionInfo REPLACE_VANILLA_SETTINGS = new OptionInfo(
            "Sodium Settings Menu",
            "Replaces the vanilla Video Settings screen with this modern Sodium interface. A button is provided to access OptiFine shader settings at any time.",
            "Interface",
            "Enabled"
    );

    // Lithium Optimizations
    public static final OptionInfo LITHIUM_AI_OPTIMIZER = new OptionInfo(
            "Lithium AI Optimizer",
            "Throttles expensive AI goal selector evaluation for distant or inactive mobs. Greatly boosts TPS near crowded farms and villages.",
            "★★★★★ High TPS Boost",
            "Enabled"
    );

    public static final OptionInfo LITHIUM_FAST_COLLISION = new OptionInfo(
            "Lithium Fast Collision",
            "Performs zero-allocation spatial collision checks and early-out bounding box tests, accelerating entity physics.",
            "★★★★☆ Major TPS Boost",
            "Enabled"
    );

    public static final OptionInfo LITHIUM_HOPPER_OPTIMIZER = new OptionInfo(
            "Lithium Hopper Optimizer",
            "Caches inventory searches and skips polling full or cooldown hoppers, eliminating severe tile tick lag in storage rooms.",
            "★★★★★ High TPS Boost",
            "Enabled"
    );

    public static final OptionInfo LITHIUM_CHUNK_CACHE = new OptionInfo(
            "Lithium Chunk Cache",
            "Caches hot block state queries and optimizes spatial entity section lookups for faster world updates.",
            "★★★☆☆ Noticeable Boost",
            "Enabled"
    );
}
