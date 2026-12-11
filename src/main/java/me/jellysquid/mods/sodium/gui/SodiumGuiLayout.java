package me.jellysquid.mods.sodium.gui;

/** Shared geometry for drawing, hit testing, scrolling, and clipping. */
public final class SodiumGuiLayout {
    public final int screenWidth, screenHeight, left, width, sidebarWidth, contentX, contentWidth;
    public final int panelTop = 44, optionsTop = 88;
    public final int panelBottom, optionsBottom, rowX, rowWidth, rowHeight, rowStride;
    public final int tooltipTop, tooltipHeight, actionTop, applyX, doneX;
    public final int searchWidth, vanillaX, vanillaWidth, closeX;

    public SodiumGuiLayout(int screenWidth, int screenHeight) {
        this.screenWidth = screenWidth;
        this.screenHeight = screenHeight;
        width = Math.min(560, Math.max(240, screenWidth - 24));
        left = Math.max(0, (screenWidth - width) / 2);
        sidebarWidth = width < 420 ? 92 : 112;
        contentX = left + sidebarWidth + 10;
        contentWidth = width - sidebarWidth - 10;
        panelBottom = screenHeight - 12;
        actionTop = screenHeight - 38;
        tooltipHeight = screenHeight < 260 ? 34 : 54;
        tooltipTop = actionTop - 6 - tooltipHeight;
        optionsBottom = Math.max(optionsTop, tooltipTop - 8);
        rowX = contentX + 8;
        rowWidth = contentWidth - 24;
        rowHeight = screenHeight < 260 ? 20 : 22;
        rowStride = rowHeight + 4;
        doneX = contentX + contentWidth - 70;
        applyX = doneX - 68;
        searchWidth = width < 420 ? 124 : 172;
        vanillaWidth = width < 420 ? 102 : 148;
        closeX = left + width - 22;
        vanillaX = closeX - vanillaWidth - 8;
    }

    public int viewportHeight() {
        return optionsBottom - optionsTop;
    }

    public int contentHeight(int optionCount) {
        return Math.max(0, optionCount * rowStride - 4);
    }

    public int maxScroll(int optionCount) {
        return Math.max(0, contentHeight(optionCount) - viewportHeight());
    }

    public boolean inViewport(int mouseX, int mouseY) {
        return contains(rowX, optionsTop, rowWidth, viewportHeight(), mouseX, mouseY) && viewportHeight() > 0;
    }

    public static boolean contains(int x, int y, int width, int height, int mouseX, int mouseY) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }
}
