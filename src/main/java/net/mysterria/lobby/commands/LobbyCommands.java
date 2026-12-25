package net.mysterria.lobby.commands;

import dev.rollczi.litecommands.annotations.argument.Arg;
import dev.rollczi.litecommands.annotations.command.Command;
import dev.rollczi.litecommands.annotations.context.Context;
import dev.rollczi.litecommands.annotations.description.Description;
import dev.rollczi.litecommands.annotations.execute.Execute;
import dev.rollczi.litecommands.annotations.permission.Permission;
import net.kyori.adventure.text.Component;
import net.mysterria.lobby.MysterriaLobby;
import net.mysterria.lobby.util.ChatKind;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

@Command(name = "lobby")
public class LobbyCommands {
    
    private final MysterriaLobby plugin;
    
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
            
            ChatKind.INFO.send(sender, ChatKind.LOBBY, "<#80FF80>The lobby configuration is reloaded</#80FF80> in <#7EC8E3>" + duration + "</#7EC8E3> ms.");
        } catch (Exception e) {
            ChatKind.WARNING.send(sender, ChatKind.LOBBY, Component.text("The configuration did not reload: " + e.getMessage()));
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
        ChatKind.INFO.send(player, ChatKind.LOBBY, "<#80FF80>Players now arrive where you stand.</#80FF80>");
    }
    
    @Execute(name = "pathway")
    @Permission("mysterria.lobby.screens")
    @Description("Open a pathway's screen for a player (Citizens NPC clicks)")
    public void pathway(@Context CommandSender sender, @Arg Player target, @Arg String pathway) {
        if (!plugin.getPathwayService().openPathway(target, pathway)) {
            ChatKind.WARNING.send(sender, ChatKind.LOBBY, Component.text("There is no pathway " + pathway + "."));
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
        ChatKind.INFO.send(sender, ChatKind.LOBBY, "MysterriaLobby <#7EC8E3>" + plugin.getDescription().getVersion() + "</#7EC8E3> with <#7EC8E3>"
                + plugin.getTeleportManager().getZones().size() + "</#7EC8E3> portals.");
    }
}