package net.mysterria.lobby.listeners;

import io.papermc.paper.event.player.AsyncPlayerSpawnLocationEvent;
import net.kyori.adventure.title.Title;
import net.mysterria.lobby.MysterriaLobby;
import net.mysterria.lobby.util.ChatKind;
import net.mysterria.lobby.util.Text;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.meta.FireworkMeta;

import java.time.Duration;

public class JoinListener implements Listener {

    private final MysterriaLobby plugin;

    public JoinListener(MysterriaLobby plugin) {
        this.plugin = plugin;
    }

    // loads the spawn's chunks before the join, so the teleport in it never waits for the disk
    @EventHandler
    public void onSpawnLocation(AsyncPlayerSpawnLocationEvent event) {
        Location spawn = plugin.getSpawnManager().getSpawnLocation();
        if (spawn != null && spawn.isWorldLoaded() && plugin.getConfigManager().isTeleportToSpawn()) {
            event.setSpawnLocation(spawn);
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        event.joinMessage(null);
        broadcast("join.broadcast", player);
        resetMovement(player);

        if (plugin.getConfigManager().isHealOnJoin()) {
            player.setHealth(20.0);
            player.setFoodLevel(20);
            player.setSaturation(20.0f);
        }

        if (plugin.getConfigManager().isTeleportToSpawn()) {
            plugin.getSpawnManager().teleportToSpawn(player);
        }

        player.getInventory().clear();
        plugin.getJoinItemManager().giveJoinItems(player);

        if (plugin.getConfigManager().isAllowFlight()) {
            player.setAllowFlight(true);
        }
        plugin.getPlayerVisibilityManager().onPlayerJoin(player);

        if (plugin.getConfigManager().isFireworkOnJoin()) {
            spawnFirework(player.getLocation());
        }

        // Welcome title
        if (plugin.getConfig().getBoolean("join.title.enabled", false)) {
            showWelcomeTitle(player);
        }

        // Welcome message
        if (plugin.getConfig().getBoolean("join.message.enabled", false)) {
            ChatKind.INFO.send(player, ChatKind.LOBBY, plugin.getConfig().getString("join.message.text", "").replace("{player}", player.getName()));
        }

        plugin.getBossBarManager().show(player);
        plugin.getDoubleJumpManager().onPlayerJoin(player);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        event.quitMessage(null);
        broadcast("quit.broadcast", player);
        if (plugin.getConfigManager().isAllowFlight()) {
            player.setAllowFlight(false);
            player.setFlying(false);
        }
        plugin.getPlayerVisibilityManager().onPlayerQuit(player);
        plugin.getTeleportManager().onPlayerQuit(player);
        plugin.getBossBarManager().hide(player);
        plugin.getDoubleJumpManager().onPlayerQuit(player);
        plugin.getGuiManager().clearHistory(player);
    }

    // an auth plugin's limbo can leave speeds at 0 if it is removed before restoring them
    private void resetMovement(Player player) {
        player.setWalkSpeed(0.2f);
        player.setFlySpeed(0.1f);
        // a player's base movement speed is 0.1; Attribute#getDefaultValue gives the generic 0.7
        AttributeInstance speed = player.getAttribute(Attribute.MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(0.1);
    }

    private void broadcast(String path, Player player) {
        String text = plugin.getConfig().getString(path, "");
        if (!text.isBlank()) ChatKind.INFO.broadcast(ChatKind.LOBBY, Text.of(text.replace("{player}", player.getName())));
    }

    private void showWelcomeTitle(Player player) {
        var title = Text.of(plugin.getConfig(), "join.title.title");
        var subtitle = Text.of(plugin.getConfig(), "join.title.subtitle");
        int fadeIn = plugin.getConfig().getInt("join.title.fade_in", 10);
        int stay = plugin.getConfig().getInt("join.title.stay", 70);
        int fadeOut = plugin.getConfig().getInt("join.title.fade_out", 20);

        player.showTitle(Title.title(title, subtitle, Title.Times.times(
                Duration.ofMillis(fadeIn * 50L),
                Duration.ofMillis(stay * 50L),
                Duration.ofMillis(fadeOut * 50L)
        )));
    }

    private void spawnFirework(Location location) {
        Firework firework = location.getWorld().spawn(location, Firework.class);
        FireworkMeta meta = firework.getFireworkMeta();
        meta.addEffect(FireworkEffect.builder()
                .with(FireworkEffect.Type.BALL)
                .withColor(Color.BLUE, Color.WHITE)
                .withFade(Color.GRAY)
                .trail(true)
                .build());
        meta.setPower(1);
        firework.setFireworkMeta(meta);
    }
}
