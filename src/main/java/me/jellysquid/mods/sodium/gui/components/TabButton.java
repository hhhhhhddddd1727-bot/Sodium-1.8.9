package me.jellysquid.mods.sodium.gui.components;

import me.jellysquid.mods.sodium.gui.SodiumTheme;
import net.minecraft.client.Minecraft;

public class TabButton {
    public final int id;
    public final String title;
    public int x;
    public int y;
    public int width;
    public int height;
    private float hoverAmount;
    private float selectionAmount;

    public TabButton(int id, String title, int x, int y, int width, int height) {
        this.id = id;
        this.title = title;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public boolean isMouseOver(int mouseX, int mouseY) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    public void draw(Minecraft mc, int mouseX, int mouseY, boolean isSelected) {
        hoverAmount = SodiumTheme.animate(hoverAmount, isMouseOver(mouseX, mouseY) ? 1 : 0);
        selectionAmount = SodiumTheme.animate(selectionAmount, isSelected ? 1 : 0);
        SodiumTheme.drawLiquidTab(mc.fontRendererObj, x, y, width, height, title, selectionAmount, hoverAmount);
    }
}
