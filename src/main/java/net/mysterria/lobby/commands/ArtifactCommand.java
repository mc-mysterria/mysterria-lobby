package net.mysterria.lobby.commands;

import dev.rollczi.litecommands.annotations.argument.Arg;
import dev.rollczi.litecommands.annotations.command.Command;
import dev.rollczi.litecommands.annotations.context.Context;
import dev.rollczi.litecommands.annotations.description.Description;
import dev.rollczi.litecommands.annotations.execute.Execute;
import dev.rollczi.litecommands.annotations.permission.Permission;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.mysterria.lobby.MysterriaLobby;
import net.mysterria.lobby.domain.pathway.model.Pathway;
import net.mysterria.lobby.util.ChatKind;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

@Command(name = "lobby artifact")
@Permission("mysterria.lobby.artifacts")
@RequiredArgsConstructor
public class ArtifactCommand {

    private final MysterriaLobby plugin;

    @Execute(name = "move")
    @Description("Move a pathway's floating Uniqueness to your eyes")
    public void move(@Context Player player, @Arg String pathway) {
        Pathway target = find(player, pathway);
        if (target == null) return;
        plugin.getArtifactService().move(target, player.getEyeLocation());
        ChatKind.INFO.send(player, ChatKind.LOBBY, "The <#7EC8E3>" + target.getName() + "</#7EC8E3> Uniqueness now floats at <#7EC8E3>" + format(target) + "</#7EC8E3>.");
    }

    @Execute(name = "tp")
    @Description("Teleport to a pathway's floating Uniqueness")
    public void teleport(@Context Player player, @Arg String pathway) {
        Pathway target = find(player, pathway);
        if (target == null) return;
        player.teleport(target.getArtifact().toLocation(player.getWorld()).subtract(0, 1.62, 0));
    }

    @Execute(name = "list")
    @Description("List where every floating Uniqueness is")
    public void list(@Context CommandSender sender) {
        for (Pathway pathway : plugin.getPathwayService().getPathways().values()) {
            ChatKind.INFO.send(sender, ChatKind.LOBBY, pathway.getId() + " <#7EC8E3>" + format(pathway) + "</#7EC8E3>");
        }
    }

    private Pathway find(CommandSender sender, String id) {
        Pathway pathway = plugin.getPathwayService().getPathways().get(id);
        if (pathway == null) {
            ChatKind.WARNING.send(sender, ChatKind.LOBBY, Component.text("There is no pathway " + id + ". Ids: " + String.join(", ", plugin.getPathwayService().getPathways().keySet())));
        }
        return pathway;
    }

    private static String format(Pathway pathway) {
        return pathway.getArtifact().getX() + " " + pathway.getArtifact().getY() + " " + pathway.getArtifact().getZ();
    }
}
