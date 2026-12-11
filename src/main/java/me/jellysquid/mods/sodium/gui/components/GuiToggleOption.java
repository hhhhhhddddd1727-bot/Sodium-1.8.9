package me.jellysquid.mods.sodium.gui.components;

import me.jellysquid.mods.sodium.config.SodiumOptions;
import me.jellysquid.mods.sodium.gui.SodiumTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;

public class GuiToggleOption extends GuiOption {
    public boolean state;
    private final ToggleCallback callback;
    private float visualState;

    public interface ToggleCallback {
        void onToggle(boolean newState);
    }

    public GuiToggleOption(SodiumOptions.OptionInfo info, boolean initialState, ToggleCallback callback) {
        super(info);
        this.state = initialState;
        this.visualState = initialState ? 1 : 0;
        this.callback = callback;
    }

    @Override
    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        if (button == 0 && isMouseOver(mouseX, mouseY)) {
            state = !state;
            if (callback != null) {
                callback.onToggle(state);
            }
            return true;
        }
        return false;
    }

    @Override
    public void draw(Minecraft mc, int mouseX, int mouseY) {
        FontRenderer fr = mc.fontRendererObj;
        float hover = hoverAmount(mouseX, mouseY);
        visualState = SodiumTheme.animate(visualState, state ? 1 : 0);
        SodiumTheme.drawLiquidGlassCard(x, y, width, height, hover);
        SodiumTheme.drawFittedString(fr, info.name, x + 10, y + (height - 8) / 2,
                width - 52, SodiumTheme.mix(SodiumTheme.TEXT_MUTED, SodiumTheme.TEXT_WHITE, hover));
        SodiumTheme.drawLiquidToggle(x + width - 34, y + (height - 16) / 2, visualState, hover);
    }
}
