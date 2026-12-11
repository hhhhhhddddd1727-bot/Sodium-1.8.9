package me.jellysquid.mods.sodium.gui.shader;

import me.jellysquid.mods.sodium.SodiumMod;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLContext;

import java.io.InputStream;
import java.nio.IntBuffer;
import java.util.Scanner;

/** Local optical surfaces. Never replaces the world's post-processing shader. */
public final class LiquidGlassRenderer {
    private static int program, backdrop, layers;
    private static int blurProgram, blurTextureA, blurTextureB, blurFramebufferA, blurFramebufferB;
    private static int blurWidth, blurHeight;
    private static int pixelWidth, pixelHeight, viewportX, viewportY;
    private static float guiWidth, guiHeight;
    private static boolean ready, failed, useLayers;
    private static final IntBuffer VIEWPORT = BufferUtils.createIntBuffer(16);
    private static int boundsUniform, screenUniform, radiusUniform, tintUniform, pointerUniform, hoverUniform, blurUniform;

    private LiquidGlassRenderer() { }

    public static boolean captureBackdrop(int width, int height) {
        ready = false;
        useLayers = false;
        if (width <= 0 || height <= 0 || failed || !GLContext.getCapabilities().OpenGL20) return false;
        int active = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        int binding = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        try {
            if (program == 0) createProgram();
            VIEWPORT.clear();
            GL11.glGetInteger(GL11.GL_VIEWPORT, VIEWPORT);
            viewportX = VIEWPORT.get(0);
            viewportY = VIEWPORT.get(1);
            int nextWidth = VIEWPORT.get(2), nextHeight = VIEWPORT.get(3);
            if (nextWidth <= 0 || nextHeight <= 0) return false;
            if (backdrop == 0 || pixelWidth != nextWidth || pixelHeight != nextHeight) {
                deleteTextures();
                pixelWidth = nextWidth;
                pixelHeight = nextHeight;
                backdrop = texture();
                layers = texture();
                if (OpenGlHelper.framebufferSupported) createBlurTargets();
            }
            guiWidth = width;
            guiHeight = height;
            copy(backdrop);
            if (blurFramebufferA != 0) blurBackdrop();
            ready = true;
            return true;
        } catch (Exception error) {
            failed = true;
            release();
            SodiumMod.LOGGER.warn("Liquid Glass unavailable; using readable flat surfaces", error);
            return false;
        } finally {
            GlStateManager.bindTexture(binding);
            GlStateManager.setActiveTexture(active);
        }
    }

    /** Capture the panel surfaces before drawing text, for inset controls. */
    public static void captureLayers() {
        if (!ready) return;
        int active = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        int binding = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        copy(layers);
        GlStateManager.bindTexture(binding);
        GlStateManager.setActiveTexture(active);
        useLayers = true;
    }

    private static int texture() {
        int id = GL11.glGenTextures();
        GlStateManager.bindTexture(id);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        allocateTexture(pixelWidth, pixelHeight);
        return id;
    }

