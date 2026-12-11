package me.jellysquid.mods.sodium.gui.components;

import me.jellysquid.mods.sodium.config.SodiumOptions;
import me.jellysquid.mods.sodium.gui.SodiumTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.MathHelper;

public class GuiSliderOption extends GuiOption {
    public float minValue;
    public float maxValue;
    public float value;
    public float step;
    public String suffix;
    public boolean showUnlimitedAtMax = false;
    private final SliderCallback callback;

    private boolean dragging = false;

    public interface SliderCallback {
        void onChange(float newValue);
    }

    public GuiSliderOption(SodiumOptions.OptionInfo info, float min, float max, float current, float step, String suffix, SliderCallback callback) {
        super(info);
        this.minValue = min;
        this.maxValue = max;
        this.value = current;
        this.step = step;
        this.suffix = suffix;
        this.callback = callback;
    }

    public GuiSliderOption setUnlimitedAtMax(boolean unlimited) {
        this.showUnlimitedAtMax = unlimited;
        return this;
    }

    @Override
    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        if (button == 0 && isMouseOver(mouseX, mouseY)) {
            dragging = true;
            updateValueFromMouse(mouseX);
            return true;
        }
        return false;
    }

    @Override
    public void mouseClickMove(int mouseX, int mouseY) {
        if (dragging) {
            updateValueFromMouse(mouseX);
        }
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY) {
        dragging = false;
    }

    public String getFormattedValue() {
        if (showUnlimitedAtMax && value >= maxValue - (step * 0.5f)) {
            return "Unlimited";
        } else if ("FPS".equals(suffix) && (int) value == 420) {
            return "420 fps (420Hz)";
        } else if ("FPS".equals(suffix) && (int) value == 500) {
            return "500 fps";
        } else if ("FPS".equals(suffix)) {
            return ((int) value) + " fps";
        } else if (step >= 1.0f) {
            return ((int) value) + " " + suffix;
        } else {
            return String.format("%.1f", value) + " " + suffix;
        }
    }

    private void updateValueFromMouse(int mouseX) {
        int sliderWidth = sliderWidth();
        int sliderX = sliderX();

        float ratio = (float) (mouseX - sliderX) / (float) sliderWidth;
        ratio = MathHelper.clamp_float(ratio, 0.0f, 1.0f);
        float rawVal = minValue + ratio * (maxValue - minValue);
        if (step > 0.0f) {
            rawVal = Math.round(rawVal / step) * step;
        }
        value = MathHelper.clamp_float(rawVal, minValue, maxValue);
        if (callback != null) {
            callback.onChange(value);
        }
    }

    @Override
    public void draw(Minecraft mc, int mouseX, int mouseY) {
        FontRenderer fr = mc.fontRendererObj;
        float hover = hoverAmount(mouseX, mouseY);
        SodiumTheme.drawLiquidGlassCard(x, y, width, height, hover);
        int sliderX = sliderX();
        SodiumTheme.drawFittedString(fr, info.name, x + 10, y + (height - 8) / 2,
                sliderX - x - 18, SodiumTheme.mix(SodiumTheme.TEXT_MUTED, SodiumTheme.TEXT_WHITE, hover));
        String label = SodiumTheme.fitText(fr, getFormattedValue(), valueWidth());
        fr.drawString(label, x + width - fr.getStringWidth(label) - 8, y + (height - 8) / 2,
                dragging ? SodiumTheme.ACCENT_CYAN_BRIGHT : SodiumTheme.TEXT_WHITE, false);
        float ratio = maxValue > minValue ? (value - minValue) / (maxValue - minValue) : 0;
        SodiumTheme.drawLiquidSlider(sliderX, y, sliderWidth(), height,
                MathHelper.clamp_float(ratio, 0, 1), hover > 0.1f, dragging);
    }

    private int valueWidth() {
        return Math.min(84, Math.max(38, width / 3));
    }

    private int sliderWidth() {
        return Math.min(75, Math.max(36, width / 4));
    }

    private int sliderX() {
        return x + width - valueWidth() - sliderWidth() - 16;
    }
}
