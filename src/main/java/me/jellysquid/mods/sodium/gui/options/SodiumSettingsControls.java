package me.jellysquid.mods.sodium.gui.options;

import me.jellysquid.mods.sodium.config.SodiumConfig;
import me.jellysquid.mods.sodium.config.SodiumOptions;
import me.jellysquid.mods.sodium.gui.components.GuiCycleOption;
import me.jellysquid.mods.sodium.gui.components.GuiOption;
import me.jellysquid.mods.sodium.gui.components.GuiSliderOption;
import me.jellysquid.mods.sodium.gui.components.GuiToggleOption;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;

import java.util.List;

/** Builds each tab's options without owning screen layout or input state. */
public final class SodiumSettingsControls {
    private SodiumSettingsControls() {
    }

    /** Display changes must be applied by the screen outside input callbacks. */
    public interface DisplayChangeListener {
        void setFullscreenTogglePending(boolean pending);

        void requestGuiScaleChange();
    }

    public static void addGeneralControls(List<GuiOption> generalControls, final Minecraft mc, final DisplayChangeListener displayChanges) {
        final GameSettings gs = mc.gameSettings;

        // Sync framerate limit with SodiumConfig
        if (SodiumConfig.fpsLimit >= 510) {
            gs.limitFramerate = (int) GameSettings.Options.FRAMERATE_LIMIT.getValueMax();
        } else if (SodiumConfig.fpsLimit <= 250) {
            gs.limitFramerate = SodiumConfig.fpsLimit;
        } else {
            gs.limitFramerate = (int) GameSettings.Options.FRAMERATE_LIMIT.getValueMax();
        }

        generalControls.add(new GuiSliderOption(new SodiumOptions.OptionInfo("Render Distance", "Controls the visible chunk radius around the player.", "★★★★★ High Impact", "12 Chunks"),
                2.0f, 16.0f, gs.renderDistanceChunks, 1.0f, "Chunks", new GuiSliderOption.SliderCallback() {
            @Override
            public void onChange(float newValue) {
                gs.renderDistanceChunks = (int) newValue;
                gs.saveOptions();
            }
        }));

        generalControls.add(new GuiSliderOption(new SodiumOptions.OptionInfo("Simulation Distance", "Radius of actively ticked world chunks around the player.", "★★★☆☆ Moderate Impact", "12 Chunks"),
                2.0f, 16.0f, gs.renderDistanceChunks, 1.0f, "Chunks", new GuiSliderOption.SliderCallback() {
            @Override
            public void onChange(float newValue) {
            }
        }));

        generalControls.add(new GuiCycleOption(new SodiumOptions.OptionInfo("Brightness", "Sets the gamma brightness level of shadows and dark areas.", "None", "Default"),
                new String[]{"Moody", "Default", "Bright"}, gs.gammaSetting > 0.8f ? 2 : (gs.gammaSetting > 0.2f ? 1 : 0), new GuiCycleOption.CycleCallback() {
            @Override
            public void onCycle(int newIndex) {
                gs.gammaSetting = (newIndex == 2) ? 1.0f : (newIndex == 1 ? 0.5f : 0.0f);
                gs.saveOptions();
            }
        }));

        generalControls.add(new GuiCycleOption(new SodiumOptions.OptionInfo("GUI Scale", "Changes the interface scale and font sizing.", "None", "Auto"),
                new String[]{"Auto", "1x", "2x", "3x"}, gs.guiScale, new GuiCycleOption.CycleCallback() {
            @Override
            public void onCycle(int newIndex) {
                gs.guiScale = newIndex;
                gs.saveOptions();
                displayChanges.requestGuiScaleChange();
            }
        }));

        generalControls.add(new GuiCycleOption(new SodiumOptions.OptionInfo("Fullscreen Mode", "Toggles full monitor display or windowed mode.", "None", "Off"),
                new String[]{"Off", "On"}, gs.fullScreen ? 1 : 0, new GuiCycleOption.CycleCallback() {
            @Override
            public void onCycle(int newIndex) {
                gs.fullScreen = (newIndex == 1);
                if (mc.isFullScreen() != gs.fullScreen) {
                    displayChanges.setFullscreenTogglePending(true);
                } else {
                    displayChanges.setFullscreenTogglePending(false);
                }
                gs.saveOptions();
            }
        }));

        generalControls.add(new GuiToggleOption(new SodiumOptions.OptionInfo("VSync", "Synchronizes frame updates to display refresh rate to eliminate tearing.", "None", "Personal Preference"),
                gs.enableVsync, new GuiToggleOption.ToggleCallback() {
            @Override
            public void onToggle(boolean newState) {
                gs.enableVsync = newState;
                gs.saveOptions();
            }
        }));

        // Max Framerate slider with 500 FPS, 420 FPS, and Unlimited
        float currentFps = SodiumConfig.fpsLimit >= 510 ? 510.0f : SodiumConfig.fpsLimit;
        generalControls.add(new GuiSliderOption(new SodiumOptions.OptionInfo("Max Framerate", "Limits maximum rendered frames per second. Supports 420 FPS (420Hz), 500 FPS, and Unlimited.", "★★☆☆☆ Input Delay", "500 fps"),
                30.0f, 510.0f, currentFps, 10.0f, "FPS", new GuiSliderOption.SliderCallback() {
            @Override
            public void onChange(float newValue) {
                int limit = (int) newValue;
                SodiumConfig.fpsLimit = limit;
                if (limit >= 510) {
                    gs.limitFramerate = (int) GameSettings.Options.FRAMERATE_LIMIT.getValueMax();
                } else if (limit <= 250) {
                    gs.limitFramerate = limit;
                } else {
                    gs.limitFramerate = (int) GameSettings.Options.FRAMERATE_LIMIT.getValueMax();
                }
                SodiumConfig.save();
                gs.saveOptions();
            }
        }).setUnlimitedAtMax(true));

        generalControls.add(new GuiCycleOption(new SodiumOptions.OptionInfo("Attack Indicator", "Position of the combat cooldown crosshair or hotbar indicator.", "None", "Crosshair"),
                new String[]{"Crosshair", "Hotbar", "Off"}, 0, new GuiCycleOption.CycleCallback() {
            @Override
            public void onCycle(int newIndex) {
            }
        }));

        generalControls.add(new GuiToggleOption(SodiumOptions.PERFORMANCE_HUD, SodiumConfig.showPerformanceHud, new GuiToggleOption.ToggleCallback() {
            @Override
            public void onToggle(boolean newState) {
                SodiumConfig.showPerformanceHud = newState;
                SodiumConfig.save();
            }
        }));

        generalControls.add(new GuiCycleOption(new SodiumOptions.OptionInfo("Graphics API", "Active backend renderer pipeline.", "None", "OpenGL 3.2"),
                new String[]{"OpenGL 3.2", "Compatibility"}, 0, new GuiCycleOption.CycleCallback() {
            @Override
            public void onCycle(int newIndex) {
            }
        }));
    }

