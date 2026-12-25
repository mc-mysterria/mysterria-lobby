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
import net.mysterria.lobby.util.Text;
import net.mysterria.lobby.domain.zones.TeleportZone;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Command(name = "teleportzone", aliases = {"tpzone", "zone"})
@Permission("mysterria.lobby.teleport")
public class ZonesCommand {

    private final MysterriaLobby plugin;
    private final Map<UUID, Location> firstPositions = new HashMap<>();
    private final Set<UUID> debugPlayers = new HashSet<>();
    private final Map<UUID, BukkitRunnable> debugTasks = new HashMap<>();

    public ZonesCommand(MysterriaLobby plugin) {
        this.plugin = plugin;
    }

    @Execute(name = "pos1")
    @Description("Set the first position for a teleport zone")
    public void pos1(@Context Player player) {
        Location loc = player.getLocation();
        firstPositions.put(player.getUniqueId(), loc);

        ChatKind.INFO.send(player, ChatKind.PORTAL, "First position set: <#7EC8E3>" + String.format("%.1f, %.1f, %.1f", loc.getX(), loc.getY(), loc.getZ()) + "</#7EC8E3> in world <#7EC8E3>" + loc.getWorld().getName() + "</#7EC8E3>");
    }

    @Execute(name = "pos2")
    @Description("Set the second position for a teleport zone")
    public void pos2(@Context Player player) {
        Location loc = player.getLocation();
        Location pos1 = firstPositions.get(player.getUniqueId());

        if (pos1 == null) {
            ChatKind.WARNING.send(player, ChatKind.PORTAL, "Please set the first position with <#7EC8E3>/tpzone pos1</#7EC8E3> first.");
            return;
        }

        if (!pos1.getWorld().equals(loc.getWorld())) {
            ChatKind.WARNING.send(player, ChatKind.PORTAL, "Both positions must be in the same world.");
            return;
        }

        ChatKind.INFO.send(player, ChatKind.PORTAL, "Second position set: <#7EC8E3>" + String.format("%.1f, %.1f, %.1f", loc.getX(), loc.getY(), loc.getZ()) + "</#7EC8E3>");

        double volume = Math.abs((pos1.getX() - loc.getX()) * (pos1.getY() - loc.getY()) * (pos1.getZ() - loc.getZ()));
        ChatKind.INFO.send(player, ChatKind.PORTAL, "Zone volume: <#7EC8E3>" + String.format("%.1f", volume) + "</#7EC8E3> blocks³");
    }

    @Execute(name = "create")
    @Description("Create a new teleport zone")
    public void create(@Context Player player, @Arg String id, @Arg String serverName, @Arg(value = "delay") int delay, @Arg(value = "permission") String permission) {

        Location pos1 = firstPositions.get(player.getUniqueId());
        if (pos1 == null) {
            ChatKind.WARNING.send(player, ChatKind.PORTAL, "Please set both positions first using <#7EC8E3>/tpzone pos1</#7EC8E3> and <#7EC8E3>/tpzone pos2</#7EC8E3>.");
            return;
        }

        Location pos2 = player.getLocation();

        if (plugin.getTeleportManager().hasZone(id)) {
            ChatKind.WARNING.send(player, ChatKind.PORTAL, "A zone called <#7EC8E3>" + id + "</#7EC8E3> already exists.");
            return;
        }

        try {
            if (!plugin.getTeleportManager().tryCreateZone(id, serverName, pos1, pos2, delay, permission)) {
                ChatKind.WARNING.send(player, ChatKind.PORTAL, "Failed to save zone <#7EC8E3>" + id + "</#7EC8E3>.");
                return;
            }
            firstPositions.remove(player.getUniqueId());

            ChatKind.INFO.send(player, ChatKind.PORTAL, "<#7EC8E3>" + id + "</#7EC8E3> now leads to <#7EC8E3>" + serverName + "</#7EC8E3> after <#7EC8E3>" + delay + "</#7EC8E3> seconds"
                    + (permission.isEmpty() ? "." : ", only with <#7EC8E3>" + permission + "</#7EC8E3>."));
        } catch (Exception e) {
            ChatKind.WARNING.send(player, ChatKind.PORTAL, Component.text("The zone could not be made: " + e.getMessage()));
        }
    }

