package net.mysterria.lobby.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.configuration.ConfigurationSection;

import java.util.List;

public final class Text {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private Text() {}

    public static Component of(String miniMessage) {
        return MINI_MESSAGE.deserialize(miniMessage).decoration(TextDecoration.ITALIC, false);
    }

    public static Component of(ConfigurationSection config, String path) {
        return of(config.getString(path, ""));
    }

    public static List<Component> list(ConfigurationSection config, String path) {
        return config.getStringList(path).stream().map(Text::of).toList();
    }
}
