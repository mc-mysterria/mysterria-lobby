package net.mysterria.lobby.commands;

import dev.rollczi.litecommands.annotations.command.Command;
import dev.rollczi.litecommands.annotations.context.Context;
import dev.rollczi.litecommands.annotations.description.Description;
import dev.rollczi.litecommands.annotations.execute.Execute;
import net.mysterria.lobby.MysterriaLobby;
import net.mysterria.lobby.util.ChatKind;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Command(name = "rules")
public class RulesCommand {
    
    private final MysterriaLobby plugin;
    private YamlConfiguration rulesConfig;
    
    public RulesCommand(MysterriaLobby plugin) {
        this.plugin = plugin;
        loadRulesConfig();
    }
    
    private void loadRulesConfig() {
        File rulesFile = new File(plugin.getDataFolder(), "rules.yml");
        if (!rulesFile.exists()) {
            plugin.saveResource("rules.yml", false);
        }
        rulesConfig = YamlConfiguration.loadConfiguration(rulesFile);
    }
    
    @Execute
    @Description("Display server rules")
    public void showRules(@Context Player player) {
        send(player, rulesConfig.getString("title", "Server Rules"));
        send(player, rulesConfig.getString("subtitle", ""));

        for (Map<?, ?> rule : rulesConfig.getMapList("rules")) {
            List<Object> parts = new ArrayList<>();
            if (rule.get("title") != null) parts.add(rule.get("title"));
            if (rule.get("description") instanceof List<?> description) parts.addAll(description);
            send(player, parts.stream().map(String::valueOf).collect(Collectors.joining(" ")));
        }

        rulesConfig.getStringList("footer").forEach(line -> send(player, line));
    }

    private void send(Player player, String line) {
        if (!line.isBlank()) ChatKind.INFO.send(player, ChatKind.RULES, line);
    }

    public void reload() {
        loadRulesConfig();
    }
}