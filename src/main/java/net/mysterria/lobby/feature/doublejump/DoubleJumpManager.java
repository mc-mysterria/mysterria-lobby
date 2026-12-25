package net.mysterria.lobby.feature.doublejump;

import net.mysterria.lobby.MysterriaLobby;
import net.mysterria.lobby.util.ChatKind;
import net.mysterria.lobby.util.Text;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class DoubleJumpManager {

    private static final Particle.DustOptions AMETHYST_DUST = new Particle.DustOptions(Color.fromRGB(0x8B52B8), 1.2f);
    private static final long HINT_DELAY_TICKS = 100L;

    private final MysterriaLobby plugin;
    private final Map<UUID, Long> rechargedAt = new ConcurrentHashMap<>();
    private BukkitTask rechargeTask;

    public DoubleJumpManager(MysterriaLobby plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        stop();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (isEnabled()) enableFlight(player);
            else disableFlight(player);
        }
        if (isEnabled()) rechargeTask = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tickRecharge, 2L, 2L);
    }

    public void stop() {
        if (rechargeTask != null) rechargeTask.cancel();
        rechargeTask = null;
    }

    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("double_jump.enabled", false);
    }

    public void onPlayerJoin(Player player) {
        if (!isEnabled() || isBypassed(player)) return;
        enableFlight(player);
        player.setLevel(0);
        player.setExp(1f);
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) ChatKind.INFO.send(player, ChatKind.LOBBY, Text.of(plugin.getConfig(), "double_jump.hint"));
        }, HINT_DELAY_TICKS);
    }

    public void onPlayerQuit(Player player) {
        rechargedAt.remove(player.getUniqueId());
    }

    public void enableFlight(Player player) {
        if (isBypassed(player)) return;
        player.setAllowFlight(true);
    }

    private void disableFlight(Player player) {
        if (isBypassed(player)) return;
        player.setAllowFlight(false);
        player.setFlying(false);
    }

    public boolean isOnCooldown(Player player) {
        return rechargedAt.containsKey(player.getUniqueId());
    }

    public void performDoubleJump(Player player) {
        rechargedAt.put(player.getUniqueId(), System.currentTimeMillis() + cooldownMillis());
        player.setFlying(false);
        player.setAllowFlight(false);
        player.setExp(0f);

        Vector launch = player.getLocation().getDirection().setY(0);
        if (launch.lengthSquared() > 1.0E-4) launch.normalize().multiply(plugin.getConfig().getDouble("double_jump.forward", 1.2));
        player.setVelocity(launch.setY(plugin.getConfig().getDouble("double_jump.vertical", 0.8)));

        Location feet = player.getLocation();
        player.getWorld().spawnParticle(Particle.CLOUD, feet, 14, 0.35, 0.05, 0.35, 0.03);
        player.getWorld().spawnParticle(Particle.DUST, feet.clone().add(0, 0.3, 0), 18, 0.4, 0.2, 0.4, 0, AMETHYST_DUST);
        player.getWorld().playSound(feet, plugin.getConfig().getString("double_jump.launch_sound", "minecraft:entity.breeze.wind_burst"), 0.8f, 1.2f);
    }

    private void tickRecharge() {
        long now = System.currentTimeMillis();
        long cooldown = cooldownMillis();
        rechargedAt.forEach((uuid, readyAt) -> {
            Player player = plugin.getServer().getPlayer(uuid);
            if (player == null) {
                rechargedAt.remove(uuid);
                return;
            }
            long left = readyAt - now;
            if (left > 0) {
                player.setExp(Math.clamp(1f - (float) left / cooldown, 0f, 0.99f));
                return;
            }
            if (!player.isOnGround()) return;
            rechargedAt.remove(uuid);
            enableFlight(player);
            player.setExp(1f);
            player.playSound(player.getLocation(), plugin.getConfig().getString("double_jump.ready_sound", "minecraft:block.amethyst_block.chime"), 0.7f, 1.6f);
            player.spawnParticle(Particle.WITCH, player.getLocation().add(0, 1, 0), 8, 0.3, 0.4, 0.3, 0);
        });
    }

    private long cooldownMillis() {
        return Math.max(1L, (long) (plugin.getConfig().getDouble("double_jump.cooldown", 2.5) * 1000));
    }

    private boolean isBypassed(Player player) {
        GameMode gm = player.getGameMode();
        return gm == GameMode.CREATIVE || gm == GameMode.SPECTATOR || isFloodgatePlayer(player);
    }

    private boolean isFloodgatePlayer(Player player) {
        return player.getUniqueId().getMostSignificantBits() == 0L;
    }
}
