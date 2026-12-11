package me.jellysquid.mods.sodium;

import me.jellysquid.mods.sodium.client.SodiumClientEvents;
import me.jellysquid.mods.sodium.command.SodiumCommand;
import me.jellysquid.mods.sodium.compat.OptiFineCompat;
import me.jellysquid.mods.sodium.config.SodiumConfig;
import me.jellysquid.mods.sodium.culling.TileEntityCullingManager;
import me.jellysquid.mods.sodium.hud.SodiumPerformanceHud;
import me.jellysquid.mods.sodium.lithium.LithiumManager;
import me.jellysquid.mods.sodium.render.FastMath;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.input.Keyboard;

@Mod(
        modid = SodiumMod.MODID,
        name = SodiumMod.NAME,
        version = SodiumMod.VERSION,
        acceptedMinecraftVersions = "[1.8.9]",
        clientSideOnly = true,
        acceptableRemoteVersions = "*",
        guiFactory = "me.jellysquid.mods.sodium.gui.SodiumGuiFactory"
)
public class SodiumMod {
    public static final String MODID = "sodium";
    public static final String NAME = "Sodium";
    public static final String VERSION = "1.0.11";
    public static final Logger LOGGER = LogManager.getLogger("Sodium");

    public static boolean openGuiNextTick = false;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        LOGGER.info("[Sodium] Initializing Sodium 1.8.9 (with Lithium Engine)...");
        SodiumConfig.init(event.getSuggestedConfigurationFile());
        FastMath.install();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        KeyBinding keyBindSodiumGui = new KeyBinding("Open Sodium Settings", Keyboard.KEY_O, "Sodium");
        ClientRegistry.registerKeyBinding(keyBindSodiumGui);

        ClientCommandHandler.instance.registerCommand(new SodiumCommand());

        SodiumClientEvents clientEvents = new SodiumClientEvents(keyBindSodiumGui);
        MinecraftForge.EVENT_BUS.register(clientEvents);
        MinecraftForge.EVENT_BUS.register(new SodiumPerformanceHud());
        FMLCommonHandler.instance().bus().register(clientEvents);

        // Install Lithium game loop optimizations (mob AI, physics collisions, hopper caching)
        LithiumManager.install();

        LOGGER.info("[Sodium+Lithium] Registered commands, HUD, and Lithium optimizations.");
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        TileEntityCullingManager.install();
        LOGGER.info("[Sodium] Sodium 1.8.9 initialized successfully! OptiFine detected: {}", OptiFineCompat.isPresent());
    }
}
