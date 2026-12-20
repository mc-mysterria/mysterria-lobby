package net.mysterria.lobby.commands;

import dev.rollczi.litecommands.annotations.argument.Arg;
import dev.rollczi.litecommands.annotations.command.Command;
import dev.rollczi.litecommands.annotations.context.Context;
import dev.rollczi.litecommands.annotations.description.Description;
import dev.rollczi.litecommands.annotations.execute.Execute;
import dev.rollczi.litecommands.annotations.permission.Permission;
import lombok.RequiredArgsConstructor;
import net.mysterria.lobby.MysterriaLobby;
import net.mysterria.lobby.domain.pathway.model.Pathway;
import net.mysterria.lobby.util.Text;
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
        player.sendMessage(Text.of("<gray>Moved the " + target.getName() + " Uniqueness to " + format(target) + "."));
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
            sender.sendMessage(Text.of("<gray>" + pathway.getId() + " " + format(pathway)));
        }
    }

    private Pathway find(CommandSender sender, String id) {
        Pathway pathway = plugin.getPathwayService().getPathways().get(id);
        if (pathway == null) {
            sender.sendMessage(Text.of("<red>Unknown pathway " + id + ". Ids: " + String.join(", ", plugin.getPathwayService().getPathways().keySet())));
        }
        return pathway;
    }

    private static String format(Pathway pathway) {
        return pathway.getArtifact().getX() + " " + pathway.getArtifact().getY() + " " + pathway.getArtifact().getZ();
    }
}
