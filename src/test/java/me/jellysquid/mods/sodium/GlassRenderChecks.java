package me.jellysquid.mods.sodium;

import me.jellysquid.mods.sodium.gui.SodiumGuiClip;
import me.jellysquid.mods.sodium.gui.SodiumGuiLayout;
import me.jellysquid.mods.sodium.gui.SodiumTheme;
import me.jellysquid.mods.sodium.gui.shader.LiquidGlassRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.Pbuffer;
import org.lwjgl.opengl.PixelFormat;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;

/** Optional offscreen OpenGL checks. The preview labels use a desktop font. */
public final class GlassRenderChecks {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        File output = new File(args[0]);
        Files.createDirectories(output.toPath());
        Pbuffer buffer = new Pbuffer(1280, 720, new PixelFormat(8, 24, 0), null, null);
        try {
            buffer.makeCurrent();
            OpenGlHelper.initializeTextures();
            setupCanvas();
            checkRoundedGeometry();
            checkClip();
            checkOpticalMaterial();
            drawPreview();
            GL11.glFinish();
            check(GL11.glGetError() == GL11.GL_NO_ERROR, "Glass rendering leaves no OpenGL errors");
            BufferedImage image = capture();
            labelPreview(image);
            File file = new File(output, "liquid-glass-material-preview.png");
            ImageIO.write(image, "png", file);
            System.out.println("Passed " + assertions + " OpenGL assertions. Preview: " + file.getAbsolutePath());
        } finally {
            LiquidGlassRenderer.release();
            buffer.destroy();
        }
    }

    private static void checkOpticalMaterial() {
        SodiumTheme.drawRect(0, 0, 640, 360, 0xFF305080);
        // High contrast stripes expose actual sampling displacement at a rounded rim.
        for (int x = 0; x < 640; x += 8) SodiumTheme.drawRect(x, 0, x + 4, 360, 0xFF90C070);
        check(LiquidGlassRenderer.captureBackdrop(640, 360), "Production optical shader compiles and captures the framebuffer");
        BufferedImage before = capture();
        int program = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int binding = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean alpha = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        check(LiquidGlassRenderer.draw(100, 60, 200, 120, 20, 0x00FFFFFF, 0, 90, 40, 0), "Optical lens renders");
        BufferedImage after = capture();
        check(before.getRGB(50, 50) == after.getRGB(50, 50), "Backdrop stays sharp outside the lens");
        check(before.getRGB(200, 120) == after.getRGB(200, 120), "Rounded corner leaves the backdrop untouched");
        int changedEdges = 0;
        for (int y = 160; y < 320; y++) for (int x = 202; x < 212; x++) {
            if (before.getRGB(x, y) != after.getRGB(x, y)) changedEdges++;
        }
        check(changedEdges > 100, "Lens bends and lights the actual striped backdrop at its rim");
        int redBefore = before.getRGB(203, 200) >> 16 & 255;
        int redAfter = after.getRGB(203, 200) >> 16 & 255;
        check(redAfter > redBefore + 60, "Edge refraction moves the adjacent bright stripe into a dark stripe (" + redBefore + " -> " + redAfter + ")");
        check(GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM) == program, "Optical material restores shader program");
        check(GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D) == binding, "Optical material restores texture binding");
        check(GL11.glIsEnabled(GL11.GL_CULL_FACE) == cull, "Optical material restores face culling");
        check(GL11.glIsEnabled(GL11.GL_ALPHA_TEST) == alpha, "Optical material restores alpha testing");
        check(GL11.glGetInteger(0x8CA6) == 0, "Downsampled blur restores the original framebuffer");
        check(LiquidGlassRenderer.draw(320, 60, 180, 120, 20, 0x00FFFFFF, 0, 300, 40, 6), "Frosted material renders");
        BufferedImage frosted = capture();
        int frostedRed = frosted.getRGB(800, 240) >> 16 & 255;
        check(frostedRed > 65 && frostedRed < 135, "Gaussian frost blends high contrast backdrop stripes (" + frostedRed + ")");
        LiquidGlassRenderer.captureLayers();
        SodiumTheme.drawLiquidToggle(110, 100, 1, 1);
        SodiumTheme.drawLiquidSlider(160, 100, 75, 22, 0.55f, true, true);
        check(GL11.glGetError() == GL11.GL_NO_ERROR, "Layer capture and track refraction leave no GL errors");
        LiquidGlassRenderer.release();
        check(LiquidGlassRenderer.captureBackdrop(640, 360), "Material recreates its resources after closing");
        GL11.glViewport(100, 50, 800, 600);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glLoadIdentity();
        GL11.glOrtho(0, 400, 300, 0, -1000, 1000);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        SodiumTheme.drawRect(0, 0, 400, 300, 0xFF305080);
        check(LiquidGlassRenderer.captureBackdrop(400, 300), "Framebuffer textures resize with the viewport");
        check(LiquidGlassRenderer.draw(10, 10, 80, 30, 15, 0x80FFFFFF, 1, 10, 10, 1), "Resized material draws");
        ByteBuffer resizedPixel = BufferUtils.createByteBuffer(4);
        GL11.glReadPixels(180, 600, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, resizedPixel);
        check((resizedPixel.get(0) & 255) > 100, "Lens sampling accounts for a shifted viewport and GUI scale");
        LiquidGlassRenderer.release();
        setupCanvas();
    }

    private static void setupCanvas() {
        GL11.glViewport(0, 0, 1280, 720);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glLoadIdentity();
        GL11.glOrtho(0, 640, 360, 0, -1000, 1000);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glLoadIdentity();
        GlStateManager.disableDepth();
        GlStateManager.enableCull();
        GL11.glClearColor(0, 0, 0, 1);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
    }

    private static void checkRoundedGeometry() {
        SodiumTheme.drawRoundedGradient(10, 10, 100, 40, 12, 0xFFFFFFFF, 0xFFFFFFFF);
        ByteBuffer corner = BufferUtils.createByteBuffer(4);
        ByteBuffer center = BufferUtils.createByteBuffer(4);
        GL11.glReadPixels(20, 699, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, corner);
        GL11.glReadPixels(120, 659, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, center);
        check((corner.get(0) & 255) < 5, "Rounded corner leaves backdrop visible");
        check((center.get(0) & 255) > 250, "Rounded body renders with face culling enabled");
        SodiumTheme.drawRoundedBorder(130, 10, 100, 40, 12, 2, 0xFFFFFFFF, 0xFFFFFFFF);
        GL11.glReadPixels(360, 697, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, center);
        check((center.get(0) & 255) > 250, "Rounded border renders with face culling enabled");
    }

    private static void checkClip() {
        SodiumGuiClip clip = new SodiumGuiClip();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(100, 200, 300, 400);
        clip.begin(2, 720, 30, 50, 200, 200);
        IntBuffer box = BufferUtils.createIntBuffer(16);
        GL11.glGetInteger(GL11.GL_SCISSOR_BOX, box);
        check(box.get(0) == 100 && box.get(1) == 220 && box.get(2) == 300 && box.get(3) == 380, "Viewport intersects existing scissor");
        clip.end();
        GL11.glGetInteger(GL11.GL_SCISSOR_BOX, box);
        check(box.get(0) == 100 && box.get(1) == 200 && box.get(2) == 300 && box.get(3) == 400, "Viewport restores scissor bounds");
        check(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), "Viewport preserves enabled scissor state");
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        clip.begin(2, 720, 0, 0, 100, 100);
        clip.end();
        check(!GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), "Viewport restores disabled scissor state");
    }

    private static void drawPreview() {
        SodiumTheme.beginFrame(420, 120);
        // An abstract backdrop makes transmission visible without pretending to be a game screenshot.
        SodiumTheme.drawGradientRect(0, 0, 640, 360, 0xFF70B7D1, 0xFF427D73);
        SodiumTheme.drawRoundedGradient(-50, 70, 190, 180, 80, 0xFFCE82A2, 0xFF795882);
        SodiumTheme.drawRoundedGradient(-60, 250, 330, 160, 70, 0xFF7C9F62, 0xFF416B52);
        SodiumTheme.drawRoundedGradient(380, -100, 370, 260, 110, 0xFFBAC8AC, 0xFF4D8396);
        // Fine landmarks remain crisp outside the glass and bend at its edges.
        for (int x = 8; x < 160; x += 28) SodiumTheme.drawRect(x, 40, x + 2, 300, 0x48654862);
        for (int y = 45; y < 310; y += 32) SodiumTheme.drawRect(0, y, 165, y + 1, 0x30FFFFFF);
        SodiumTheme.drawGradientRect(0, 0, 640, 360, SodiumTheme.GLASS_BG_SCREEN, 0x10000000);
        LiquidGlassRenderer.captureBackdrop(640, 360);
        SodiumGuiLayout g = new SodiumGuiLayout(640, 360);
        SodiumTheme.drawLiquidGlassPanel(g.left, g.panelTop, g.sidebarWidth, g.panelBottom - g.panelTop, SodiumTheme.GLASS_SIDEBAR_TOP, SodiumTheme.GLASS_SIDEBAR_BOTTOM);
        SodiumTheme.drawContentSurface(g.contentX, g.panelTop, g.contentWidth, g.panelBottom - g.panelTop);
        LiquidGlassRenderer.captureLayers();
        SodiumTheme.drawLiquidGlassPanel(g.left, 12, g.searchWidth, 22, 0x90FFFFFF, 0x90FFFFFF);
        SodiumTheme.drawLiquidGlassPanel(g.vanillaX, 12, g.vanillaWidth, 22, 0x90FFFFFF, 0x90FFFFFF);
        SodiumTheme.drawLiquidCloseButton(null, g.closeX, 12, 22, 22, false);
        SodiumTheme.drawLiquidGlassPanel(g.left + 6, 138, g.sidebarWidth - 12, 22, 0x96FFFFFF, 0x96FFFFFF);
        for (int i = 0; i < 6; i++) {
            int y = g.optionsTop + i * g.rowStride;
            SodiumTheme.drawLiquidGlassCard(g.rowX, y, g.rowWidth, g.rowHeight, i == 0 ? 0.8f : 0);
            if (i == 1 || i == 3) {
                SodiumTheme.drawLiquidSlider(g.rowX + g.rowWidth - 175, y, 75, g.rowHeight, i == 1 ? 0.55f : 0.35f, i == 1, i == 1);
            } else SodiumTheme.drawLiquidToggle(g.rowX + g.rowWidth - 34, y + 4, 1, i == 0 ? 0.8f : 0);
        }
        SodiumTheme.drawRect(g.contentX + 18, g.tooltipTop, g.contentX + g.contentWidth - 18, g.tooltipTop + 0.5, SodiumTheme.BORDER_SUBTLE);
        SodiumTheme.drawLiquidGlassPanel(g.applyX, g.actionTop, 60, 24, 0x90FFFFFF, 0x90FFFFFF);
        SodiumTheme.drawLiquidGlassPanel(g.doneX, g.actionTop, 60, 24, 0xDE007AFF, 0xDE007AFF);
    }

    private static BufferedImage capture() {
        ByteBuffer pixels = BufferUtils.createByteBuffer(1280 * 720 * 4);
        GL11.glReadPixels(0, 0, 1280, 720, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
        BufferedImage image = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 720; y++) for (int x = 0; x < 1280; x++) {
            int i = ((719 - y) * 1280 + x) * 4;
            image.setRGB(x, y, (pixels.get(i) & 255) << 16 | (pixels.get(i + 1) & 255) << 8 | pixels.get(i + 2) & 255);
        }
        return image;
    }

    private static void labelPreview(BufferedImage image) {
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.scale(2, 2);
            graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            graphics.setFont(new Font("Segoe UI", Font.PLAIN, 9));
            graphics.setColor(new Color(0x48494F));
            SodiumGuiLayout g = new SodiumGuiLayout(640, 360);
            graphics.drawString("Search settings...", g.left + 12, 26);
            graphics.drawString("OptiFine Settings", g.vanillaX + 30, 26);
            graphics.setFont(new Font("Segoe UI", Font.BOLD, 12));
            graphics.setColor(new Color(0x202126));
            graphics.drawString("Sodium", g.left + 12, 64);
            graphics.drawString("Performance", g.contentX + 12, 64);
            graphics.setFont(new Font("Segoe UI", Font.PLAIN, 9));
            graphics.setColor(new Color(0x64656B));
            graphics.drawString("v1.0.11", g.left + 12, 77);
            graphics.drawString("13 settings", g.contentX + 12, 77);
            String[] tabs = {"General", "Quality", "Performance", "Advanced"};
            for (int i = 0; i < tabs.length; i++) graphics.drawString(tabs[i], g.left + 19, 100 + i * 26);
            graphics.setColor(new Color(0x202126));
            String[] names = {"Entity Culling", "Entity Render Distance", "Tile Entity Culling", "Tile Entity Distance", "Smooth FPS (Frame Pacing)", "Particle Culling"};
            for (int i = 0; i < names.length; i++) graphics.drawString(names[i], g.rowX + 10, 103 + i * 26);
            graphics.drawString("64 Blocks", g.rowX + g.rowWidth - 65, 129);
            graphics.drawString("48 Blocks", g.rowX + g.rowWidth - 65, 181);
            graphics.drawString("Entity Culling", g.contentX + 18, g.tooltipTop + 17);
            graphics.setColor(new Color(0x48494F));
            graphics.drawString("Skip entities outside the camera view.", g.contentX + 18, g.tooltipTop + 31);
            graphics.drawString("Keeps crowded areas smoother.", g.contentX + 18, g.tooltipTop + 42);
            graphics.drawString("Apply", g.applyX + 18, g.actionTop + 16);
            graphics.setColor(Color.WHITE);
            graphics.drawString("Done", g.doneX + 19, g.actionTop + 16);
            graphics.setColor(new Color(0x64656B));
            graphics.drawString("Minecraft 1.8.9", g.left + 12, g.panelBottom - 22);
            graphics.drawString("Material preview / desktop font", g.contentX + 12, g.panelBottom - 1);
        } finally {
            graphics.dispose();
        }
    }

    private static void check(boolean condition, String message) {
        assertions++;
        if (!condition) throw new AssertionError(message);
    }
}