    @Execute(name = "delete")
    @Description("Delete a teleport zone")
    public void delete(@Context Player player, @Arg String id) {
        if (!plugin.getTeleportManager().hasZone(id)) {
            ChatKind.WARNING.send(player, ChatKind.PORTAL, "Zone <#7EC8E3>" + id + "</#7EC8E3> not found.");
            return;
        }

        if (plugin.getTeleportManager().deleteZone(id)) {
            ChatKind.INFO.send(player, ChatKind.PORTAL, "Zone <#7EC8E3>" + id + "</#7EC8E3> deleted.");
        } else {
            ChatKind.WARNING.send(player, ChatKind.PORTAL, "Failed to delete zone <#7EC8E3>" + id + "</#7EC8E3>.");
        }
    }

    @Execute(name = "list")
    @Description("List all teleport zones")
    public void list(@Context Player player) {
        var zones = plugin.getTeleportManager().getZones();

        if (zones.isEmpty()) {
            ChatKind.INFO.send(player, ChatKind.PORTAL, "No portals are set up.");
            return;
        }

        ChatKind.INFO.send(player, ChatKind.PORTAL, zones.size() + " zones:");

        for (TeleportZone zone : zones) {
            ChatKind.INFO.send(player, ChatKind.PORTAL, "<#7EC8E3>" + zone.getId() + "</#7EC8E3> leads to <#7EC8E3>" + zone.getServerName() + "</#7EC8E3> after <#7EC8E3>" + zone.getDelay() + "</#7EC8E3> seconds");
        }
    }

    @Execute(name = "info")
    @Description("Get information about a teleport zone")
    public void info(@Context Player player, @Arg String id) {
        TeleportZone zone = plugin.getTeleportManager().getZone(id);
        if (zone == null) {
            ChatKind.WARNING.send(player, ChatKind.PORTAL, "Zone <#7EC8E3>" + id + "</#7EC8E3> not found.");
            return;
        }

        ChatKind.INFO.send(player, ChatKind.PORTAL, "Zone <#7EC8E3>" + zone.getId() + "</#7EC8E3>");
        ChatKind.INFO.send(player, ChatKind.PORTAL, "Server: <#7EC8E3>" + zone.getServerName() + "</#7EC8E3>");
        ChatKind.INFO.send(player, ChatKind.PORTAL, "World: <#7EC8E3>" + zone.getWorld().getName() + "</#7EC8E3>");
        ChatKind.INFO.send(player, ChatKind.PORTAL, "Region: <#7EC8E3>" + String.format("%.1f,%.1f,%.1f", zone.getMinX(), zone.getMinY(), zone.getMinZ()) + "</#7EC8E3> to <#7EC8E3>" + String.format("%.1f,%.1f,%.1f", zone.getMaxX(), zone.getMaxY(), zone.getMaxZ()) + "</#7EC8E3>");
        ChatKind.INFO.send(player, ChatKind.PORTAL, "Delay: <#7EC8E3>" + zone.getDelay() + "</#7EC8E3> seconds");
        if (!zone.getPermission().isEmpty()) {
            ChatKind.INFO.send(player, ChatKind.PORTAL, "Permission: <#7EC8E3>" + zone.getPermission() + "</#7EC8E3>");
        }
    }

    @Execute(name = "teleport")
    @Description("Manually teleport a player to a server")
    public void teleport(@Context Player player, @Arg String serverName) {
        plugin.getTeleportManager().teleportToServer(player, serverName);
    }

    @Execute(name = "showbounds")
    @Description("Show boundaries of a teleport zone")
    public void showBounds(@Context Player player, @Arg String id) {
        TeleportZone zone = plugin.getTeleportManager().getZone(id);
        if (zone == null) {
            ChatKind.WARNING.send(player, ChatKind.PORTAL, "Zone <#7EC8E3>" + id + "</#7EC8E3> not found.");
            return;
        }

        if (!zone.getWorld().equals(player.getWorld())) {
            ChatKind.WARNING.send(player, ChatKind.PORTAL, "Zone is in world <#7EC8E3>" + zone.getWorld().getName() + "</#7EC8E3> but you are in <#7EC8E3>" + player.getWorld().getName() + "</#7EC8E3>.");
            return;
        }

        showZoneBoundaries(player, zone, 10);

        ChatKind.INFO.send(player, ChatKind.PORTAL, Text.of(plugin.getConfig(), "teleport.bounds_shown").replaceText(builder -> builder.match("%zone%").replacement(zone.getId())));
    }