    public static void addQualityControls(List<GuiOption> qualityControls, final Minecraft mc) {
        final GameSettings gs = mc.gameSettings;

        qualityControls.add(new GuiCycleOption(new SodiumOptions.OptionInfo("Graphics Quality", "Fancy enables transparent foliage, water highlights, and detailed biome gradients.", "★★★★☆ High Impact", "Fancy"),
                new String[]{"Fast", "Fancy"}, gs.fancyGraphics ? 1 : 0, new GuiCycleOption.CycleCallback() {
            @Override
            public void onCycle(int newIndex) {
                gs.fancyGraphics = (newIndex == 1);
                mc.renderGlobal.loadRenderers();
                gs.saveOptions();
            }
        }));

        qualityControls.add(new GuiToggleOption(new SodiumOptions.OptionInfo("Improved Transparency", "Renders translucent layers with correct depth sorting and specular blending.", "★★★☆☆ Moderate Impact", "Enabled"),
                true, new GuiToggleOption.ToggleCallback() {
            @Override
            public void onToggle(boolean newState) {
            }
        }));

        qualityControls.add(new GuiCycleOption(new SodiumOptions.OptionInfo("Clouds", "Toggles volumetric, fast 2D, or disabled sky clouds.", "★★★☆☆ Moderate Impact", "Fast / Off"),
                new String[]{"Off", "Fast", "Fancy"}, gs.clouds, new GuiCycleOption.CycleCallback() {
            @Override
            public void onCycle(int newIndex) {
                gs.clouds = newIndex;
                gs.saveOptions();
            }
        }));

        qualityControls.add(new GuiCycleOption(new SodiumOptions.OptionInfo("Particles", "Controls general particle emission density.", "★★★☆☆ Moderate Impact", "Decreased / Minimal"),
                new String[]{"All", "Decreased", "Minimal"}, gs.particleSetting, new GuiCycleOption.CycleCallback() {
            @Override
            public void onCycle(int newIndex) {
                gs.particleSetting = newIndex;
                gs.saveOptions();
            }
        }));

        qualityControls.add(new GuiCycleOption(new SodiumOptions.OptionInfo("Smooth Lighting", "Applies smooth ambient occlusion gradients across block corners.", "★★★☆☆ Moderate Impact", "Minimum"),
                new String[]{"Off", "Minimum", "Maximum"}, gs.ambientOcclusion, new GuiCycleOption.CycleCallback() {
            @Override
            public void onCycle(int newIndex) {
                gs.ambientOcclusion = newIndex;
                mc.renderGlobal.loadRenderers();
                gs.saveOptions();
            }
        }));

        qualityControls.add(new GuiToggleOption(SodiumOptions.CULL_LEAVES, SodiumConfig.useCullLeaves, new GuiToggleOption.ToggleCallback() {
            @Override
            public void onToggle(boolean newState) {
                SodiumConfig.useCullLeaves = newState;
                mc.renderGlobal.loadRenderers();
                SodiumConfig.save();
            }
        }));
    }

