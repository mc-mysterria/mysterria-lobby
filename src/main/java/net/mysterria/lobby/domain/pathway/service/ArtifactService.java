package net.mysterria.lobby.domain.pathway.service;

import net.mysterria.lobby.MysterriaLobby;
import net.kyori.adventure.text.Component;
import net.mysterria.lobby.domain.pathway.model.Pathway;
import net.mysterria.lobby.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ArtifactService {

    private final MysterriaLobby plugin;
    private final PathwayService pathways;
    private final Map<String, ItemDisplay> displays = new HashMap<>();
    private final Map<String, TextDisplay> labels = new HashMap<>();
    private BukkitTask spinner;
    private String worldName;
    private float scale;
    private int spinTicks;
    private float angle;
    private double labelOffset;
    private float labelScale;
    private List<String> labelLines;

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
        if (!config.contains("artifacts.label.lines")) throw new IllegalStateException("missing 'artifacts.label' in pathways.yml");
        labelOffset = config.getDouble("artifacts.label.offset");
        labelScale = (float) config.getDouble("artifacts.label.scale");
        labelLines = config.getStringList("artifacts.label.lines");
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
        labels.values().forEach(TextDisplay::remove);
        labels.clear();
    }

    public void move(Pathway pathway, Location to) {
        pathways.saveArtifact(pathway, new Vector(round(to.getX()), round(to.getY()), round(to.getZ())));
        ItemDisplay old = displays.remove(pathway.getId());
        if (old != null) old.remove();
        TextDisplay oldLabel = labels.remove(pathway.getId());
        if (oldLabel != null) oldLabel.remove();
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
            if (pathway.isArtifactUseFixed()) {
                display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            }
            display.setBillboard(Display.Billboard.FIXED);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setViewRange(4f);
            display.setTransformation(turned(pathway, angle));
        }));
        double offset = Double.isNaN(pathway.getArtifactLabelOffset()) ? labelOffset : pathway.getArtifactLabelOffset();
        labels.put(pathway.getId(), world.spawn(at.clone().add(0, offset, 0), TextDisplay.class, label -> {
            label.setPersistent(false);
            label.text(label(pathway));
            label.setBillboard(Display.Billboard.CENTER);
            label.setAlignment(TextDisplay.TextAlignment.CENTER);
            label.setShadowed(true);
            label.setDefaultBackground(false);
            label.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            label.setBrightness(new Display.Brightness(15, 15));
            label.setViewRange(2f);
            label.setTransformation(new Transformation(new Vector3f(), new Quaternionf(),
                    new Vector3f(labelScale, labelScale, labelScale), new Quaternionf()));
        }));
    }

    private Component label(Pathway pathway) {
        Component text = Component.empty();
        boolean first = true;
        for (String line : labelLines) {
            if (line.contains("{holder}") && pathway.getHolder().isEmpty()) continue;
            if (!first) text = text.append(Component.newline());
            first = false;
            text = text.append(Text.of(line
                    .replace("{holder}", pathway.getHolder())
                    .replace("{name}", pathway.getName())
                    .replace("{color}", pathway.getColor())
                    .replace("{sequence0}", pathway.sequence(0))));
        }
        return text;
    }

    private void spin() {
        angle = (angle + 90) % 360;
        displays.values().removeIf(display -> !display.isValid());
        for (Map.Entry<String, ItemDisplay> entry : displays.entrySet()) {
            Pathway pathway = pathways.getPathways().get(entry.getKey());
            if (pathway == null) continue;
            ItemDisplay display = entry.getValue();
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(spinTicks);
            display.setTransformation(turned(pathway, angle));
        }
    }

    private Transformation turned(Pathway pathway, float degrees) {
        float s = pathway.getArtifactScale() > 0 ? pathway.getArtifactScale() : scale;
        return new Transformation(new Vector3f(), new Quaternionf().rotateY((float) Math.toRadians(degrees)),
                new Vector3f(s, s, s), new Quaternionf());
    }
}