    @Execute(name = "togglesea")
    @Description("Toggle permanent sea-like boundary display for a zone")
    public void toggleSea(@Context Player player, @Arg String id) {
        TeleportZone zone = plugin.getTeleportManager().getZone(id);
        if (zone == null) {
            ChatKind.WARNING.send(player, ChatKind.PORTAL, "Zone <#7EC8E3>" + id + "</#7EC8E3> not found.");
            return;
        }

        boolean isEnabled = plugin.getTeleportManager().toggleSeaEffect(zone.getId());

        if (isEnabled) {
            ChatKind.INFO.send(player, ChatKind.PORTAL, Text.of(plugin.getConfig(), "teleport.sea_enabled").replaceText(builder -> builder.match("%zone%").replacement(zone.getId())));
        } else {
            ChatKind.INFO.send(player, ChatKind.PORTAL, Text.of(plugin.getConfig(), "teleport.sea_disabled").replaceText(builder -> builder.match("%zone%").replacement(zone.getId())));
        }
    }

    @Execute(name = "debug")
    @Description("Toggle persistent per-player zone boundary visualization")
    public void debug(@Context Player player) {
        UUID uuid = player.getUniqueId();
        if (debugPlayers.contains(uuid)) {
            debugPlayers.remove(uuid);
            BukkitRunnable task = debugTasks.remove(uuid);
            if (task != null) task.cancel();
            ChatKind.INFO.send(player, ChatKind.PORTAL, "Zone debug visualization <#FF8080>disabled</#FF8080>.");
        } else {
            debugPlayers.add(uuid);
            BukkitRunnable task = new BukkitRunnable() {
                @Override
                public void run() {
                    if (!player.isOnline() || !debugPlayers.contains(uuid)) {
                        cancel();
                        debugTasks.remove(uuid);
                        debugPlayers.remove(uuid);
                        return;
                    }
                    for (TeleportZone zone : plugin.getTeleportManager().getZones()) {
                        if (zone.getWorld().equals(player.getWorld())) {
                            drawZoneBoundary(zone, false, player);
                        }
                    }
                }
            };
            task.runTaskTimer(plugin, 0L, 4L);
            debugTasks.put(uuid, task);
            ChatKind.INFO.send(player, ChatKind.PORTAL, "Zone debug visualization <#80FF80>enabled</#80FF80>. Run <#7EC8E3>/tpzone debug</#7EC8E3> again to disable.");
        }
    }

    @Execute(name = "bypass")
    @Description("Toggle teleport bypass — enter zones without being teleported (for setup)")
    public void bypass(@Context Player player) {
        boolean isBypassing = plugin.getTeleportManager().toggleBypass(player.getUniqueId());
        if (isBypassing) {
            ChatKind.INFO.send(player, ChatKind.PORTAL, "Teleport bypass <#80FF80>enabled</#80FF80>. Entering zones will show info but not teleport you.");
        } else {
            ChatKind.INFO.send(player, ChatKind.PORTAL, "Teleport bypass <#FF8080>disabled</#FF8080>. Zones will teleport normally.");
        }
    }

    private void showZoneBoundaries(Player player, TeleportZone zone, int duration) {
        new BukkitRunnable() {
            int ticks = 0;
            final int maxTicks = duration * 20;

            @Override
            public void run() {
                if (ticks >= maxTicks || !player.isOnline()) {
                    cancel();
                    return;
                }

                drawZoneBoundary(zone, false, player);
                ticks += 4;
            }
        }.runTaskTimer(plugin, 0L, 4L);
    }