    private static void allocateTexture(int width, int height) {
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, width, height,
                0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (java.nio.ByteBuffer) null);
    }

    private static void createBlurTargets() throws Exception {
        if (blurProgram == 0) blurProgram = link("frost");
        blurWidth = Math.max(1, pixelWidth / 4);
        blurHeight = Math.max(1, pixelHeight / 4);
        int oldFramebuffer = GL11.glGetInteger(0x8CA6); // GL_FRAMEBUFFER_BINDING, including EXT drivers
        try {
            blurTextureA = texture(); allocateTexture(blurWidth, blurHeight);
            blurTextureB = texture(); allocateTexture(blurWidth, blurHeight);
            blurFramebufferA = framebuffer(blurTextureA);
            blurFramebufferB = framebuffer(blurTextureB);
        } finally {
            OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, oldFramebuffer);
        }
    }

    private static int framebuffer(int texture) {
        int id = OpenGlHelper.glGenFramebuffers();
        OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, id);
        OpenGlHelper.glFramebufferTexture2D(OpenGlHelper.GL_FRAMEBUFFER, OpenGlHelper.GL_COLOR_ATTACHMENT0,
                GL11.GL_TEXTURE_2D, texture, 0);
        if (OpenGlHelper.glCheckFramebufferStatus(OpenGlHelper.GL_FRAMEBUFFER) != OpenGlHelper.GL_FRAMEBUFFER_COMPLETE) {
            OpenGlHelper.glDeleteFramebuffers(id);
            throw new IllegalStateException("Incomplete Liquid Glass blur framebuffer");
        }
        return id;
    }

    private static void blurBackdrop() {
        int oldFramebuffer = GL11.glGetInteger(0x8CA6);
        int oldProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_VIEWPORT_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        try {
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glColorMask(true, true, true, true);
            GL11.glViewport(0, 0, blurWidth, blurHeight);
            GL20.glUseProgram(blurProgram);
            GL20.glUniform1i(GL20.glGetUniformLocation(blurProgram, "Backdrop"), 0);
            blurPass(blurFramebufferA, backdrop, 2.0f / blurWidth, 0);
            blurPass(blurFramebufferB, blurTextureA, 0, 2.0f / blurHeight);
        } finally {
            GL20.glUseProgram(oldProgram);
            OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, oldFramebuffer);
            GL11.glPopAttrib();
        }
    }

    private static void blurPass(int target, int source, float dx, float dy) {
        OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, target);
        GlStateManager.bindTexture(source);
        GL20.glUniform2f(GL20.glGetUniformLocation(blurProgram, "Direction"), dx, dy);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0, 0); GL11.glVertex2f(-1, -1);
        GL11.glTexCoord2f(1, 0); GL11.glVertex2f(1, -1);
        GL11.glTexCoord2f(1, 1); GL11.glVertex2f(1, 1);
        GL11.glTexCoord2f(0, 1); GL11.glVertex2f(-1, 1);
        GL11.glEnd();
    }

    private static void copy(int id) {
        GlStateManager.bindTexture(id);
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, viewportX, viewportY, pixelWidth, pixelHeight);
    }

    /** Knobs refract their own colored track, without copying nearby labels. */
    public static void captureControl(double x, double y, double width, double height) {
        if (!ready || !useLayers) return;
        int left = Math.max(0, (int)Math.floor((x - 5) * pixelWidth / guiWidth));
        int right = Math.min(pixelWidth, (int)Math.ceil((x + width + 5) * pixelWidth / guiWidth));
        int bottom = Math.max(0, (int)Math.floor((guiHeight - y - height - 5) * pixelHeight / guiHeight));
        int top = Math.min(pixelHeight, (int)Math.ceil((guiHeight - y + 5) * pixelHeight / guiHeight));
        if (right <= left || top <= bottom) return;
        int active = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        int binding = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GlStateManager.bindTexture(layers);
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, left, bottom,
                viewportX + left, viewportY + bottom, right - left, top - bottom);
        GlStateManager.bindTexture(binding);
        GlStateManager.setActiveTexture(active);
    }

    public static boolean draw(double x, double y, double width, double height, double radius,
                               int tint, float hover, float mouseX, float mouseY, float blur) {
        if (!ready) return false;
        int oldProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int active = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        int binding = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        int frostBinding = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GlStateManager.bindTexture(blurTextureB != 0 ? blurTextureB : backdrop);
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        // Raw GL state is restored before returning; Minecraft's state cache stays in sync.
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        try {
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GlStateManager.bindTexture(useLayers ? layers : backdrop);
            GL20.glUseProgram(program);
            GL20.glUniform4f(boundsUniform, (float)x, (float)y, (float)width, (float)height);
            GL20.glUniform4f(screenUniform, guiWidth, guiHeight, pixelWidth, pixelHeight);
            GL20.glUniform2f(GL20.glGetUniformLocation(program, "ViewportOrigin"), viewportX, viewportY);
            GL20.glUniform1f(radiusUniform, (float)Math.min(radius, Math.min(width, height) * 0.5));
            GL20.glUniform4f(tintUniform, (tint >> 16 & 255) / 255f, (tint >> 8 & 255) / 255f,
                    (tint & 255) / 255f, (tint >>> 24) / 255f);
            GL20.glUniform2f(pointerUniform, mouseX, mouseY);
            GL20.glUniform1f(hoverUniform, hover);
            GL20.glUniform1f(blurUniform, blurTextureB == 0 ? Math.min(1, blur) : blur);
            GL11.glBegin(GL11.GL_QUADS);
            GL11.glVertex2d(x - 1, y - 1);
            GL11.glVertex2d(x + width + 1, y - 1);
            GL11.glVertex2d(x + width + 1, y + height + 1);
            GL11.glVertex2d(x - 1, y + height + 1);
            GL11.glEnd();
        } finally {
            GL20.glUseProgram(oldProgram);
            GlStateManager.bindTexture(binding);
            GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
            GlStateManager.bindTexture(frostBinding);
            GL11.glPopAttrib();
            GlStateManager.setActiveTexture(active);
        }
        return true;
    }

    private static void createProgram() throws Exception {
        program = link("liquid_glass");
        boundsUniform = uniform("Bounds"); screenUniform = uniform("Screen");
        radiusUniform = uniform("Radius"); tintUniform = uniform("Tint");
        pointerUniform = uniform("Pointer"); hoverUniform = uniform("Hover"); blurUniform = uniform("Blur");
        int previous = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        GL20.glUseProgram(program);
        GL20.glUniform1i(uniform("Backdrop"), 0);
        GL20.glUniform1i(uniform("Frosted"), 1);
        GL20.glUseProgram(previous);
    }

    private static int link(String name) throws Exception {
        int vertex = 0, fragment = 0, candidate = 0;
        try {
            vertex = compile(GL20.GL_VERTEX_SHADER, name, "vsh");
            fragment = compile(GL20.GL_FRAGMENT_SHADER, name, "fsh");
            candidate = GL20.glCreateProgram();
            GL20.glAttachShader(candidate, vertex);
            GL20.glAttachShader(candidate, fragment);
            GL20.glLinkProgram(candidate);
            if (GL20.glGetProgrami(candidate, GL20.GL_LINK_STATUS) == 0)
                throw new IllegalStateException(GL20.glGetProgramInfoLog(candidate, 4096));
            return candidate;
        } catch (Exception error) {
            if (candidate != 0) GL20.glDeleteProgram(candidate);
            throw error;
        } finally {
            if (vertex != 0) GL20.glDeleteShader(vertex);
            if (fragment != 0) GL20.glDeleteShader(fragment);
        }
    }

    private static int uniform(String name) {
        int location = GL20.glGetUniformLocation(program, name);
        if (location < 0) throw new IllegalStateException("Missing Liquid Glass uniform " + name);
        return location;
    }

    private static int compile(int type, String name, String extension) throws Exception {
        String path = "/assets/sodium/shaders/material/" + name + "." + extension;
        String source;
        try (InputStream stream = LiquidGlassRenderer.class.getResourceAsStream(path)) {
            if (stream == null) throw new IllegalStateException("Missing " + path);
            source = new Scanner(stream, "UTF-8").useDelimiter("\\A").next();
        }
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == 0) {
            String log = GL20.glGetShaderInfoLog(shader, 4096);
            GL20.glDeleteShader(shader);
            throw new IllegalStateException(log);
        }
        return shader;
    }

    private static void deleteTextures() {
        if (backdrop != 0) GlStateManager.deleteTexture(backdrop);
        if (layers != 0) GlStateManager.deleteTexture(layers);
        backdrop = layers = 0;
        if (blurTextureA != 0) GlStateManager.deleteTexture(blurTextureA);
        if (blurTextureB != 0) GlStateManager.deleteTexture(blurTextureB);
        if (blurFramebufferA != 0) OpenGlHelper.glDeleteFramebuffers(blurFramebufferA);
        if (blurFramebufferB != 0) OpenGlHelper.glDeleteFramebuffers(blurFramebufferB);
        blurTextureA = blurTextureB = blurFramebufferA = blurFramebufferB = 0;
    }

    public static void release() {
        ready = false;
        useLayers = false;
        deleteTextures();
        if (program != 0) GL20.glDeleteProgram(program);
        program = 0;
        if (blurProgram != 0) GL20.glDeleteProgram(blurProgram);
        blurProgram = 0;
    }
}
