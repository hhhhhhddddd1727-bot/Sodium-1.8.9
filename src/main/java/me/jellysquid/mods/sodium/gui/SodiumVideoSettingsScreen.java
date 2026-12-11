package me.jellysquid.mods.sodium.gui;

import me.jellysquid.mods.sodium.SodiumMod;
import me.jellysquid.mods.sodium.compat.OptiFineCompat;
import me.jellysquid.mods.sodium.config.SodiumConfig;
import me.jellysquid.mods.sodium.config.SodiumOptions;
import me.jellysquid.mods.sodium.gui.components.GuiOption;
import me.jellysquid.mods.sodium.gui.components.TabButton;
import me.jellysquid.mods.sodium.gui.options.SodiumSettingsControls;
import me.jellysquid.mods.sodium.gui.shader.LiquidGlassRenderer;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiVideoSettings;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class SodiumVideoSettingsScreen extends GuiScreen {
    private final GuiScreen parentScreen;
    private int activeTab = 0;
    private static final String[] TAB_NAMES = {"General", "Quality", "Performance", "Advanced"};
    private SodiumGuiLayout layout;
    private final SodiumGuiClip optionClip = new SodiumGuiClip();

    private final List<TabButton> tabButtons = new ArrayList<TabButton>();
    private final List<GuiOption> generalControls = new ArrayList<GuiOption>();
    private final List<GuiOption> qualityControls = new ArrayList<GuiOption>();
    private final List<GuiOption> performanceControls = new ArrayList<GuiOption>();
    private final List<GuiOption> advancedControls = new ArrayList<GuiOption>();

    public static boolean bypassSodiumRedirect = false;

    // Scrolling support
    private int scrollOffset = 0;
    private int maxScroll = 0;

    // Deferred actions for safe display and resolution switching
    private boolean pendingFullscreenToggle = false;
    private boolean pendingGuiScaleChange = false;
    private final SodiumSettingsControls.DisplayChangeListener displayChanges = new SodiumSettingsControls.DisplayChangeListener() {
        @Override
        public void setFullscreenTogglePending(boolean pending) {
            pendingFullscreenToggle = pending;
        }

        @Override
        public void requestGuiScaleChange() {
            pendingGuiScaleChange = true;
        }
    };

    // Search bar
    private String searchQuery = "";
    private boolean searchFocused = false;

    public SodiumVideoSettingsScreen() {
        this(null);
    }

    public SodiumVideoSettingsScreen(GuiScreen parent) {
        this.parentScreen = parent;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);


        this.buttonList.clear();
        this.tabButtons.clear();
        this.generalControls.clear();
        this.qualityControls.clear();
        this.performanceControls.clear();
        this.advancedControls.clear();

        int previousScroll = this.scrollOffset;
        this.scrollOffset = 0;

        SodiumGuiLayout geometry = getLayout();
        for (int i = 0; i < TAB_NAMES.length; i++) {
            tabButtons.add(new TabButton(i, TAB_NAMES[i], geometry.left + 6,
                    geometry.panelTop + 42 + i * 26, geometry.sidebarWidth - 12, 22));
        }

        SodiumSettingsControls.addGeneralControls(generalControls, mc, displayChanges);
        SodiumSettingsControls.addQualityControls(qualityControls, mc);
        SodiumSettingsControls.addPerformanceControls(performanceControls);
        SodiumSettingsControls.addAdvancedControls(advancedControls);

        layoutCurrentTab();
        this.scrollOffset = Math.max(0, Math.min(this.maxScroll, previousScroll));
        layoutCurrentTab();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        // Release our framebuffers before a deferred close-time display change.
        LiquidGlassRenderer.release();
        if (this.pendingFullscreenToggle) {
            this.pendingFullscreenToggle = false;
            if (this.mc != null && this.mc.isFullScreen() != this.mc.gameSettings.fullScreen) {
                try {
                    this.mc.toggleFullscreen();
                    this.mc.gameSettings.fullScreen = this.mc.isFullScreen();
                    this.mc.gameSettings.saveOptions();
                } catch (Throwable t) {
                    SodiumMod.LOGGER.error("Failed to toggle fullscreen on GUI close", t);
                }
            }
        }
    }

    private void layoutCurrentTab() {
        SodiumGuiLayout geometry = getLayout();
        List<GuiOption> controls = getFilteredControls();
        maxScroll = geometry.maxScroll(controls.size());
        scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset));
        for (int i = 0; i < controls.size(); i++) {
            GuiOption option = controls.get(i);
            option.setBounds(geometry.rowX, geometry.optionsTop + i * geometry.rowStride - scrollOffset, geometry.rowWidth);
            option.height = geometry.rowHeight;
        }
    }

    private SodiumGuiLayout getLayout() {
        if (layout == null || layout.screenWidth != width || layout.screenHeight != height) {
            layout = new SodiumGuiLayout(width, height);
        }
        return layout;
    }

    private List<GuiOption> getFilteredControls() {
        List<GuiOption> currentList;
        switch (activeTab) {
            case 0: currentList = generalControls; break;
            case 1: currentList = qualityControls; break;
            case 2: currentList = performanceControls; break;
            case 3: currentList = advancedControls; break;
            default: currentList = generalControls; break;
        }

        if (searchQuery == null || searchQuery.trim().isEmpty()) {
            return currentList;
        }

        String q = searchQuery.trim().toLowerCase();
        List<GuiOption> filtered = new ArrayList<GuiOption>();
        for (GuiOption item : currentList) {
            String name = item.info.name;

            if (name.toLowerCase().contains(q)) {
                filtered.add(item);
            }
        }
        return filtered;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int dWheel = Mouse.getEventDWheel();
        if (dWheel != 0) {
            int scrollDelta = (dWheel > 0) ? -getLayout().rowStride : getLayout().rowStride;
            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset + scrollDelta));
            layoutCurrentTab();
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_F && (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL))) {
            searchFocused = true;
            return;
        }
        if (searchFocused) {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                searchFocused = false;
            } else if (keyCode == Keyboard.KEY_BACK) {
                if (searchQuery.length() > 0) {
                    searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
                    scrollOffset = 0;
                    layoutCurrentTab();
                }
            } else if (typedChar >= 32 && typedChar <= 126 && searchQuery.length() < 128) {
                searchQuery += typedChar;
                scrollOffset = 0;
                layoutCurrentTab();
            }
            return;
        }

        if (keyCode == Keyboard.KEY_ESCAPE) {
            SodiumConfig.save();
            this.mc.displayGuiScreen(this.parentScreen);
            return;
        }

        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void handleKeyboardInput() throws IOException {
        int k = Keyboard.getEventKey();
        if (k == Keyboard.KEY_F11 && Keyboard.getEventKeyState()) {
            this.pendingFullscreenToggle = true;
            this.mc.gameSettings.fullScreen = !this.mc.isFullScreen();
            this.mc.gameSettings.saveOptions();
            return;
        }
        super.handleKeyboardInput();
    }

    @Override
    public void updateScreen() {
        super.updateScreen();

        if (this.pendingFullscreenToggle) {
            this.pendingFullscreenToggle = false;
            if (this.mc != null && this.mc.isFullScreen() != this.mc.gameSettings.fullScreen) {
                LiquidGlassRenderer.release();
                try {
                    this.mc.toggleFullscreen();
                    this.mc.gameSettings.fullScreen = this.mc.isFullScreen();
                    this.mc.gameSettings.saveOptions();
                } catch (Throwable t) {
                    SodiumMod.LOGGER.error("Failed to safely toggle fullscreen mode", t);
                    this.mc.gameSettings.fullScreen = this.mc.isFullScreen();
                }
                
            }
        }

        if (this.pendingGuiScaleChange) {
            this.pendingGuiScaleChange = false;
            if (this.mc != null) {
                ScaledResolution sr = new ScaledResolution(this.mc);
                this.setWorldAndResolution(this.mc, sr.getScaledWidth(), sr.getScaledHeight());
            }
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        SodiumGuiLayout geometry = getLayout();
        searchFocused = mouseButton == 0 && SodiumGuiLayout.contains(geometry.left, 12, geometry.searchWidth, 22, mouseX, mouseY);
        if (searchFocused) { playClick(); return; }
        if (mouseButton == 0 && SodiumGuiLayout.contains(geometry.closeX, 12, 22, 22, mouseX, mouseY)) {
            playClick();
            closeSettings();
            return;
        }
        if (mouseButton == 0 && SodiumGuiLayout.contains(geometry.vanillaX, 12, geometry.vanillaWidth, 22, mouseX, mouseY)) {
            playClick();
            SodiumConfig.save();
            bypassSodiumRedirect = true;
            mc.displayGuiScreen(new GuiVideoSettings(parentScreen, mc.gameSettings));
            return;
        }
        if (mouseButton == 0) {
            for (TabButton tab : tabButtons) {
                if (tab.isMouseOver(mouseX, mouseY)) {
                    playClick();
                    activeTab = tab.id;
                    scrollOffset = 0;
                    layoutCurrentTab();
                    return;
                }
            }
        }
        if (mouseButton == 0 && SodiumGuiLayout.contains(geometry.applyX, geometry.actionTop, 60, 24, mouseX, mouseY)) {
            playClick();
            SodiumConfig.save();
            return;
        }
        if (mouseButton == 0 && SodiumGuiLayout.contains(geometry.doneX, geometry.actionTop, 60, 24, mouseX, mouseY)) {
            playClick();
            closeSettings();
            return;
        }
        if (geometry.inViewport(mouseX, mouseY)) {
            // Callbacks can resize the screen: consume one click from a snapshot.
            for (GuiOption option : new ArrayList<GuiOption>(getFilteredControls())) {
                if (option.mouseClicked(mouseX, mouseY, mouseButton)) {
                    playClick();
                    return;
                }
            }
        }
    }

    protected void playClick() {
        if (mc != null) mc.getSoundHandler().playSound(
                PositionedSoundRecord.create(new ResourceLocation("gui.button.press"), 1.0F));
    }

    protected void closeSettings() {
        SodiumConfig.save();
        mc.displayGuiScreen(parentScreen);
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
        if (clickedMouseButton == 0) {
            List<GuiOption> currentList = new ArrayList<GuiOption>(getFilteredControls());
            for (GuiOption item : currentList) {
                item.mouseClickMove(mouseX, mouseY);
            }
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        super.mouseReleased(mouseX, mouseY, state);
        List<GuiOption> currentList = new ArrayList<GuiOption>(getFilteredControls());
        for (GuiOption item : currentList) {
            item.mouseReleased(mouseX, mouseY);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        SodiumTheme.beginFrame(mouseX, mouseY);
        SodiumGuiLayout geometry = getLayout();
        if (mc.theWorld == null) drawDefaultBackground();
        SodiumTheme.drawGradientRect(0, 0, width, height, SodiumTheme.GLASS_BG_SCREEN, 0x10000000);
        LiquidGlassRenderer.captureBackdrop(width, height);
        SodiumTheme.drawLiquidGlassPanel(geometry.left, geometry.panelTop, geometry.sidebarWidth,
                geometry.panelBottom - geometry.panelTop, SodiumTheme.GLASS_SIDEBAR_TOP, SodiumTheme.GLASS_SIDEBAR_BOTTOM);
        SodiumTheme.drawContentSurface(geometry.contentX, geometry.panelTop, geometry.contentWidth,
                geometry.panelBottom - geometry.panelTop);
        LiquidGlassRenderer.captureLayers();
        drawToolbar(geometry, mouseX, mouseY);
        drawSidebar(geometry, mouseX, mouseY);
        drawContentHeader(geometry);
        SodiumOptions.OptionInfo hovered = drawOptions(geometry, mouseX, mouseY);
        drawDescription(geometry, hovered);
        SodiumTheme.drawLiquidButton(fontRendererObj, geometry.applyX, geometry.actionTop, 60, 24, "Apply",
                SodiumGuiLayout.contains(geometry.applyX, geometry.actionTop, 60, 24, mouseX, mouseY), false);
        SodiumTheme.drawLiquidButton(fontRendererObj, geometry.doneX, geometry.actionTop, 60, 24, "Done",
                SodiumGuiLayout.contains(geometry.doneX, geometry.actionTop, 60, 24, mouseX, mouseY), true);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void drawToolbar(SodiumGuiLayout g, int mouseX, int mouseY) {
        FontRenderer fr = fontRendererObj;
        SodiumTheme.drawLiquidGlassPanel(g.left, 12, g.searchWidth, 22,
                searchFocused ? 0xB0FFFFFF : 0x90FFFFFF, 0x90FFFFFF);
        SodiumTheme.drawRoundedBorder(g.left + 9, 19, 7, 7, 3.5, 1, SodiumTheme.TEXT_MUTED, SodiumTheme.TEXT_MUTED);
        SodiumTheme.drawRect(g.left + 15, 25, g.left + 18, 26, SodiumTheme.TEXT_MUTED);
        String search = searchQuery.isEmpty() ? (searchFocused ? "" : "Search settings...") : searchQuery;
        if (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0) search += "_";
        fr.drawString(fr.trimStringToWidth(search, g.searchWidth - 32, !searchQuery.isEmpty()), g.left + 23, 19,
                searchQuery.isEmpty() ? SodiumTheme.TEXT_DIM : SodiumTheme.TEXT_WHITE, false);
        String vanilla = OptiFineCompat.isPresent() ? "OptiFine Settings" : "Vanilla Settings";
        if (g.width < 420) vanilla = OptiFineCompat.isPresent() ? "OptiFine" : "Vanilla";
        SodiumTheme.drawLiquidButton(fr, g.vanillaX, 12, g.vanillaWidth, 22, vanilla,
                SodiumGuiLayout.contains(g.vanillaX, 12, g.vanillaWidth, 22, mouseX, mouseY), false);
        SodiumTheme.drawLiquidCloseButton(fr, g.closeX, 12, 22, 22,
                SodiumGuiLayout.contains(g.closeX, 12, 22, 22, mouseX, mouseY));
    }

    private void drawSidebar(SodiumGuiLayout g, int mouseX, int mouseY) {
        SodiumTheme.drawFittedString(fontRendererObj, "\u00A7lSodium", g.left + 12, g.panelTop + 12,
                g.sidebarWidth - 24, SodiumTheme.TEXT_TITLE);
        SodiumTheme.drawFittedString(fontRendererObj, "v" + SodiumMod.VERSION, g.left + 12, g.panelTop + 25,
                g.sidebarWidth - 24, SodiumTheme.TEXT_DIM);
        for (TabButton tab : tabButtons) tab.draw(mc, mouseX, mouseY, tab.id == activeTab);
        if (height >= 280) {
            SodiumTheme.drawFittedString(fontRendererObj, "Minecraft 1.8.9", g.left + 12, g.panelBottom - 30,
                    g.sidebarWidth - 24, SodiumTheme.TEXT_DIM);
            SodiumTheme.drawFittedString(fontRendererObj, "Forge edition", g.left + 12, g.panelBottom - 18,
                    g.sidebarWidth - 24, SodiumTheme.TEXT_DIM);
        }
    }

    private void drawContentHeader(SodiumGuiLayout g) {
        SodiumTheme.drawFittedString(fontRendererObj, "\u00A7l" + TAB_NAMES[activeTab], g.contentX + 12,
                g.panelTop + 12, g.contentWidth - 24, SodiumTheme.TEXT_TITLE);
        String count = getFilteredControls().size() + " settings";
        fontRendererObj.drawString(count, g.contentX + 12, g.panelTop + 26, SodiumTheme.TEXT_DIM, false);
        SodiumTheme.drawGradientRect(g.contentX + 12, g.optionsTop - 5, g.contentX + g.contentWidth - 12,
                g.optionsTop - 4, SodiumTheme.BORDER_SUBTLE, 0x05FFFFFF);
    }

    private SodiumOptions.OptionInfo drawOptions(SodiumGuiLayout g, int mouseX, int mouseY) {
        List<GuiOption> controls = getFilteredControls();
        SodiumOptions.OptionInfo hovered = null;
        boolean inside = g.inViewport(mouseX, mouseY);
        if (g.viewportHeight() > 0) {
            ScaledResolution resolution = new ScaledResolution(mc);
            optionClip.begin(resolution.getScaleFactor(), mc.displayHeight, g.rowX, g.optionsTop, g.rowWidth, g.viewportHeight());
            try {
                for (GuiOption option : controls) {
                    if (option.y + option.height >= g.optionsTop && option.y <= g.optionsBottom) {
                        option.draw(mc, inside ? mouseX : Integer.MIN_VALUE, inside ? mouseY : Integer.MIN_VALUE);
                        if (inside && option.isMouseOver(mouseX, mouseY)) hovered = option.info;
                    }
                }
                if (controls.isEmpty()) {
                    SodiumTheme.drawFittedString(fontRendererObj, "No matching settings", g.rowX + 10,
                            g.optionsTop + 10, g.rowWidth - 20, SodiumTheme.TEXT_MUTED);
                }
                if (scrollOffset > 0) SodiumTheme.drawGradientRect(g.rowX, g.optionsTop, g.rowX + g.rowWidth,
                        g.optionsTop + 5, 0xC0F9F9FB, 0x00F9F9FB);
                if (scrollOffset < maxScroll) SodiumTheme.drawGradientRect(g.rowX, g.optionsBottom - 5,
                        g.rowX + g.rowWidth, g.optionsBottom, 0x00F9F9FB, 0xC0F9F9FB);
            } finally {
                optionClip.end();
            }
        }
        if (maxScroll > 0 && g.viewportHeight() > 0) {
            int trackX = g.contentX + g.contentWidth - 10;
            int trackHeight = g.viewportHeight();
            SodiumTheme.drawRoundedGradient(trackX, g.optionsTop, 3, trackHeight, 1.5, 0x18000000, 0x18000000);
            int thumbHeight = Math.min(trackHeight, Math.max(16, trackHeight * trackHeight / Math.max(1, g.contentHeight(controls.size()))));
            int thumbY = g.optionsTop + (int) ((float) scrollOffset / maxScroll * (trackHeight - thumbHeight));
            SodiumTheme.drawRoundedGradient(trackX, thumbY, 3, thumbHeight, 1.5, 0x885C5C64, 0x885C5C64);
        }
        return hovered;
    }

    private void drawDescription(SodiumGuiLayout g, SodiumOptions.OptionInfo info) {
        int x = g.contentX + 8, width = g.contentWidth - 16;
        SodiumTheme.drawRect(x + 10, g.tooltipTop, x + width - 10, g.tooltipTop + 0.5, SodiumTheme.BORDER_SUBTLE);
        String title = info == null ? "Setting details" : info.name;
        String description = info == null ? "Hover a setting for details. Use Ctrl+F to search this tab." : info.description;
        SodiumTheme.drawFittedString(fontRendererObj, title, x + 10, g.tooltipTop + 8, width - 20, SodiumTheme.TEXT_WHITE);
        int lines = g.tooltipHeight < 40 ? 1 : 2;
        boolean badges = info != null && width >= 320 && g.tooltipHeight >= 40;
        int textWidth = width - (badges ? 126 : 20);
        List<String> wrapped = fontRendererObj.listFormattedStringToWidth(description, textWidth);
        for (int i = 0; i < Math.min(lines, wrapped.size()); i++) {
            SodiumTheme.drawFittedString(fontRendererObj, wrapped.get(i), x + 10, g.tooltipTop + 21 + i * 10, textWidth, SodiumTheme.TEXT_MUTED);
        }
        if (badges) {
            int badgeX = x + width - 108;
            SodiumTheme.drawFittedString(fontRendererObj, info.performanceImpact, badgeX, g.tooltipTop + 22, 98, SodiumTheme.ACCENT_CYAN_BRIGHT);
            SodiumTheme.drawFittedString(fontRendererObj, info.recommendation, badgeX, g.tooltipTop + 34, 98, SodiumTheme.TEXT_DIM);
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return true;
    }
}