    private void drawZoneBoundary(TeleportZone zone, boolean waveEffect, Player recipient) {
        double minX = zone.getMinX();
        double minY = zone.getMinY();
        double minZ = zone.getMinZ();
        double maxX = zone.getMaxX();
        double maxY = zone.getMaxY();
        double maxZ = zone.getMaxZ();

        double step = Math.max(0.5, (maxX - minX + maxY - minY + maxZ - minZ) / 300.0);
        long currentTime = System.currentTimeMillis();

        // Bottom face
        drawLine(zone.getWorld(), recipient, minX, minY, minZ, maxX, minY, minZ, step, waveEffect, currentTime);
        drawLine(zone.getWorld(), recipient, minX, minY, minZ, minX, minY, maxZ, step, waveEffect, currentTime);
        drawLine(zone.getWorld(), recipient, maxX, minY, minZ, maxX, minY, maxZ, step, waveEffect, currentTime);
        drawLine(zone.getWorld(), recipient, minX, minY, maxZ, maxX, minY, maxZ, step, waveEffect, currentTime);

        // Top face
        drawLine(zone.getWorld(), recipient, minX, maxY, minZ, maxX, maxY, minZ, step, waveEffect, currentTime);
        drawLine(zone.getWorld(), recipient, minX, maxY, minZ, minX, maxY, maxZ, step, waveEffect, currentTime);
        drawLine(zone.getWorld(), recipient, maxX, maxY, minZ, maxX, maxY, maxZ, step, waveEffect, currentTime);
        drawLine(zone.getWorld(), recipient, minX, maxY, maxZ, maxX, maxY, maxZ, step, waveEffect, currentTime);

        // Vertical edges
        drawLine(zone.getWorld(), recipient, minX, minY, minZ, minX, maxY, minZ, step, waveEffect, currentTime);
        drawLine(zone.getWorld(), recipient, maxX, minY, minZ, maxX, maxY, minZ, step, waveEffect, currentTime);
        drawLine(zone.getWorld(), recipient, minX, minY, maxZ, minX, maxY, maxZ, step, waveEffect, currentTime);
        drawLine(zone.getWorld(), recipient, maxX, minY, maxZ, maxX, maxY, maxZ, step, waveEffect, currentTime);
    }

    private void drawLine(org.bukkit.World world, Player recipient, double x1, double y1, double z1, double x2, double y2, double z2, double step, boolean waveEffect, long currentTime) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double dz = z2 - z1;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance == 0) return;

        // Vertical edge when Y span dominates — wave should offset X, not Y
        boolean isVertical = Math.abs(dy) > Math.abs(dx) && Math.abs(dy) > Math.abs(dz);
        int points = (int) (distance / step);

        for (int i = 0; i <= points; i++) {
            double ratio = (double) i / points;
            double x = x1 + dx * ratio;
            double y = y1 + dy * ratio;
            double z = z1 + dz * ratio;

            if (waveEffect) {
                double wave = Math.sin((currentTime / 500.0) + ratio * Math.PI * 4) * 0.3;
                if (isVertical) {
                    x += wave;
                } else {
                    y += wave;
                }

                Particle.DustOptions dustOptions = new Particle.DustOptions(Color.AQUA, 1.2f);
                spawnParticle(world, recipient, Particle.DUST, x, y, z, 1, 0.1, 0.1, 0.1, 0, dustOptions);
                spawnParticle(world, recipient, Particle.BUBBLE_POP, x, y - 0.2, z, 1, 0.1, 0.1, 0.1, 0);
                if (Math.random() < 0.1) {
                    spawnParticle(world, recipient, Particle.DOLPHIN, x, y, z, 1, 0.2, 0.2, 0.2, 0);
                }
            } else {
                spawnParticle(world, recipient, Particle.END_ROD, x, y, z, 1, 0, 0, 0, 0);
                spawnParticle(world, recipient, Particle.ELECTRIC_SPARK, x, y, z, 1, 0.1, 0.1, 0.1, 0);
            }
        }
    }

    private void spawnParticle(org.bukkit.World world, Player recipient, Particle particle, double x, double y, double z, int count, double offsetX, double offsetY, double offsetZ, double speed) {
        if (recipient != null) {
            recipient.spawnParticle(particle, x, y, z, count, offsetX, offsetY, offsetZ, speed);
        } else {
            world.spawnParticle(particle, x, y, z, count, offsetX, offsetY, offsetZ, speed);
        }
    }

    private <T> void spawnParticle(org.bukkit.World world, Player recipient, Particle particle, double x, double y, double z, int count, double offsetX, double offsetY, double offsetZ, double speed, T data) {
        if (recipient != null) {
            recipient.spawnParticle(particle, x, y, z, count, offsetX, offsetY, offsetZ, speed, data);
        } else {
            world.spawnParticle(particle, x, y, z, count, offsetX, offsetY, offsetZ, speed, data);
        }
    }
}