package net.mysterria.lobby.commands;

import dev.rollczi.litecommands.annotations.argument.Arg;
import dev.rollczi.litecommands.annotations.command.Command;
import dev.rollczi.litecommands.annotations.context.Context;
import dev.rollczi.litecommands.annotations.description.Description;
import dev.rollczi.litecommands.annotations.execute.Execute;
import dev.rollczi.litecommands.annotations.permission.Permission;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.mysterria.lobby.MysterriaLobby;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

@Command(name = "lobby")
public class LobbyCommands {
    
    private final MysterriaLobby plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    
    public LobbyCommands(MysterriaLobby plugin) {
        this.plugin = plugin;
    }
    
    @Execute(name = "reload")
    @Permission("mysterria.lobby.reload")
    @Description("Reload all lobby configurations")
    public void reload(@Context CommandSender sender) {
        long startTime = System.currentTimeMillis();
        
        try {
            plugin.reload();
            long duration = System.currentTimeMillis() - startTime;
            
            sender.sendMessage(miniMessage.deserialize(
                "<gradient:#4CAF50:#45a049>✅ MysterriaLobby configuration reloaded successfully! " +
                "<gray>(" + duration + "ms)</gray></gradient>"
            ));
        } catch (Exception e) {
            sender.sendMessage(miniMessage.deserialize(
                "<red>❌ Failed to reload configuration: " + e.getMessage() + "</red>"
            ));
            plugin.getLogger().severe("Failed to reload configuration: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    @Execute(name = "visibility")
    @Description("Toggle player visibility")
    public void toggleVisibility(@Context Player player) {
        plugin.getPlayerVisibilityManager().togglePlayerVisibility(player);
    }
    
    @Execute(name = "spawn")
    @Permission("mysterria.lobby.spawn")
    @Description("Set the spawn location for the lobby")
    public void setSpawn(@Context Player player) {
        plugin.getSpawnManager().setSpawnLocation(player.getLocation());
        player.sendMessage(miniMessage.deserialize(
            "<gradient:#4CAF50:#45a049>✅ Spawn location set at your current position!</gradient>"
        ));
    }
    
    @Execute(name = "pathway")
    @Permission("mysterria.lobby.screens")
    @Description("Open a pathway's screen for a player (Citizens NPC clicks)")
    public void pathway(@Context CommandSender sender, @Arg Player target, @Arg String pathway) {
        if (!plugin.getPathwayService().openPathway(target, pathway)) {
            sender.sendMessage(miniMessage.deserialize("<red>Unknown pathway: " + pathway + "</red>"));
        }
    }

    @Execute(name = "guide")
    @Permission("mysterria.lobby.screens")
    @Description("Open the guide's screen for a player (Citizens NPC clicks)")
    public void guide(@Context CommandSender sender, @Arg Player target) {
        plugin.getPathwayService().openGuide(target);
    }

    @Execute(name = "huntkit")
    @Permission("mysterria.lobby.huntkit")
    @Description("Get the 22 Characteristic heads to hide with AdvancedHunt")
    public void huntKit(@Context Player player) {
        plugin.getPathwayService().giveHuntKit(player);
    }

    @Execute(name = "info")
    @Description("Display lobby information")
    public void info(@Context CommandSender sender) {
        sender.sendMessage(miniMessage.deserialize(
            "<gradient:#667eea:#764ba2><bold>🔮 MysterriaLobby v" + plugin.getDescription().getVersion() + "</bold></gradient>"
        ));
        sender.sendMessage(miniMessage.deserialize(
            "<gray>→ Teleport Zones: <yellow>" + plugin.getTeleportManager().getZones().size() + "</yellow></gray>"
        ));
        sender.sendMessage(miniMessage.deserialize(
            "<gray>→ Author: <yellow>Mysterria</yellow></gray>"
        ));
    }
}