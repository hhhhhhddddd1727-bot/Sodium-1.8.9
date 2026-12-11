package me.jellysquid.mods.sodium.gui.components;

import me.jellysquid.mods.sodium.config.SodiumOptions;
import me.jellysquid.mods.sodium.gui.SodiumTheme;
import net.minecraft.client.Minecraft;

/** Shared bounds, metadata, and input contract for a settings row. */
public abstract class GuiOption {
    public final SodiumOptions.OptionInfo info;
    public int x;
    public int y;
    public int width;
    public int height;
    private float hoverAmount;

    protected GuiOption(SodiumOptions.OptionInfo info) {
        this.info = info;
        this.height = 20;
    }

    public void setBounds(int x, int y, int width) {
        this.x = x;
        this.y = y;
        this.width = width;
    }

    public boolean isMouseOver(int mouseX, int mouseY) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    protected float hoverAmount(int mouseX, int mouseY) {
        hoverAmount = SodiumTheme.animate(hoverAmount, isMouseOver(mouseX, mouseY) ? 1 : 0);
        return hoverAmount;
    }

    public abstract boolean mouseClicked(int mouseX, int mouseY, int button);

    public abstract void draw(Minecraft mc, int mouseX, int mouseY);

    public void mouseClickMove(int mouseX, int mouseY) {
        // Only controls with a drag interaction need to handle this.
    }

    public void mouseReleased(int mouseX, int mouseY) {
        // Only controls with a drag interaction need to handle this.
    }
}
