package me.jellysquid.mods.sodium.render;

import me.jellysquid.mods.sodium.config.SodiumConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.potion.Potion;
import net.minecraft.world.World;

public class FastLightmap {
    private static float lastGamma = -1.0f;
    private static int lastPotionEffects = -1;
    private static long lastWorldTime = -1;
    private static float lastTorchFlicker = -1.0f;
    private static boolean needsUpdate = true;

    public static boolean shouldUpdateLightmap(float partialTicks) {
        if (!SodiumConfig.lightmapCaching) {
            return true;
        }

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) {
            return true;
        }

        float gamma = mc.gameSettings.gammaSetting;
        boolean hasNightVision = mc.thePlayer.isPotionActive(Potion.nightVision);
        boolean hasBlindness = mc.thePlayer.isPotionActive(Potion.blindness);
        int potionMask = (hasNightVision ? 1 : 0) | (hasBlindness ? 2 : 0);
        long worldTime = mc.theWorld.getWorldTime() / 20L; // update every second of game time

        if (gamma != lastGamma || potionMask != lastPotionEffects || worldTime != lastWorldTime) {
            lastGamma = gamma;
            lastPotionEffects = potionMask;
            lastWorldTime = worldTime;
            needsUpdate = true;
        }

        return needsUpdate;
    }

    public static void markUpdated() {
        needsUpdate = false;
    }

    public static void invalidate() {
        needsUpdate = true;
    }
}
