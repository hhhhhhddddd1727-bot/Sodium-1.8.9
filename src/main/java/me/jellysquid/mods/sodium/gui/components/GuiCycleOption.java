package me.jellysquid.mods.sodium.gui.components;

import me.jellysquid.mods.sodium.config.SodiumOptions;
import me.jellysquid.mods.sodium.gui.SodiumTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;

public class GuiCycleOption extends GuiOption {
    public final String[] choices;
    public int currentIndex;
    private final CycleCallback callback;


    public interface CycleCallback {
        void onCycle(int newIndex);
    }

    public GuiCycleOption(SodiumOptions.OptionInfo info, String[] choices, int initialIndex, CycleCallback callback) {
        super(info);
        this.choices = choices;
        this.currentIndex = initialIndex;
        this.callback = callback;
    }

    @Override
    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        if (button == 0 && isMouseOver(mouseX, mouseY)) {
            currentIndex = (currentIndex + 1) % choices.length;
            if (callback != null) {
                callback.onCycle(currentIndex);
            }
            return true;
        }
        return false;
    }

    @Override
    public void draw(Minecraft mc, int mouseX, int mouseY) {
        FontRenderer fr = mc.fontRendererObj;
        float hover = hoverAmount(mouseX, mouseY);
        SodiumTheme.drawLiquidGlassCard(x, y, width, height, hover);
        String choice = choices[currentIndex];
        int pillWidth = Math.min(width / 2, fr.getStringWidth(choice) + 24);
        int pillX = x + width - pillWidth - 8;
        SodiumTheme.drawFittedString(fr, info.name, x + 10, y + (height - 8) / 2,
                pillX - x - 18, SodiumTheme.mix(SodiumTheme.TEXT_MUTED, SodiumTheme.TEXT_WHITE, hover));
        SodiumTheme.drawChoicePill(fr, pillX, y + (height - 16) / 2, pillWidth, 16, choice, hover);
    }
}