    public static void addPerformanceControls(List<GuiOption> performanceControls) {
        performanceControls.add(new GuiToggleOption(SodiumOptions.ENTITY_CULLING, SodiumConfig.useEntityCulling, new GuiToggleOption.ToggleCallback() {
            @Override
            public void onToggle(boolean newState) {
                SodiumConfig.useEntityCulling = newState;
                SodiumConfig.save();
            }
        }));

        performanceControls.add(new GuiSliderOption(SodiumOptions.MAX_ENTITY_DISTANCE,
                16.0f, 128.0f, SodiumConfig.maxEntityDistance, 8.0f, "Blocks", new GuiSliderOption.SliderCallback() {
            @Override
            public void onChange(float newValue) {
                SodiumConfig.maxEntityDistance = (int) newValue;
                SodiumConfig.save();
            }
        }));

        performanceControls.add(new GuiToggleOption(SodiumOptions.TILE_ENTITY_CULLING, SodiumConfig.useTileEntityCulling, new GuiToggleOption.ToggleCallback() {
            @Override
            public void onToggle(boolean newState) {
                SodiumConfig.useTileEntityCulling = newState;
                SodiumConfig.save();
            }
        }));

        performanceControls.add(new GuiSliderOption(SodiumOptions.MAX_TILE_ENTITY_DISTANCE,
                16.0f, 96.0f, SodiumConfig.maxTileEntityDistance, 8.0f, "Blocks", new GuiSliderOption.SliderCallback() {
            @Override
            public void onChange(float newValue) {
                SodiumConfig.maxTileEntityDistance = (int) newValue;
                SodiumConfig.save();
            }
        }));

        performanceControls.add(new GuiToggleOption(SodiumOptions.SMOOTH_FPS, SodiumConfig.smoothFps, new GuiToggleOption.ToggleCallback() {
            @Override
            public void onToggle(boolean newState) {
                SodiumConfig.smoothFps = newState;
                SodiumConfig.save();
            }
        }));

        performanceControls.add(new GuiToggleOption(SodiumOptions.PARTICLE_CULLING, SodiumConfig.useParticleCulling, new GuiToggleOption.ToggleCallback() {
            @Override
            public void onToggle(boolean newState) {
                SodiumConfig.useParticleCulling = newState;
                SodiumConfig.save();
            }
        }));

        performanceControls.add(new GuiSliderOption(new SodiumOptions.OptionInfo("Max Particle Budget", "Maximum number of simultaneous active particles allowed.", "★★★☆☆ Moderate Impact", "1500"),
                200.0f, 3000.0f, SodiumConfig.maxParticleBudget, 100.0f, "Particles", new GuiSliderOption.SliderCallback() {
            @Override
            public void onChange(float newValue) {
                SodiumConfig.maxParticleBudget = (int) newValue;
                SodiumConfig.save();
            }
        }));

        performanceControls.add(new GuiToggleOption(SodiumOptions.FAST_MATH, SodiumConfig.useFastMath, new GuiToggleOption.ToggleCallback() {
            @Override
            public void onToggle(boolean newState) {
                SodiumConfig.useFastMath = newState;
                SodiumConfig.save();
            }
        }));

        performanceControls.add(new GuiSliderOption(SodiumOptions.CHUNK_UPDATE_LIMIT,
                1.0f, 8.0f, SodiumConfig.chunkUpdateLimit, 1.0f, "Updates", new GuiSliderOption.SliderCallback() {
            @Override
            public void onChange(float newValue) {
                SodiumConfig.chunkUpdateLimit = (int) newValue;
                SodiumConfig.save();
            }
        }));

        // Lithium Optimizations
        performanceControls.add(new GuiToggleOption(SodiumOptions.LITHIUM_AI_OPTIMIZER, SodiumConfig.lithiumAiOptimizer, new GuiToggleOption.ToggleCallback() {
            @Override
            public void onToggle(boolean newState) {
                SodiumConfig.lithiumAiOptimizer = newState;
                SodiumConfig.save();
            }
        }));

        performanceControls.add(new GuiToggleOption(SodiumOptions.LITHIUM_FAST_COLLISION, SodiumConfig.lithiumFastCollision, new GuiToggleOption.ToggleCallback() {
            @Override
            public void onToggle(boolean newState) {
                SodiumConfig.lithiumFastCollision = newState;
                SodiumConfig.save();
            }
        }));

        performanceControls.add(new GuiToggleOption(SodiumOptions.LITHIUM_HOPPER_OPTIMIZER, SodiumConfig.lithiumHopperOptimizer, new GuiToggleOption.ToggleCallback() {
            @Override
            public void onToggle(boolean newState) {
                SodiumConfig.lithiumHopperOptimizer = newState;
                SodiumConfig.save();
            }
        }));

        performanceControls.add(new GuiToggleOption(SodiumOptions.LITHIUM_CHUNK_CACHE, SodiumConfig.lithiumChunkCache, new GuiToggleOption.ToggleCallback() {
            @Override
            public void onToggle(boolean newState) {
                SodiumConfig.lithiumChunkCache = newState;
                SodiumConfig.save();
            }
        }));
    }

