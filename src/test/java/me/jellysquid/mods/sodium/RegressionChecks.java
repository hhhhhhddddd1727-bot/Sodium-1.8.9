package me.jellysquid.mods.sodium;

import me.jellysquid.mods.sodium.client.SodiumClientEvents;
import me.jellysquid.mods.sodium.config.SodiumConfig;
import me.jellysquid.mods.sodium.config.SodiumOptions;
import me.jellysquid.mods.sodium.gui.SodiumVideoSettingsScreen;
import me.jellysquid.mods.sodium.gui.SodiumGuiLayout;
import me.jellysquid.mods.sodium.gui.SodiumTheme;
import me.jellysquid.mods.sodium.gui.components.GuiCycleOption;
import me.jellysquid.mods.sodium.gui.components.GuiOption;
import me.jellysquid.mods.sodium.gui.components.GuiSliderOption;
import me.jellysquid.mods.sodium.gui.components.GuiToggleOption;
import me.jellysquid.mods.sodium.gui.components.TabButton;
import me.jellysquid.mods.sodium.gui.options.SodiumSettingsControls;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.FMLInjectionData;

import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Dependency-free checks that can run without launching Minecraft or OpenGL. */
public final class RegressionChecks {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        File output = new File(args[0]);
        Files.createDirectories(output.toPath());
        File directory = Files.createTempDirectory(output.toPath(), "config-").toFile();
        // Configuration uses the game home to make its stored file name relative.
        Field minecraftHome = FMLInjectionData.class.getDeclaredField("minecraftHome");
        minecraftHome.setAccessible(true);
        minecraftHome.set(null, directory);
        checkConfiguration(directory);
        checkControls();
        checkSettingsTabs();
        checkSearchAndLayout();
        checkGlassLayout();
        checkSliderDragging();
        checkClickFeedback();
        checkShaderResources();
        checkEventHooks();
        System.out.println("Passed " + assertions + " regression assertions.");
    }

    private static void checkConfiguration(File directory) throws Exception {
        SodiumConfig.config = null;
        SodiumConfig.sync();
        SodiumConfig.save();
        SodiumConfig.resetDefaults();

        Map<String, Object> defaults = configValues();
        equal(24, defaults.size(), "Number of persisted options");
        equal(500, defaults.get("fpsLimit"), "Default FPS limit");
        equal(false, defaults.get("showPerformanceHud"), "Default HUD visibility");
        equal(0, defaults.get("hudPosition"), "Default HUD position");
        equal(64, defaults.get("maxEntityDistance"), "Default entity distance");
        equal(48, defaults.get("maxTileEntityDistance"), "Default tile distance");
        equal(1500, defaults.get("maxParticleBudget"), "Default particle budget");
        equal(30, defaults.get("unfocusedTargetFps"), "Default background FPS");
        equal(2, defaults.get("chunkUpdateLimit"), "Default chunk update limit");
        equal(1.0f, defaults.get("frustumMargin"), "Default frustum margin");
        for (Map.Entry<String, Object> entry : defaults.entrySet()) {
            if (entry.getValue() instanceof Boolean && !entry.getKey().equals("showPerformanceHud")) {
                equal(true, entry.getValue(), "Default toggle " + entry.getKey());
            }
        }

        File configFile = new File(directory, "sodium.cfg");
        SodiumConfig.init(configFile);
        check(configFile.isFile(), "Initialization writes config");
        Configuration first = SodiumConfig.config;
        SodiumConfig.init(new File(directory, "unused.cfg"));
        check(first == SodiumConfig.config, "Repeated initialization preserves config");

        // Change every setting and verify the saved file restores all categories.
        for (Map.Entry<String, Object> entry : defaults.entrySet()) {
            Object value = entry.getValue();
            if (value instanceof Boolean) value = !((Boolean) value);
            else if (value instanceof Integer) value = ((Integer) value) + 1;
            else if (value instanceof Float) value = 2.5f;
            setConfig(entry.getKey(), value);
        }
        Map<String, Object> changed = configValues();
        SodiumConfig.save();
        Configuration disk = new Configuration(configFile);
        disk.load();
        equal(4, disk.getCategory("general").size(), "General config keys");
        equal(13, disk.getCategory("performance").size(), "Performance config keys");
        equal(4, disk.getCategory("lithium").size(), "Lithium config keys");
        equal(3, disk.getCategory("advanced").size(), "Advanced config keys");
        for (Map.Entry<String, Object> entry : defaults.entrySet()) setConfig(entry.getKey(), entry.getValue());
        SodiumConfig.sync();
        equal(changed, configValues(), "All values survive save/reload");

        String[] bounded = {"hudPosition", "fpsLimit", "maxEntityDistance", "maxTileEntityDistance",
                "maxParticleBudget", "unfocusedTargetFps", "chunkUpdateLimit"};
        int[] minimum = {0, 30, 16, 16, 200, 5, 1};
        int[] maximum = {1, 510, 128, 96, 5000, 60, 10};
        for (String name : bounded) setConfig(name, -100);
        SodiumConfig.save();
        SodiumConfig.sync();
        for (int i = 0; i < bounded.length; i++) equal(minimum[i], configValues().get(bounded[i]), "Lower bound " + bounded[i]);
        for (String name : bounded) setConfig(name, 10000);
        SodiumConfig.save();
        SodiumConfig.sync();
        for (int i = 0; i < bounded.length; i++) equal(maximum[i], configValues().get(bounded[i]), "Upper bound " + bounded[i]);

        // Existing frustum config deliberately has no clamp, unlike its UI slider.
        SodiumConfig.frustumMargin = 5.5f;
        SodiumConfig.save();
        SodiumConfig.frustumMargin = 1.0f;
        SodiumConfig.sync();
        equal(5.5f, SodiumConfig.frustumMargin, "Frustum file value stays unclamped");

        SodiumConfig.resetDefaults();
        equal(defaults, configValues(), "Reset restores all defaults");
        SodiumConfig.fpsLimit = 420;
        SodiumConfig.sync();
        equal(defaults, configValues(), "Reset persists defaults to disk");
        SodiumConfig.config = null;
    }

    private static void checkControls() {
        final int[] calls = {0};
        GuiToggleOption toggle = new GuiToggleOption(SodiumOptions.PERFORMANCE_HUD, false,
                new GuiToggleOption.ToggleCallback() {
                    @Override
                    public void onToggle(boolean state) {
                        calls[0]++;
                    }
                });
        GuiOption row = toggle;
        row.setBounds(10, 20, 100);
        check(row.isMouseOver(10, 20), "Top-left hit boundary is inclusive");
        check(row.isMouseOver(110, 40), "Bottom-right hit boundary is inclusive");
        check(!row.mouseClicked(111, 40, 0), "Outside clicks ignored");
        check(!row.mouseClicked(50, 30, 1), "Right clicks ignored");
        equal(0, calls[0], "Ignored clicks do not invoke callback");
        check(row.mouseClicked(110, 40, 0), "Toggle click consumed");
        equal(true, toggle.state, "Toggle changed state");
        check(row.mouseClicked(10, 20, 0), "Second toggle click consumed");
        equal(false, toggle.state, "Toggle changed back");
        equal(2, calls[0], "One callback per click");
        row.mouseClickMove(50, 30);
        row.mouseReleased(50, 30);
        equal(2, calls[0], "Drag events do not change toggles");

        final int[] selected = {-1};
        GuiCycleOption cycle = new GuiCycleOption(SodiumOptions.PERFORMANCE_HUD,
                new String[]{"Off", "On", "Auto"}, 0, new GuiCycleOption.CycleCallback() {
                    @Override
                    public void onCycle(int index) {
                        selected[0] = index;
                    }
                });
        cycle.setBounds(0, 0, 100);
        for (int expected : new int[]{1, 2, 0}) {
            check(cycle.mouseClicked(20, 10, 0), "Cycle click consumed");
            equal(expected, cycle.currentIndex, "Cycle selection and wraparound");
            equal(expected, selected[0], "Cycle callback index");
        }

        GuiSliderOption slider = new GuiSliderOption(SodiumOptions.CHUNK_UPDATE_LIMIT, 30, 510, 420, 10, "FPS", null);
        equal("420 fps (420Hz)", slider.getFormattedValue(), "420 FPS display");
        slider.value = 500;
        equal("500 fps", slider.getFormattedValue(), "500 FPS display");
        slider.value = 510;
        slider.setUnlimitedAtMax(true);
        equal("Unlimited", slider.getFormattedValue(), "Unlimited FPS display");
        slider.value = 60;
        equal("60 fps", slider.getFormattedValue(), "Ordinary FPS display");
        slider.suffix = "Blocks";
        slider.value = 48;
        equal("48 Blocks", slider.getFormattedValue(), "Integer unit display");
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.US);
            slider.step = 0.5f;
            slider.value = 1.5f;
            equal("1.5 Blocks", slider.getFormattedValue(), "Fractional unit display");
        } finally {
            Locale.setDefault(previous);
        }
    }

    private static void checkSettingsTabs() throws Exception {
        List<GuiOption> performance = new ArrayList<GuiOption>();
        List<GuiOption> advanced = new ArrayList<GuiOption>();
        SodiumSettingsControls.addPerformanceControls(performance);
        SodiumSettingsControls.addAdvancedControls(advanced);
        equal(13, performance.size(), "Performance tab option count");
        equal(6, advanced.size(), "Advanced tab option count");
        String[] performanceFields = {"useEntityCulling", "maxEntityDistance", "useTileEntityCulling",
                "maxTileEntityDistance", "smoothFps", "useParticleCulling", "maxParticleBudget",
                "useFastMath", "chunkUpdateLimit", "lithiumAiOptimizer", "lithiumFastCollision",
                "lithiumHopperOptimizer", "lithiumChunkCache"};
        String[] advancedFields = {"limitUnfocusedFps", "unfocusedTargetFps", "memoryAllocReducer",
                "lightmapCaching", "cullNametags", "frustumMargin"};
        checkBindings(performance, performanceFields);
        checkBindings(advanced, advancedFields);
        SodiumConfig.resetDefaults();
    }

    private static void checkBindings(List<GuiOption> controls, String[] fields) throws Exception {
        for (int i = 0; i < controls.size(); i++) {
            GuiOption row = controls.get(i);
            Object before = configValues().get(fields[i]);
            if (row instanceof GuiToggleOption) {
                GuiToggleOption toggle = (GuiToggleOption) row;
                equal(before, toggle.state, "Initial toggle binding " + fields[i]);
                row.setBounds(0, 0, 100);
                check(row.mouseClicked(50, 10, 0), "Bound toggle consumes click");
                equal(!((Boolean) before), configValues().get(fields[i]), "Toggle config binding " + fields[i]);
            } else {
                GuiSliderOption slider = (GuiSliderOption) row;
                equal(((Number) before).floatValue(), slider.value, "Initial slider binding " + fields[i]);
                Field field = GuiSliderOption.class.getDeclaredField("callback");
                field.setAccessible(true);
                GuiSliderOption.SliderCallback callback = (GuiSliderOption.SliderCallback) field.get(slider);
                float value = slider.minValue + slider.step;
                callback.onChange(value);
                equal(value, ((Number) configValues().get(fields[i])).floatValue(), "Slider config binding " + fields[i]);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static void checkSearchAndLayout() throws Exception {
        SodiumVideoSettingsScreen screen = new SodiumVideoSettingsScreen();
        Field general = privateField("generalControls");
        List<GuiOption> controls = (List<GuiOption>) general.get(screen);
        controls.add(new GuiToggleOption(SodiumOptions.PERFORMANCE_HUD, false, null));
        controls.add(new GuiSliderOption(SodiumOptions.MAX_ENTITY_DISTANCE, 16, 128, 64, 8, "Blocks", null));
        controls.add(new GuiCycleOption(SodiumOptions.LIGHTMAP_CACHING, new String[]{"Off", "On"}, 0, null));
        Method filter = SodiumVideoSettingsScreen.class.getDeclaredMethod("getFilteredControls");
        filter.setAccessible(true);
        privateField("searchQuery").set(screen, "  ENTITY  ");
        List<GuiOption> result = (List<GuiOption>) filter.invoke(screen);
        equal(1, result.size(), "Search trims spaces and ignores case");
        check(result.get(0) == controls.get(1), "Search finds slider metadata");
        privateField("searchQuery").set(screen, "lightmap");
        check(((List<GuiOption>) filter.invoke(screen)).get(0) == controls.get(2), "Search finds cycle metadata");
        privateField("searchQuery").set(screen, "absent option");
        equal(0, ((List<?>) filter.invoke(screen)).size(), "Unmatched search is empty");
        privateField("searchQuery").set(screen, " ");
        check(filter.invoke(screen) == controls, "Empty search returns entire tab");
        privateField("activeTab").setInt(screen, 1);
        equal(0, ((List<?>) filter.invoke(screen)).size(), "Search stays within active tab");
        privateField("activeTab").setInt(screen, 0);
        screen.width = 640;
        screen.height = 200;
        privateField("scrollOffset").setInt(screen, 11);
        Method layout = SodiumVideoSettingsScreen.class.getDeclaredMethod("layoutCurrentTab");
        layout.setAccessible(true);
        layout.invoke(screen);
        equal(42, privateField("maxScroll").getInt(screen), "Scroll range");
        for (int i = 0; i < controls.size(); i++) {
            equal(170, controls.get(i).x, "Row X position");
            equal(77 + i * 24, controls.get(i).y, "Scrolled row Y position");
            equal(414, controls.get(i).width, "Row width leaves scrollbar gutter");
            equal(20, controls.get(i).height, "Row height");
        }
    }

    private static void checkGlassLayout() throws Exception {
        for (int[] size : new int[][]{{320, 240}, {427, 240}, {640, 360}, {960, 540}}) {
            SodiumGuiLayout layout = new SodiumGuiLayout(size[0], size[1]);
            check(layout.left >= 0 && layout.left + layout.width <= size[0], "Window fits scaled resolution");
            check(layout.rowWidth > 0 && layout.rowX + layout.rowWidth < layout.contentX + layout.contentWidth, "Scrollbar gutter stays outside rows");
            check(layout.optionsBottom < layout.tooltipTop, "Options and details do not overlap");
            check(layout.tooltipTop + layout.tooltipHeight < layout.actionTop, "Details and actions do not overlap");
            check(layout.left + layout.searchWidth < layout.vanillaX, "Toolbar controls do not overlap");
            check(layout.inViewport(layout.rowX, layout.optionsTop), "Viewport boundary is clickable");
            check(!layout.inViewport(layout.rowX, layout.optionsTop - 1), "Clipped header rows cannot consume clicks");
            check(!layout.inViewport(layout.rowX, layout.optionsBottom + 1), "Clipped detail rows cannot consume clicks");
        }
        float oneFrame = SodiumTheme.approach(0, 1, 1.0f / 60);
        check(oneFrame > 0 && oneFrame < 1, "Hover animation eases toward its target");
        float twoFrames = SodiumTheme.approach(oneFrame, 1, 1.0f / 60);
        check(Math.abs(twoFrames - SodiumTheme.approach(0, 1, 1.0f / 30)) < 0.00001f, "Animation is independent of frame rate");
        equal(0.5f, SodiumTheme.approach(0.5f, 1, 0), "Paused animation stays still");
        equal(0xFF808080, SodiumTheme.mix(0xFF000000, 0xFFFFFFFF, 0.5f), "Glass colors interpolate all channels");

        SodiumVideoSettingsScreen screen = new SodiumVideoSettingsScreen();
        screen.width = 320;
        screen.height = 240;
        @SuppressWarnings("unchecked")
        List<GuiOption> controls = (List<GuiOption>) privateField("performanceControls").get(screen);
        SodiumSettingsControls.addPerformanceControls(controls);
        privateField("activeTab").setInt(screen, 2);
        privateField("scrollOffset").setInt(screen, 10000);
        Method layout = SodiumVideoSettingsScreen.class.getDeclaredMethod("layoutCurrentTab");
        layout.setAccessible(true);
        layout.invoke(screen);
        equal(privateField("maxScroll").getInt(screen), privateField("scrollOffset").getInt(screen), "Scroll clamps after resize");
        privateField("searchQuery").set(screen, "fast math");
        layout.invoke(screen);
        equal(0, privateField("scrollOffset").getInt(screen), "Filtering recovers rows after scrolling");
    }

    private static void checkSliderDragging() throws Exception {
        final float[] changed = {-1};
        GuiSliderOption slider = new GuiSliderOption(SodiumOptions.CHUNK_UPDATE_LIMIT, 30, 510, 420, 10, "FPS",
                new GuiSliderOption.SliderCallback() {
                    @Override
                    public void onChange(float value) {
                        changed[0] = value;
                    }
                });
        slider.setBounds(10, 20, 414);
        // The track's position is independent of the formatted value's length.
        Method position = GuiSliderOption.class.getDeclaredMethod("sliderX");
        position.setAccessible(true);
        int x = (Integer) position.invoke(slider);
        slider.value = 30;
        equal(x, position.invoke(slider), "Value labels do not move the track");
        check(slider.mouseClicked(x, 25, 0), "Slider starts dragging");
        equal(30.0f, slider.value, "Slider reaches minimum");
        slider.mouseClickMove(x + 75, 25);
        equal(510.0f, slider.value, "Slider reaches maximum");
        equal(510.0f, changed[0], "Slider callback follows drag");
        slider.mouseReleased(x + 75, 25);
        slider.mouseClickMove(x, 25);
        equal(510.0f, slider.value, "Released slider stops dragging");
    }

    private static void checkShaderResources() throws Exception {
        for (String stage : new String[]{"liquid_glass.vsh", "liquid_glass.fsh", "frost.vsh", "frost.fsh"}) {
            try (InputStream stream = RegressionChecks.class.getResourceAsStream("/assets/sodium/shaders/material/" + stage)) {
                check(stream != null, "Optical material resource is packaged: " + stage);
            }
        }
    }

    private static void checkEventHooks() {
        int count = 0;
        for (Method method : SodiumClientEvents.class.getDeclaredMethods()) {
            if (method.isAnnotationPresent(SubscribeEvent.class)) count++;
        }
        equal(5, count, "All client event hooks retain SubscribeEvent");
    }

    @SuppressWarnings("unchecked")
    private static void checkClickFeedback() throws Exception {
        FeedbackScreen screen = new FeedbackScreen();
        screen.width = 640;
        screen.height = 360;
        SodiumGuiLayout geometry = new SodiumGuiLayout(screen.width, screen.height);
        List<GuiOption> rows = (List<GuiOption>) privateField("generalControls").get(screen);
        rows.add(new GuiToggleOption(SodiumOptions.PERFORMANCE_HUD, false, null));
        rows.add(new GuiCycleOption(SodiumOptions.LIGHTMAP_CACHING, new String[]{"Off", "On"}, 0, null));
        rows.add(new GuiSliderOption(SodiumOptions.MAX_ENTITY_DISTANCE, 16, 128, 64, 8, "Blocks", null));
        Method layout = SodiumVideoSettingsScreen.class.getDeclaredMethod("layoutCurrentTab");
        layout.setAccessible(true);
        layout.invoke(screen);
        screen.click(geometry.rowX + 10, rows.get(0).y + 10, 0);
        equal(1, screen.sounds, "Toggle plays one click");
        screen.click(geometry.rowX + 10, rows.get(1).y + 10, 0);
        equal(2, screen.sounds, "Cycle plays one click");
        GuiSliderOption slider = (GuiSliderOption)rows.get(2);
        Method sliderX = GuiSliderOption.class.getDeclaredMethod("sliderX");
        sliderX.setAccessible(true);
        int trackX = (Integer)sliderX.invoke(slider);
        screen.click(trackX, slider.y + 10, 0);
        equal(3, screen.sounds, "Slider press plays one click");
        screen.drag(trackX + 40, slider.y + 10);
        screen.drag(trackX + 60, slider.y + 10);
        screen.release(trackX + 60, slider.y + 10);
        equal(3, screen.sounds, "Slider movement and release do not repeat the click");
        screen.click(geometry.rowX + 10, rows.get(0).y + 10, 1);
        screen.click(0, 0, 0);
        screen.click(geometry.rowX + 10, geometry.optionsBottom + 1, 0);
        equal(3, screen.sounds, "Right clicks, empty space and clipped content are silent");
        List<TabButton> tabs = (List<TabButton>)privateField("tabButtons").get(screen);
        tabs.add(new TabButton(1, "Quality", geometry.left + 6, geometry.panelTop + 68, geometry.sidebarWidth - 12, 22));
        screen.click(geometry.left + 15, geometry.panelTop + 75, 0);
        equal(4, screen.sounds, "Tab plays one click");
        screen.click(geometry.left + 10, 20, 0);
        equal(5, screen.sounds, "Search press plays one click");
        screen.click(geometry.applyX + 10, geometry.actionTop + 10, 0);
        equal(6, screen.sounds, "Apply plays one click");
        screen.click(geometry.doneX + 10, geometry.actionTop + 10, 0);
        equal(7, screen.sounds, "Done plays one click");
        equal(1, screen.closes, "Done closes settings once");
        screen.click(geometry.closeX + 10, 20, 0);
        equal(8, screen.sounds, "Close plays one click");
        equal(2, screen.closes, "Close closes settings once");
    }

    private static final class FeedbackScreen extends SodiumVideoSettingsScreen {
        int sounds, closes;
        @Override protected void playClick() { sounds++; }
        @Override protected void closeSettings() { closes++; }
        void click(int x, int y, int button) throws Exception { mouseClicked(x, y, button); }
        void drag(int x, int y) { mouseClickMove(x, y, 0, 1); }
        void release(int x, int y) { mouseReleased(x, y, 0); }
    }

    private static Field privateField(String name) throws Exception {
        Field field = SodiumVideoSettingsScreen.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static Map<String, Object> configValues() throws Exception {
        Map<String, Object> values = new LinkedHashMap<String, Object>();
        for (Field field : SodiumConfig.class.getFields()) {
            if (Modifier.isStatic(field.getModifiers()) && field.getType().isPrimitive()) {
                values.put(field.getName(), field.get(null));
            }
        }
        return values;
    }

    private static void setConfig(String name, Object value) throws Exception {
        SodiumConfig.class.getField(name).set(null, value);
    }

    private static void check(boolean condition, String message) {
        assertions++;
        if (!condition) throw new AssertionError(message);
    }

    private static void equal(Object expected, Object actual, String message) {
        check(expected.equals(actual), message + ": expected " + expected + ", got " + actual);
    }
}
