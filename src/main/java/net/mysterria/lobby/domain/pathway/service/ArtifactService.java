package net.mysterria.lobby.domain.pathway.service;

import net.mysterria.lobby.MysterriaLobby;
import net.mysterria.lobby.domain.pathway.model.Pathway;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class ArtifactService {

    private final MysterriaLobby plugin;
    private final PathwayService pathways;
    private final Map<String, ItemDisplay> displays = new HashMap<>();
    private BukkitTask spinner;
    private String worldName;
    private float scale;
    private int spinTicks;
    private float angle;

    public ArtifactService(MysterriaLobby plugin, PathwayService pathways) {
        this.plugin = plugin;
        this.pathways = pathways;
        reload();
    }

    public void reload() {
        stop();
        YamlConfiguration config = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "pathways.yml"));
        if (!config.contains("artifacts.world")) throw new IllegalStateException("missing 'artifacts' in pathways.yml");
        worldName = config.getString("artifacts.world");
        scale = (float) config.getDouble("artifacts.scale");
        spinTicks = config.getInt("artifacts.spin-ticks");
        World world = Bukkit.getWorld(worldName);
        if (world != null) {
            for (Pathway pathway : pathways.getPathways().values()) {
                Location at = pathway.getArtifact().toLocation(world);
                if (world.isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)) spawn(pathway, world);
            }
        }
        spinner = Bukkit.getScheduler().runTaskTimer(plugin, this::spin, spinTicks, spinTicks);
    }

    public void stop() {
        if (spinner != null) spinner.cancel();
        spinner = null;
        displays.values().forEach(ItemDisplay::remove);
        displays.clear();
    }

    public void move(Pathway pathway, Location to) {
        pathways.saveArtifact(pathway, new Vector(round(to.getX()), round(to.getY()), round(to.getZ())));
        ItemDisplay old = displays.remove(pathway.getId());
        if (old != null) old.remove();
        spawn(pathway, to.getWorld());
    }

    private static double round(double value) {
        return Math.round(value * 4) / 4.0;
    }

    public void onChunkLoad(Chunk chunk) {
        if (!chunk.getWorld().getName().equals(worldName)) return;
        for (Pathway pathway : pathways.getPathways().values()) {
            if (pathway.getArtifact().getBlockX() >> 4 == chunk.getX() && pathway.getArtifact().getBlockZ() >> 4 == chunk.getZ()) {
                Bukkit.getScheduler().runTask(plugin, () -> spawn(pathway, chunk.getWorld()));
            }
        }
    }

    private void spawn(Pathway pathway, World world) {
        ItemDisplay old = displays.get(pathway.getId());
        if (old != null && old.isValid()) return;
        Location at = pathway.getArtifact().toLocation(world);
        displays.put(pathway.getId(), world.spawn(at, ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.setItemStack(pathways.uniqueness(pathway));
            display.setBillboard(Display.Billboard.FIXED);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setViewRange(4f);
            display.setTransformation(turned(angle));
        }));
    }

    private void spin() {
        angle = (angle + 90) % 360;
        displays.values().removeIf(display -> !display.isValid());
        for (ItemDisplay display : displays.values()) {
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(spinTicks);
            display.setTransformation(turned(angle));
        }
    }

    private Transformation turned(float degrees) {
        return new Transformation(new Vector3f(), new Quaternionf().rotateY((float) Math.toRadians(degrees)),
                new Vector3f(scale, scale, scale), new Quaternionf());
    }
}
