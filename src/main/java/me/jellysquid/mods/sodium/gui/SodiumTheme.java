package me.jellysquid.mods.sodium.gui;

import net.minecraft.client.gui.FontRenderer;
import me.jellysquid.mods.sodium.gui.shader.LiquidGlassRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

/** Rounded glass materials rendered with Minecraft's compatibility pipeline. */
public final class SodiumTheme {
    public static final int GLASS_BG_SCREEN = 0x08000000;
    public static final int GLASS_PANEL_TOP = 0xE6F9F9FB;
    public static final int GLASS_PANEL_BOTTOM = 0xE6F9F9FB;
    public static final int GLASS_SIDEBAR_TOP = 0x64FAFAFC;
    public static final int GLASS_SIDEBAR_BOTTOM = 0x78F8F8FA;
    public static final int SPECULAR_TOP = 0x66FFFFFF;
    public static final int BORDER_SUBTLE = 0x18202028;
    public static final int ACCENT_CYAN = 0xFF007AFF;
    public static final int ACCENT_CYAN_BRIGHT = 0xFF0062CC;
    public static final int ACCENT_CYAN_AURA = 0x18007AFF;
    public static final int TEXT_WHITE = 0xFF202126;
    public static final int TEXT_TITLE = 0xFF18191D;
    public static final int TEXT_MUTED = 0xFF48494F;
    public static final int TEXT_DIM = 0xFF64656B;

    private static final int CORNER_STEPS = 8;
    private static final int POINTS = (CORNER_STEPS + 1) * 4;
    private static final double[] ARC_X = new double[POINTS];
    private static final double[] ARC_Y = new double[POINTS];
    private static long lastFrame;
    private static float frameSeconds = 1.0f / 60.0f;
    private static float lightX, lightY;

    static {
        for (int i = 0; i < POINTS; i++) {
            int corner = i / (CORNER_STEPS + 1);
            double angle = Math.toRadians(180 + corner * 90 + (i % (CORNER_STEPS + 1)) * 90.0 / CORNER_STEPS);
            ARC_X[i] = Math.cos(angle);
            ARC_Y[i] = Math.sin(angle);
        }
    }

    private SodiumTheme() {
    }

    public static void beginFrame(int mouseX, int mouseY) {
        long now = System.nanoTime();
        frameSeconds = lastFrame == 0 ? 1.0f / 60.0f : Math.min(0.05f, Math.max(0.0f, (now - lastFrame) / 1_000_000_000.0f));
        if (lastFrame == 0 || now - lastFrame > 500_000_000L) {
            lightX = mouseX;
            lightY = mouseY;
        }
        lastFrame = now;
        lightX = animate(lightX, mouseX);
        lightY = animate(lightY, mouseY);
    }

    public static float animate(float value, float target) {
        return approach(value, target, frameSeconds);
    }

    public static float approach(float value, float target, float seconds) {
        float result = value + (target - value) * (1.0f - (float) Math.exp(-14.0f * Math.max(0.0f, seconds)));
        return Math.abs(target - result) < 0.001f ? target : result;
    }

