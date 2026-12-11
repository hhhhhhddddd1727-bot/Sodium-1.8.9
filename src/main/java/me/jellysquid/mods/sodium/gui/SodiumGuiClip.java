package me.jellysquid.mods.sodium.gui;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.nio.IntBuffer;

/** Restores an existing scissor box when the option viewport finishes drawing. */
public final class SodiumGuiClip {
    // LWJGL 2 requires capacity 16 even for the four-component scissor query.
    private final IntBuffer previousBox = BufferUtils.createIntBuffer(16);
    private boolean wasEnabled;

    public void begin(int scale, int framebufferHeight, int x, int y, int width, int height) {
        previousBox.clear();
        GL11.glGetInteger(GL11.GL_SCISSOR_BOX, previousBox);
        wasEnabled = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        int left = x * scale;
        int bottom = framebufferHeight - (y + height) * scale;
        int right = left + width * scale;
        int top = bottom + height * scale;
        if (wasEnabled) {
            left = Math.max(left, previousBox.get(0));
            bottom = Math.max(bottom, previousBox.get(1));
            right = Math.min(right, previousBox.get(0) + previousBox.get(2));
            top = Math.min(top, previousBox.get(1) + previousBox.get(3));
        }
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(left, bottom, Math.max(0, right - left), Math.max(0, top - bottom));
    }

    public void end() {
        GL11.glScissor(previousBox.get(0), previousBox.get(1), previousBox.get(2), previousBox.get(3));
        if (!wasEnabled) GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }
}
