package net.mysterria.lobby.domain.pathway.service;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.TextDecoration;
import net.mysterria.lobby.MysterriaLobby;
import net.mysterria.lobby.domain.actions.ActionExecutor;
import net.mysterria.lobby.domain.pathway.model.Pathway;
import net.mysterria.lobby.util.SkullUtil;
import net.mysterria.lobby.util.Text;
import net.mysterria.lobby.util.screen.WorldScreen;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PathwayService {

    private static final double ROW_X = -0.125, ROW_TOP = 0.145, ROW_STEP = 0.037, ROW_W = 0.43, ROW_H = 0.033;
    private static final double CARD_X = 0.235, CARD_Y = -0.02, CARD_W = 0.21, CARD_H = 0.36;
    private static final double TITLE_Y = 0.215, CLOSE_Y = -0.225;

    private final MysterriaLobby plugin;
    @Getter
    private final Map<String, Pathway> pathways = new LinkedHashMap<>();
    private YamlConfiguration guide;
    private float previewScale;

    public PathwayService(MysterriaLobby plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        YamlConfiguration config = load("pathways.yml");
        previewScale = (float) require(config, "preview-scale").getDouble("preview-scale");
        pathways.clear();
        ConfigurationSection section = require(config, "pathways").getConfigurationSection("pathways");
        for (String id : section.getKeys(false)) {
            pathways.put(id, parse(id, section.getConfigurationSection(id)));
        }
        guide = load("guide.yml");
        require(guide, "title");
        require(guide, "rows");
    }

    public boolean openPathway(Player player, String id) {
        Pathway pathway = pathways.get(id);
        if (pathway == null) return false;
        if (bedrock(player)) {
            List<String> lines = new ArrayList<>(List.of(pathway.getTheme(), ""));
            for (int n = 9; n >= 0; n--) lines.add("Sequence " + n + ": " + pathway.sequence(n));
            if (!pathway.getHolder().isEmpty()) lines.addAll(List.of("", "Last epoch: " + pathway.getHolder()));
            tell(player, pathway.getName() + " Pathway", lines, Map.of("Play", List.of("[SERVER_SELECTOR]")));
            return true;
        }
        open(player, screen -> buildPathway(screen, pathway), pathway.getPreviewScale() > 0 ? pathway.getPreviewScale() : previewScale);
        return true;
    }

    public void openGuide(Player player) {
        if (bedrock(player)) {
            List<String> lines = new ArrayList<>();
            Map<String, List<String>> buttons = new LinkedHashMap<>();
            ConfigurationSection rows = guide.getConfigurationSection("rows");
            for (String id : rows.getKeys(false)) {
                String label = rows.getString(id + ".label", id);
                lines.add(label + ": " + String.join(" ", rows.getStringList(id + ".info")).replace("  ", " ") + "\n");
                List<String> actions = rows.getStringList(id + ".actions");
                if (!actions.isEmpty()) buttons.put(label, actions);
            }
            tell(player, guide.getString("title"), lines, buttons);
            return;
        }
        open(player, this::buildGuide, previewScale);
    }

    private static boolean bedrock(Player player) {
        return player.getUniqueId().getMostSignificantBits() == 0L || "Geyser".equals(player.getClientBrandName());
    }

    // The screen holds the player still and is drawn from displays Bedrock does not show; a dialog reaches it as a form.
    private void tell(Player player, String title, List<String> lines, Map<String, List<String>> buttons) {
        List<ActionButton> answers = buttons.entrySet().stream().map(button -> ActionButton.builder(Component.text(button.getKey()))
                .action(DialogAction.customClick((view, audience) -> Bukkit.getScheduler().runTask(plugin,
                        () -> ActionExecutor.executeActions(player, button.getValue())), ClickCallback.Options.builder().build()))
                .build()).toList();
        player.showDialog(Dialog.create(dialog -> dialog.empty()
                .base(DialogBase.builder(Component.text(title))
                        .body(List.of(DialogBody.plainMessage(Component.text(String.join("\n", lines))))).build())
                .type(DialogType.multiAction(answers, ActionButton.builder(Component.text("Close")).build(), 1))));
    }

    public void giveHuntKit(Player player) {
        for (Pathway pathway : pathways.values()) {
            ItemStack head = SkullUtil.createCustomHead(pathway.getCharacteristicTexture());
            head.editMeta(meta -> meta.itemName(Text.of("<" + pathway.getColor() + ">" + pathway.getName() + " Characteristic")));
            player.getInventory().addItem(head).values().forEach(left -> player.getWorld().dropItem(player.getLocation(), left));
        }
    }

    public void saveArtifact(Pathway pathway, Vector at) {
        pathway.setArtifact(at);
        plugin.saveLater(() -> writeArtifact(pathway, at));
    }

    private void writeArtifact(Pathway pathway, Vector at) {
        File file = new File(plugin.getDataFolder(), "pathways.yml");
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        String path = "pathways." + pathway.getId() + ".artifact.";
        config.set(path + "x", at.getX());
        config.set(path + "y", at.getY());
        config.set(path + "z", at.getZ());
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save the " + pathway.getName() + " Uniqueness to pathways.yml: " + e.getMessage());
        }
    }

    public ItemStack uniqueness(Pathway pathway) {
        ItemStack item = new ItemStack(Material.PAPER);
        item.editMeta(meta -> meta.setItemModel(pathway.getUniquenessModel()));
        return item;
    }

    private void open(Player player, WorldScreen.Page page, float scale) {
        if (WorldScreen.busy(player)) return;
        WorldScreen.Style style = WorldScreen.Style.painted("lobby");
        style.previewScale = scale;
        WorldScreen.open(plugin, player, style, page, p -> { }, null);
    }

    private void buildPathway(WorldScreen screen, Pathway pathway) {
        WorldScreen.Style style = screen.style();
        List<Component> card = new ArrayList<>();
        if (!pathway.getHolder().isEmpty()) {
            card.add(Component.text("Last epoch:").color(style.dim));
            card.add(Component.text(pathway.getHolder()));
            card.add(Component.empty());
        }
        card.add(Component.text(pathway.getTheme()));
        screen.info(CARD_X, CARD_Y, CARD_W, CARD_H, () -> card);
        screen.defaultPreview(() -> uniqueness(pathway));
        screen.label(ROW_X, TITLE_Y, Component.text(pathway.getName() + " Pathway").color(style.text).decorate(TextDecoration.BOLD));
        for (int number = 9; number >= 0; number--) {
            int n = number;
            String id = "sequence:" + n;
            screen.button(id, ROW_X, ROW_TOP - (9 - n) * ROW_STEP, ROW_W, ROW_H, n + "   " + pathway.sequence(n), style.row, null,
                    () -> List.of(Component.text("Sequence " + n), Component.text(pathway.sequence(n)), Component.empty(),
                            Component.text(rank(n)).color(style.dim)));
            if (n == 0) screen.active(id);
        }
        screen.button("play", CARD_X, TITLE_Y, 0.19, 0.055, "Play", style.tab, () -> act(screen, List.of("[SERVER_SELECTOR]")),
                () -> List.of(Component.text("Open the server selector."), Component.text("Pathways are chosen on Main.").color(style.dim)));
        screen.button("close", CARD_X, CLOSE_Y, CARD_W, 0.04, "Close", style.close, screen::close, null);
    }

    private void buildGuide(WorldScreen screen) {
        WorldScreen.Style style = screen.style();
        List<Component> intro = guide.getStringList("intro").stream().map(line -> (Component) Component.text(line)).toList();
        screen.info(CARD_X, CARD_Y, CARD_W, CARD_H, () -> intro);
        screen.label(ROW_X, TITLE_Y, Component.text(guide.getString("title")).color(style.text).decorate(TextDecoration.BOLD));
        ConfigurationSection rows = guide.getConfigurationSection("rows");
        int i = 0;
        for (String id : rows.getKeys(false)) {
            ConfigurationSection row = rows.getConfigurationSection(id);
            List<String> actions = row.getStringList("actions");
            List<Component> info = row.getStringList("info").stream().map(line -> (Component) Component.text(line)).toList();
            screen.button(id, ROW_X, ROW_TOP - i++ * ROW_STEP * 1.5, ROW_W, ROW_H, row.getString("label", id), style.row,
                    actions.isEmpty() ? null : () -> act(screen, actions), () -> info);
        }
        screen.button("close", CARD_X, CLOSE_Y, CARD_W, 0.04, "Close", style.close, screen::close, null);
    }

    private void act(WorldScreen screen, List<String> actions) {
        Player player = screen.player();
        screen.close();
        ActionExecutor.executeActions(player, actions);
    }

    private static String rank(int sequence) {
        if (sequence == 0) return "A true god.";
        if (sequence <= 2) return "An angel.";
        if (sequence <= 4) return "A demigod.";
        return "A low Sequence Beyonder.";
    }

    private Pathway parse(String id, ConfigurationSection section) {
        List<String> sequences = section.getStringList("sequences");
        if (sequences.size() != 10) throw new IllegalStateException("pathways.yml: " + id + " needs 10 sequences, 9 to 0");
        ConfigurationSection at = section.getConfigurationSection("artifact");
        NamespacedKey model = NamespacedKey.fromString(section.getString("uniqueness-model", ""));
        if (at == null || model == null) throw new IllegalStateException("pathways.yml: " + id + " needs uniqueness-model and artifact");
        return new Pathway(id, section.getString("name", id), section.getString("color", "#FFFFFF"), section.getString("theme", ""),
                model, section.getString("characteristic-texture", ""),
                new Vector(at.getDouble("x"), at.getDouble("y"), at.getDouble("z")), new ArrayList<>(sequences),
                section.getString("holder", ""), (float) section.getDouble("preview-scale", 0),
                (float) section.getDouble("artifact-scale", 0), section.getBoolean("artifact-use-fixed", false),
                section.contains("artifact-label-offset") ? section.getDouble("artifact-label-offset") : Double.NaN);
    }

    private YamlConfiguration load(String name) {
        File file = new File(plugin.getDataFolder(), name);
        if (!file.exists()) plugin.saveResource(name, false);
        return YamlConfiguration.loadConfiguration(file);
    }

    private static YamlConfiguration require(YamlConfiguration config, String key) {
        if (!config.contains(key)) throw new IllegalStateException("missing '" + key + "' in " + config.getName());
        return config;
    }
}
