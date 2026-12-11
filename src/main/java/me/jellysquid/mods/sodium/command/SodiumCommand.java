package me.jellysquid.mods.sodium.command;

import me.jellysquid.mods.sodium.SodiumMod;
import me.jellysquid.mods.sodium.config.SodiumConfig;
import me.jellysquid.mods.sodium.culling.EntityCullingManager;
import me.jellysquid.mods.sodium.culling.TileEntityCullingManager;
import me.jellysquid.mods.sodium.render.MemoryOptimizer;
import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentText;

import java.util.Arrays;
import java.util.List;

public class SodiumCommand extends CommandBase {

    @Override
    public String getCommandName() {
        return "sodium";
    }

    @Override
    public List<String> getCommandAliases() {
        return Arrays.asList("sodiummod", "sod");
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/sodium [gui|hud|stats|reload|reset]";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0 || "gui".equalsIgnoreCase(args[0])) {
            SodiumMod.openGuiNextTick = true;
            return;
        }

        String sub = args[0].toLowerCase();
        if ("hud".equals(sub)) {
            SodiumConfig.showPerformanceHud = !SodiumConfig.showPerformanceHud;
            SodiumConfig.save();
            sender.addChatMessage(new ChatComponentText("\u00A7a[Sodium]\u00A7r Performance HUD is now " + (SodiumConfig.showPerformanceHud ? "\u00A7aEnabled" : "\u00A7cDisabled")));
        } else if ("stats".equals(sub)) {
            int fps = Minecraft.getDebugFPS();
            int entTotal = EntityCullingManager.getLastTotalEntities();
            int entCulled = EntityCullingManager.getLastCulledEntities();
            int teTotal = TileEntityCullingManager.getLastTotalTileEntities();
            int teCulled = TileEntityCullingManager.getLastCulledTileEntities();
            long memUsed = MemoryOptimizer.getAllocatedMemoryMb();
            long memMax = MemoryOptimizer.getMaxMemoryMb();

            sender.addChatMessage(new ChatComponentText("\u00A7a======== [Sodium + Lithium Stats] ========"));
            sender.addChatMessage(new ChatComponentText("\u00A7fFPS: \u00A7a" + fps));
            sender.addChatMessage(new ChatComponentText("\u00A7fEntities Culled: \u00A7b" + entCulled + "\u00A77/\u00A7f" + entTotal));
            sender.addChatMessage(new ChatComponentText("\u00A7fTile Entities Culled: \u00A7b" + teCulled + "\u00A77/\u00A7f" + teTotal));
            sender.addChatMessage(new ChatComponentText("\u00A7fLithium AI Optimization: \u00A7a" + me.jellysquid.mods.sodium.lithium.LithiumAiOptimizer.getOptimizationRate() + "% throttled"));
            sender.addChatMessage(new ChatComponentText("\u00A7fLithium Collision Efficiency: \u00A7a" + me.jellysquid.mods.sodium.lithium.LithiumCollisionManager.getEfficiencyPercent() + "% early-outs"));
            sender.addChatMessage(new ChatComponentText("\u00A7fMemory: \u00A7e" + memUsed + "MB \u00A77/ \u00A7f" + memMax + "MB"));
            sender.addChatMessage(new ChatComponentText("\u00A7a====================================="));
        } else if ("reload".equals(sub)) {
            SodiumConfig.sync();
            sender.addChatMessage(new ChatComponentText("\u00A7a[Sodium]\u00A7r Configuration reloaded from disk."));
        } else if ("reset".equals(sub)) {
            SodiumConfig.resetDefaults();
            sender.addChatMessage(new ChatComponentText("\u00A7a[Sodium]\u00A7r Configuration reset to defaults."));
        } else {
            sender.addChatMessage(new ChatComponentText("\u00A7cUsage: " + getCommandUsage(sender)));
        }
    }
}