    public static int mix(int first, int second, float amount) {
        amount = Math.max(0, Math.min(1, amount));
        int color = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int a = first >>> shift & 255;
            int b = second >>> shift & 255;
            color |= Math.round(a + (b - a) * amount) << shift;
        }
        return color;
    }

    private static void beginSolid() {
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
    }

    private static void endSolid() {
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1, 1, 1, 1);
    }

    private static void vertex(WorldRenderer wr, double x, double y, int color) {
        wr.pos(x, y, 0).color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24).endVertex();
    }

    public static void drawRect(double left, double top, double right, double bottom, int color) {
        drawGradientRect(left, top, right, bottom, color, color);
    }

    public static void drawGradientRect(double left, double top, double right, double bottom, int first, int last) {
        if (right <= left || bottom <= top) return;
        beginSolid();
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        vertex(wr, right, top, first);
        vertex(wr, left, top, first);
        vertex(wr, left, bottom, last);
        vertex(wr, right, bottom, last);
        tessellator.draw();
        endSolid();
    }

    private static double pointX(int i, double x, double width, double radius) {
        int corner = i / (CORNER_STEPS + 1);
        return x + (corner == 0 || corner == 3 ? radius : width - radius) + ARC_X[i] * radius;
    }

    private static double pointY(int i, double y, double height, double radius) {
        int corner = i / (CORNER_STEPS + 1);
        return y + (corner < 2 ? radius : height - radius) + ARC_Y[i] * radius;
    }

    public static void drawRoundedGradient(double x, double y, double width, double height, double radius, int first, int last) {
        if (width <= 0 || height <= 0) return;
        radius = Math.max(0, Math.min(radius, Math.min(width, height) * 0.5));
        beginSolid();
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        wr.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
        vertex(wr, x + width * 0.5, y + height * 0.5, mix(first, last, 0.5f));
        for (int step = 0; step <= POINTS; step++) {
            int i = (POINTS - 1 - step + POINTS) % POINTS;
            double py = pointY(i, y, height, radius);
            vertex(wr, pointX(i, x, width, radius), py, mix(first, last, (float) ((py - y) / height)));
        }
        tessellator.draw();
        endSolid();
    }

    public static void drawRoundedBorder(double x, double y, double width, double height, double radius, double thickness, int first, int last) {
        if (width <= thickness * 2 || height <= thickness * 2) return;
        radius = Math.max(0, Math.min(radius, Math.min(width, height) * 0.5));
        double innerRadius = Math.max(0, radius - thickness);
        beginSolid();
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < POINTS; i++) {
            int next = (i + 1) % POINTS;
            double py = pointY(i, y, height, radius);
            double ny = pointY(next, y, height, radius);
            int color = mix(first, last, (float) ((py - y) / height));
            int nextColor = mix(first, last, (float) ((ny - y) / height));
            vertex(wr, pointX(next, x, width, radius), ny, nextColor);
            vertex(wr, pointX(i, x, width, radius), py, color);
            vertex(wr, pointX(i, x + thickness, width - 2 * thickness, innerRadius), pointY(i, y + thickness, height - 2 * thickness, innerRadius), color);
            vertex(wr, pointX(next, x + thickness, width - 2 * thickness, innerRadius), pointY(next, y + thickness, height - 2 * thickness, innerRadius), nextColor);
        }
        tessellator.draw();
        endSolid();
    }

    private static void shadow(double x, double y, double width, double height, double radius) {
        for (int step = 8; step >= 1; step--) {
            double spread = step * 0.65;
            drawRoundedGradient(x - spread, y - spread + 1.5, width + spread * 2, height + spread * 2,
                    radius + spread, 0x02000000, 0x05000000);
        }
    }

    private static void glass(double x, double y, double width, double height, double radius, int first, int last, float hover, boolean elevated) {
        if (width <= 2 || height <= 2) return;
        if (elevated) shadow(x, y, width, height, radius);
        int tint = mix(first, last, 0.5f);
        if (LiquidGlassRenderer.draw(x, y, width, height, radius, tint, hover, lightX, lightY, height > 35 ? 6 : 0.8f)) return;
        // Readable neutral fallback for graphics drivers without GLSL 1.20.
        drawRoundedGradient(x, y, width, height, radius, first | 0xFF000000, last | 0xFF000000);
        drawRoundedBorder(x, y, width, height, radius, 0.6, 0x70FFFFFF, 0x18101018);
    }

    public static void drawLiquidGlassPanel(int x, int y, int width, int height, int first, int last) {
        glass(x, y, width, height, Math.min(16, height * 0.5), first, last, 0, true);
    }

    public static void drawContentSurface(int x, int y, int width, int height) {
        shadow(x, y, width, height, 16);
        drawRoundedGradient(x, y, width, height, 16, GLASS_PANEL_TOP, GLASS_PANEL_BOTTOM);
    }

    public static void drawLiquidGlassCard(int x, int y, int width, int height, float hover) {
        if (hover > 0.005f) drawRoundedGradient(x, y, width, height, 6,
                mix(0x00FFFFFF, 0x48FFFFFF, hover), mix(0x00FFFFFF, 0x48FFFFFF, hover));
        drawRect(x + 10, y + height + 1, x + width - 10, y + height + 1.5, 0x10202028);
    }

    public static void drawLiquidTab(FontRenderer fr, int x, int y, int width, int height, String title, float selected, float hover) {
        if (selected > 0.005f || hover > 0.005f) {
            float amount = Math.max(selected, hover * 0.4f);
            glass(x, y, width, height, height * 0.5, mix(0x00FFFFFF, 0x96FFFFFF, amount),
                    mix(0x00FFFFFF, 0x96FFFFFF, amount), hover, selected > 0.5f);
        }
        drawFittedString(fr, title, x + 12, y + (height - 8) / 2, width - 20,
                mix(TEXT_MUTED, TEXT_TITLE, Math.max(selected, hover)));
    }

    public static void drawLiquidToggle(int x, int y, float checked, float hover) {
        int track = mix(0xFFBCBDC3, 0xFF34C759, checked);
        drawRoundedGradient(x, y, 28, 16, 8, track, track);
        double knobX = x + 1.5 + checked * 12;
        double knobY = y + 1.5;
        LiquidGlassRenderer.captureControl(knobX, knobY, 13, 13);
        glass(knobX, knobY, 13, 13, 6.5, mix(0xEEFFFFFF, 0x70FFFFFF, hover),
                mix(0xEEFFFFFF, 0x70FFFFFF, hover), hover, true);
    }

    public static void drawLiquidSlider(int x, int y, int width, int height, float ratio, boolean hovered, boolean dragging) {
        ratio = Math.max(0, Math.min(1, ratio));
        int trackY = y + (height - 4) / 2;
        drawRoundedGradient(x, trackY, width, 4, 2, 0xFFCED0D5, 0xFFCED0D5);
        int filled = (int)(ratio * width);
        if (filled > 0) drawRoundedGradient(x, trackY, filled, 4, 2, ACCENT_CYAN, ACCENT_CYAN);
        double thumbWidth = dragging ? 16 : 13;
        double thumbX = x + filled - thumbWidth * 0.5;
        double thumbY = y + (height - 12) * 0.5;
        LiquidGlassRenderer.captureControl(thumbX, thumbY, thumbWidth, 12);
        glass(thumbX, thumbY, thumbWidth, 12, 6,
                dragging ? 0x48FFFFFF : 0xE8FFFFFF, dragging ? 0x48FFFFFF : 0xE8FFFFFF,
                hovered || dragging ? 1 : 0, true);
    }

    public static void drawChoicePill(FontRenderer fr, int x, int y, int width, int height, String choice, float hover) {
        glass(x, y, width, height, height * 0.5, mix(0x88FFFFFF, 0xB0FFFFFF, hover), mix(0x88FFFFFF, 0xB0FFFFFF, hover), hover, false);
        drawFittedString(fr, choice, x + 7, y + (height - 8) / 2, width - 19, TEXT_WHITE);
        drawRect(x + width - 9, y + height / 2 - 1, x + width - 5, y + height / 2, TEXT_DIM);
        drawRect(x + width - 8, y + height / 2, x + width - 6, y + height / 2 + 1, TEXT_DIM);
    }

    public static void drawLiquidButton(FontRenderer fr, int x, int y, int width, int height, String text, boolean hovered, boolean primary) {
        glass(x, y, width, height, height * 0.5,
                primary ? (hovered ? 0xEC007AFF : 0xDE007AFF) : (hovered ? 0xB8FFFFFF : 0x90FFFFFF),
                primary ? 0xDE007AFF : 0x90FFFFFF, hovered ? 1 : 0, true);
        String fitted = fitText(fr, text, width - 12);
        fr.drawString(fitted, x + (width - fr.getStringWidth(fitted)) / 2, y + (height - 8) / 2, primary ? 0xFFFFFFFF : TEXT_WHITE, false);
    }

    public static void drawLiquidCloseButton(FontRenderer fr, int x, int y, int width, int height, boolean hovered) {
        glass(x, y, width, height, height * 0.5, hovered ? 0xB8FFFFFF : 0x90FFFFFF, hovered ? 0xB8FFFFFF : 0x90FFFFFF, hovered ? 1 : 0, false);
        int cx = x + width / 2, cy = y + height / 2;
        for (int i = -3; i <= 3; i++) {
            drawRect(cx + i, cy + i, cx + i + 1, cy + i + 1, TEXT_MUTED);
            drawRect(cx + i, cy - i, cx + i + 1, cy - i + 1, TEXT_MUTED);
        }
    }

    public static String fitText(FontRenderer fr, String text, int width) {
        if (width <= 0) return "";
        if (fr.getStringWidth(text) <= width) return text;
        String dots = "...";
        if (fr.getStringWidth(dots) > width) return fr.trimStringToWidth(dots, width);
        return fr.trimStringToWidth(text, width - fr.getStringWidth(dots)) + dots;
    }

    public static void drawFittedString(FontRenderer fr, String text, int x, int y, int width, int color) {
        fr.drawString(fitText(fr, text, width), x, y, color, false);
    }
}