    public static void addAdvancedControls(List<GuiOption> advancedControls) {
        advancedControls.add(new GuiToggleOption(SodiumOptions.LIMIT_UNFOCUSED_FPS, SodiumConfig.limitUnfocusedFps, new GuiToggleOption.ToggleCallback() {
            @Override
            public void onToggle(boolean newState) {
                SodiumConfig.limitUnfocusedFps = newState;
                SodiumConfig.save();
            }
        }));

        advancedControls.add(new GuiSliderOption(new SodiumOptions.OptionInfo("Unfocused FPS Target", "Target framerate when Minecraft window is inactive / minimized.", "Power Saver", "30 FPS"),
                5.0f, 60.0f, SodiumConfig.unfocusedTargetFps, 5.0f, "FPS", new GuiSliderOption.SliderCallback() {
            @Override
            public void onChange(float newValue) {
                SodiumConfig.unfocusedTargetFps = (int) newValue;
                SodiumConfig.save();
            }
        }));

        advancedControls.add(new GuiToggleOption(SodiumOptions.MEMORY_ALLOC_REDUCER, SodiumConfig.memoryAllocReducer, new GuiToggleOption.ToggleCallback() {
            @Override
            public void onToggle(boolean newState) {
                SodiumConfig.memoryAllocReducer = newState;
                SodiumConfig.save();
            }
        }));

        advancedControls.add(new GuiToggleOption(SodiumOptions.LIGHTMAP_CACHING, SodiumConfig.lightmapCaching, new GuiToggleOption.ToggleCallback() {
            @Override
            public void onToggle(boolean newState) {
                SodiumConfig.lightmapCaching = newState;
                SodiumConfig.save();
            }
        }));

        advancedControls.add(new GuiToggleOption(new SodiumOptions.OptionInfo("Cull Nametags", "Skip rendering player and mob nametags when outside camera view.", "★★☆☆☆ Minor Boost", "Enabled"),
                SodiumConfig.cullNametags, new GuiToggleOption.ToggleCallback() {
            @Override
            public void onToggle(boolean newState) {
                SodiumConfig.cullNametags = newState;
                SodiumConfig.save();
            }
        }));

        advancedControls.add(new GuiSliderOption(new SodiumOptions.OptionInfo("Frustum Margin", "Padding distance added to camera frustum to eliminate edge pop-in.", "Safety Margin", "1.0 Block"),
                0.0f, 3.0f, SodiumConfig.frustumMargin, 0.5f, "Blocks", new GuiSliderOption.SliderCallback() {
            @Override
            public void onChange(float newValue) {
                SodiumConfig.frustumMargin = newValue;
                SodiumConfig.save();
            }
        }));
    }

}
