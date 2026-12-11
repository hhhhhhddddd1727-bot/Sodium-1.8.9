package me.jellysquid.mods.sodium.client;

import me.jellysquid.mods.sodium.SodiumMod;
import me.jellysquid.mods.sodium.config.SodiumConfig;
import me.jellysquid.mods.sodium.culling.EntityCullingManager;
import me.jellysquid.mods.sodium.culling.ParticleCullingManager;
import me.jellysquid.mods.sodium.culling.SodiumFrustum;
import me.jellysquid.mods.sodium.culling.TileEntityCullingManager;
import me.jellysquid.mods.sodium.gui.SodiumVideoSettingsScreen;
import me.jellysquid.mods.sodium.hud.SodiumPerformanceHud;
import me.jellysquid.mods.sodium.limiter.WindowFocusManager;
import me.jellysquid.mods.sodium.render.MemoryOptimizer;
import me.jellysquid.mods.sodium.render.SmoothFpsManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiVideoSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Client tick, render, and GUI hooks registered on both Forge event buses. */
public final class SodiumClientEvents {
    private final KeyBinding keyBindSodiumGui;

    public SodiumClientEvents(KeyBinding keyBindSodiumGui) {
        this.keyBindSodiumGui = keyBindSodiumGui;
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        if (event.gui instanceof GuiVideoSettings && SodiumConfig.replaceVanillaSettings) {
            if (SodiumVideoSettingsScreen.bypassSodiumRedirect) {
                SodiumVideoSettingsScreen.bypassSodiumRedirect = false;
            } else {
                event.gui = new SodiumVideoSettingsScreen(Minecraft.getMinecraft().currentScreen);
            }
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            SmoothFpsManager.onFrameStart();
            WindowFocusManager.onRenderTick();
            SodiumPerformanceHud.recordFrame();
            EntityCullingManager.onFrameStart();
            TileEntityCullingManager.onFrameStart();
            SodiumFrustum.onFrameStart();

            Minecraft mc = Minecraft.getMinecraft();
            if (mc.theWorld != null && mc.getRenderViewEntity() != null) {
                Entity view = mc.getRenderViewEntity();
                float pt = event.renderTickTime;
                double camX = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
                double camY = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt;
                double camZ = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;
                SodiumFrustum.update(camX, camY, camZ);
            }
        } else if (event.phase == TickEvent.Phase.END) {
            SmoothFpsManager.onFrameEnd();
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            Minecraft mc = Minecraft.getMinecraft();
            if (SodiumMod.openGuiNextTick) {
                SodiumMod.openGuiNextTick = false;
                mc.displayGuiScreen(new SodiumVideoSettingsScreen(mc.currentScreen));
            } else if (keyBindSodiumGui != null && keyBindSodiumGui.isPressed()) {
                mc.displayGuiScreen(new SodiumVideoSettingsScreen(mc.currentScreen));
            }

            ParticleCullingManager.onClientTick();
            MemoryOptimizer.onClientTick();
            TileEntityCullingManager.install();
        }
    }

    @SubscribeEvent
    public void onRenderLiving(RenderLivingEvent.Pre event) {
        if (EntityCullingManager.shouldCullEntity(event.entity, event.x, event.y, event.z)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onRenderNametag(RenderLivingEvent.Specials.Pre event) {
        if (EntityCullingManager.shouldCullNametag(event.entity)) {
            event.setCanceled(true);
        }
    }
}
