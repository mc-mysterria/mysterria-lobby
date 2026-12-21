package net.mysterria.lobby.util.screen;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import lombok.Data;
import lombok.experimental.Accessors;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

public class WorldScreen {

    @Data
    @Accessors(fluent = true)
    public static class Look {
        private final NamespacedKey model;
        private final int idle, hover, active;
        private final TextColor text;
    }

    public static class Style {
        public double distance = 17 / 16.0;
        public double width = 1.0, height = 12.4 / 16.0;
        public double glassX = 0, glassY = 0.5 / 16, glassW = 12 / 16.0, glassH = 8.4 / 16.0;
        public double glassWithBody = 0.04;

        public double textScale = 0.08;
        public int labelChars = 31;

        public double cardInset = 0.025;
        public double windowTop = 0.02, windowHeight = 0.11;
        public double underWindow = 0.018;

        public double previewZ = 0.045;
        public float previewDepth = 0.3f;
        public float previewScale = 0.13f, previewScaleSmall = 0.08f;
        public Predicate<ItemStack> previewLarge = item -> true;
        public int spinTicks = 6;
        public float spinDegrees = 30;

        public NamespacedKey panelModel = new NamespacedKey("example", "gui/panel");
        public NamespacedKey screenPiece, cardPiece, cardWindowPiece, cursorPiece;
        public int bezel = 0x74501f, bezelRim = 0x4e3214, glass = 0xe3cc9c, card = 0xf2e4c2, cursor = 0x3b2414;
        public int cardTint = 0xF2E4C2;
        public TextColor text = TextColor.color(0x3b2414), dim = TextColor.color(0x7a5a3a);
        public Look tab = new Look(null, 0xB8924A, 0xF2D27C, 0xC98A2E, TextColor.color(0x3b2414));
        public Look row = new Look(null, 0xE3CC9C, 0xF0C66A, 0xD8B47E, TextColor.color(0x3b2414));
        public Look close = new Look(null, 0xA8432F, 0xE0664A, 0xA8432F, TextColor.color(0xF2E4C2));

        public double maxAngle = 55, maxDrift = 2;

        public static Style painted(String namespace) {
            Style s = new Style();
            s.panelModel = new NamespacedKey(namespace, "gui/panel");
            s.screenPiece = new NamespacedKey(namespace, "gui/screen/screen");
            s.cardPiece = new NamespacedKey(namespace, "gui/screen/card");
            s.cardWindowPiece = new NamespacedKey(namespace, "gui/screen/card_window");
            s.cursorPiece = new NamespacedKey(namespace, "gui/screen/needle");
            NamespacedKey plate = new NamespacedKey(namespace, "gui/screen/plate");
            NamespacedKey band = new NamespacedKey(namespace, "gui/screen/band");
            s.tab = new Look(plate, s.tab.idle(), s.tab.hover(), s.tab.active(), s.tab.text());
            s.close = new Look(plate, s.close.idle(), s.close.hover(), s.close.active(), s.close.text());
            s.row = new Look(band, s.row.idle(), s.row.hover(), s.row.active(), s.row.text());
            return s;
        }
    }

    public interface Body {
        void remove();
    }

    public interface Page {
        void build(WorldScreen screen);
    }

    @Data
    private static class Button {
        private final String id;
        private final double x, y, w, h;
        private final Runnable action;
        private final Supplier<List<Component>> info;
        private final Look look;

        boolean contains(double px, double py) {
            return Math.abs(px - x) <= w / 2 && Math.abs(py - y) <= h / 2;
        }
    }

    private static final double HOLD = 0.02;
    private static final Map<UUID, WorldScreen> OPEN = new HashMap<>();
    private static final Map<UUID, Integer> CLOSED_AT = new HashMap<>();
    private static NamespacedKey freezeKey;
    private static BukkitTask ticker;
    private static boolean listening;

    private final Plugin plugin;
    private final Player player;
    private final Style style;
    private final Consumer<Player> onClose;
    private final Body body;
    private final double glassZ;
    private final Location anchor, feet;
    private final Vector forward, right, up;
    private final Quaternionf rotation;
    private final List<Entity> frame = new ArrayList<>();
    private final List<Entity> content = new ArrayList<>();
    private final Map<String, Button> buttons = new LinkedHashMap<>();
    private final Map<String, ItemDisplay> faces = new HashMap<>();
    private final Set<String> activeIds = new HashSet<>();
    private final Map<String, Supplier<ItemStack>> previews = new HashMap<>();
    private ItemDisplay cursor;
    private ItemDisplay cardFace;
    private TextDisplay infoText;
    private double cardX, cardTop, textTop, textLines, fullTop, windowTextTop;
    private int fullLines, windowLines, infoChars;
    private Supplier<List<Component>> defaultInfo = List::of;
    private ItemDisplay previewModel;
    private ItemStack previewItem;
    private Supplier<ItemStack> defaultPreview = () -> null;
    private float previewScale, spin;
    private int spinTicks;
    private String hovered;
    private double cursorX = Double.NaN, cursorY = Double.NaN;
    private int pressedAt = -1;

    private WorldScreen(Plugin plugin, Player player, Style style, Consumer<Player> onClose,
                        BiFunction<Player, Location, Body> bodies) {
        this.plugin = plugin;
        this.player = player;
        this.style = style;
        this.onClose = onClose;
        Location view = player.getEyeLocation();
        body = bodies == null ? null : bodies.apply(player, view.clone());
        glassZ = body == null ? 0 : style.glassWithBody;
        feet = player.getLocation();
        forward = view.getDirection().normalize();
        Vector side = forward.clone().crossProduct(new Vector(0, 1, 0));
        right = side.lengthSquared() < 1e-6
                ? new Vector(-Math.cos(Math.toRadians(view.getYaw())), 0, -Math.sin(Math.toRadians(view.getYaw()))).normalize()
                : side.normalize();
        up = right.clone().crossProduct(forward).normalize();
        anchor = view.clone().add(forward.clone().multiply(style.distance));
        anchor.setYaw(0);
        anchor.setPitch(0);
        Vector back = forward.clone().multiply(-1);
        rotation = new Quaternionf().setFromNormalized(new Matrix3f(
                (float) right.getX(), (float) right.getY(), (float) right.getZ(),
                (float) up.getX(), (float) up.getY(), (float) up.getZ(),
                (float) back.getX(), (float) back.getY(), (float) back.getZ()));
        previewScale = style.previewScale;
    }

    public static WorldScreen open(Plugin plugin, Player player, Style style, Page first, Consumer<Player> onClose,
                                   BiFunction<Player, Location, Body> bodies) {
        start(plugin);
        WorldScreen old = OPEN.remove(player.getUniqueId());
        if (old != null) old.close(false);
        WorldScreen screen = new WorldScreen(plugin, player, style, onClose, bodies);
        OPEN.put(player.getUniqueId(), screen);
        screen.buildFrame();
        screen.freeze(true);
        screen.show(first);
        return screen;
    }

    public static boolean busy(Player player) {
        return OPEN.containsKey(player.getUniqueId())
                || Integer.valueOf(Bukkit.getCurrentTick()).equals(CLOSED_AT.get(player.getUniqueId()));
    }

    public static void shutdown() {
        for (WorldScreen s : List.copyOf(OPEN.values())) s.close(false);
        OPEN.clear();
        if (ticker != null) ticker.cancel();
        ticker = null;
    }

    public Player player() {
        return player;
    }

    public Style style() {
        return style;
    }

    public void close() {
        close(true);
    }

    private void close(boolean sound) {
        OPEN.remove(player.getUniqueId(), this);
        CLOSED_AT.put(player.getUniqueId(), Bukkit.getCurrentTick());
        frame.forEach(Entity::remove);
        content.forEach(Entity::remove);
        frame.clear();
        content.clear();
        if (body != null) body.remove();
        freeze(false);
        if (sound && player.isOnline()) player.playSound(player, Sound.ITEM_BOOK_PAGE_TURN, 0.6f, 0.6f);
        onClose.accept(player);
    }

    private static void start(Plugin plugin) {
        if (freezeKey == null) freezeKey = new NamespacedKey(plugin, "world_screen_freeze");
        if (ticker == null) {
            ticker = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
                for (WorldScreen s : List.copyOf(OPEN.values())) s.tick();
            }, 1L, 1L);
        }
        if (!listening) {
            listening = true;
            Bukkit.getPluginManager().registerEvents(new Events(), plugin);
        }
    }

    private void freeze(boolean on) {
        for (Attribute attribute : new Attribute[]{Attribute.MOVEMENT_SPEED, Attribute.FLYING_SPEED, Attribute.JUMP_STRENGTH, Attribute.GRAVITY}) {
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance == null) continue;
            instance.removeModifier(freezeKey);
            if (on) {
                instance.addTransientModifier(new AttributeModifier(freezeKey, -1,
                        AttributeModifier.Operation.MULTIPLY_SCALAR_1, EquipmentSlotGroup.ANY));
            }
        }
        if (on) {
            player.setVelocity(new Vector(0, 0, 0));
            player.setFallDistance(0f);
        }
    }

    private void buildFrame() {
        if (body == null) {
            frame.add(spawnRect(null, 0, 0, -0.004, style.width + 0.02, style.height + 0.02, style.bezelRim));
            frame.add(spawnRect(null, 0, 0, 0, style.width, style.height, style.bezel));
        }
        frame.add(style.screenPiece != null
                ? spawnRect(style.screenPiece, style.glassX, style.glassY, 0.002, style.glassW, style.glassH, 0xFFFFFF)
                : spawnRect(null, style.glassX, style.glassY, 0.002, style.glassW, style.glassH, style.glass));
        player.playSound(player, Sound.BLOCK_NOTE_BLOCK_HAT, 0.5f, 1.6f);
    }

    public void show(Page page) {
        content.forEach(Entity::remove);
        content.clear();
        buttons.clear();
        faces.clear();
        activeIds.clear();
        previews.clear();
        defaultPreview = () -> null;
        hovered = null;
        page.build(this);
        showPreview(defaultPreview.get());
        showInfo(defaultInfo.get());
    }

    public void info(double x, double y, double w, double h, Supplier<List<Component>> fallback) {
        defaultInfo = fallback;
        if (infoText != null) return;
        double line = 0.25 * style.textScale, bottom = y - h / 2 + style.cardInset;
        cardX = x;
        cardTop = y + h / 2;
        fullTop = cardTop - style.cardInset;
        windowTextTop = cardTop - style.windowTop - style.windowHeight - style.underWindow;
        fullLines = (int) Math.floor((fullTop - bottom) / line);
        windowLines = (int) Math.floor((windowTextTop - bottom) / line);
        infoChars = (int) Math.floor((w - 2 * style.cardInset) / (0.13 * style.textScale));
        textTop = fullTop;
        textLines = fullLines;
        cardFace = style.cardPiece != null ? spawnRect(style.cardPiece, x, y, 0.004, w, h, style.cardTint)
                : spawnRect(null, x, y, 0.004, w, h, style.card);
        frame.add(cardFace);
        infoText = spawnText(x, fullTop, Component.empty(), true);
        frame.add(infoText);
        previewModel = anchor.getWorld().spawn(anchor, ItemDisplay.class, d -> {
            privateTo(d);
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            d.setTransformation(turned(0));
        });
        frame.add(previewModel);
    }

    public void preview(String id, Supplier<ItemStack> item) {
        previews.put(id, item);
    }

    public void defaultPreview(Supplier<ItemStack> item) {
        defaultPreview = item;
    }

    public void button(String id, double x, double y, double w, double h, String label, Look look, Runnable action,
                       Supplier<List<Component>> info) {
        Button b = new Button(id, x, y, w, h, action, info == null ? List::of : info, look);
        buttons.put(id, b);
        ItemDisplay face = spawnRect(look.model(), x, y, 0.006, w, h, look.idle());
        faces.put(id, face);
        content.add(face);
        String shown = label.length() > style.labelChars ? label.substring(0, style.labelChars - 1) + "…" : label;
        content.add(spawnText(x, y, Component.text(shown).color(look.text()), false));
    }

    public void active(String id) {
        activeIds.add(id);
        light(id, false);
    }

    public void label(double x, double y, Component text) {
        content.add(spawnText(x, y, text, false));
    }

    public void panel(NamespacedKey piece, double x, double y, double w, double h, int rgb) {
        content.add(spawnRect(piece, x, y, 0.005, w, h, rgb));
    }

    private ItemDisplay spawnRect(NamespacedKey piece, double x, double y, double z, double w, double h, int rgb) {
        return anchor.getWorld().spawn(anchor, ItemDisplay.class, d -> {
            privateTo(d);
            d.setItemStack(rectItem(piece, rgb));
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            d.setTransformation(place(x, y, z, (float) w, (float) h, 0.02f));
        });
    }

    private TextDisplay spawnText(double x, double y, Component text, boolean top) {
        double line = 0.25 * style.textScale;
        return anchor.getWorld().spawn(anchor, TextDisplay.class, d -> {
            privateTo(d);
            d.text(text);
            d.setDefaultBackground(false);
            d.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            d.setShadowed(false);
            d.setLineWidth(1000);
            if (top) d.setAlignment(TextDisplay.TextAlignment.LEFT);
            float s = (float) style.textScale;
            d.setTransformation(place(x, top ? y - line : y - line / 2, 0.009, s, s, s));
        });
    }

    private void privateTo(Display d) {
        d.setVisibleByDefault(false);
        d.setPersistent(false);
        d.setBrightness(new Display.Brightness(15, 15));
        player.showEntity(plugin, d);
    }

    private Transformation place(double x, double y, double z, float sx, float sy, float sz) {
        z += glassZ;
        Vector at = right.clone().multiply(x).add(up.clone().multiply(y)).add(forward.clone().multiply(-z));
        return new Transformation(new Vector3f((float) at.getX(), (float) at.getY(), (float) at.getZ()),
                new Quaternionf(rotation), new Vector3f(sx, sy, sz), new Quaternionf());
    }

    private ItemStack rectItem(NamespacedKey piece, int rgb) {
        ItemStack item = new ItemStack(Material.PAPER);
        item.editMeta(m -> m.setItemModel(piece != null ? piece : style.panelModel));
        item.setData(io.papermc.paper.datacomponent.DataComponentTypes.CUSTOM_MODEL_DATA,
                io.papermc.paper.datacomponent.item.CustomModelData.customModelData().addColor(Color.fromRGB(rgb)).build());
        return item;
    }

    private Transformation turned(float degrees) {
        float s = previewScale;
        double y = cardTop - style.windowTop - style.windowHeight / 2;
        Transformation at = place(cardX, y, style.previewZ, s, s, s * style.previewDepth);
        return new Transformation(at.getTranslation(), at.getLeftRotation(), at.getScale(),
                new Quaternionf().rotateY((float) Math.toRadians(degrees)));
    }

    private void showPreview(ItemStack item) {
        if (previewModel == null) return;
        if (item == null && previewItem == null) return;
        if (item != null && previewItem != null && item.isSimilar(previewItem)) return;
        previewItem = item == null ? null : item.asOne();
        previewScale = previewItem == null || style.previewLarge.test(previewItem) ? style.previewScale : style.previewScaleSmall;
        if (style.cardPiece != null) {
            cardFace.setItemStack(rectItem(previewItem != null && style.cardWindowPiece != null
                    ? style.cardWindowPiece : style.cardPiece, style.cardTint));
        }
        textTop = previewItem == null ? fullTop : windowTextTop;
        textLines = previewItem == null ? fullLines : windowLines;
        spin = 0;
        spinTicks = 0;
        previewModel.setInterpolationDuration(0);
        previewModel.setTransformation(turned(spin));
        previewModel.setItemStack(previewItem);
    }

    private void tick() {
        if (!player.isOnline() || player.isDead() || player.getWorld() != anchor.getWorld() || !holdStill()) {
            close(player.isOnline());
            return;
        }
        Location view = player.getEyeLocation();
        if (Math.toDegrees(view.getDirection().angle(forward)) > style.maxAngle) {
            close(true);
            return;
        }
        aim(view);
        if (previewItem != null && ++spinTicks >= style.spinTicks) {
            spinTicks = 0;
            spin = (spin + style.spinDegrees) % 360;
            previewModel.setInterpolationDelay(0);
            previewModel.setInterpolationDuration(style.spinTicks);
            previewModel.setTransformation(turned(spin));
        }
    }

    private boolean holdStill() {
        player.setFallDistance(0f);
        double moved = player.getLocation().distance(feet);
        if (moved <= HOLD) return true;
        if (moved > style.maxDrift) return false;
        Location back = feet.clone();
        back.setYaw(player.getLocation().getYaw());
        back.setPitch(player.getLocation().getPitch());
        player.setVelocity(new Vector(0, 0, 0));
        player.teleport(back);
        return true;
    }

    private void aim(Location view) {
        Vector from = view.toVector();
        Vector dir = view.getDirection().normalize();
        Vector normal = forward.clone().multiply(-1);
        double facing = dir.dot(normal);
        double px = Double.NaN, py = Double.NaN;
        if (facing < -1e-6) {
            double t = anchor.toVector().subtract(from).dot(normal) / facing;
            Vector rel = from.clone().add(dir.clone().multiply(t)).subtract(anchor.toVector());
            px = rel.dot(right);
            py = rel.dot(up);
        }
        boolean onScreen = Math.abs(px) <= style.width / 2 && Math.abs(py) <= style.height / 2;
        String now = null;
        if (onScreen) {
            for (Button b : buttons.values()) {
                if (b.contains(px, py)) {
                    now = b.id;
                    break;
                }
            }
        }
        if (Objects.equals(now, hovered)) return;
        if (hovered != null) light(hovered, false);
        hovered = now;
        if (hovered != null) {
            light(hovered, true);
            player.playSound(player, Sound.BLOCK_NOTE_BLOCK_HAT, 0.15f, 2.0f);
            List<Component> lines = buttons.get(hovered).info.get();
            Supplier<ItemStack> own = previews.get(hovered);
            showPreview(own != null ? own.get() : defaultPreview.get());
            showInfo(lines.isEmpty() ? defaultInfo.get() : lines);
        } else {
            showPreview(defaultPreview.get());
            showInfo(defaultInfo.get());
        }
    }

    private void moveCursor(double x, double y) {
        if (Double.isNaN(x)) {
            if (Double.isNaN(cursorX)) return;
            cursorX = cursorY = Double.NaN;
            cursor.setInterpolationDuration(0);
            cursor.setTransformation(place(0, 0, 0.012, 0, 0, 0));
            return;
        }
        boolean appearing = Double.isNaN(cursorX);
        if (!appearing && Math.hypot(x - cursorX, y - cursorY) < 0.003) return;
        cursorX = x;
        cursorY = y;
        float size = style.cursorPiece != null ? 0.022f : 0.014f;
        cursor.setInterpolationDuration(appearing ? 0 : 2);
        cursor.setInterpolationDelay(0);
        cursor.setTransformation(place(x, y, 0.012, size, size, 0.02f));
    }

    private void light(String id, boolean on) {
        ItemDisplay face = faces.get(id);
        Button b = buttons.get(id);
        if (face == null || b == null) return;
        Look look = b.look;
        face.setItemStack(rectItem(look.model(), on ? look.hover() : activeIds.contains(id) ? look.active() : look.idle()));
    }

    private void press() {
        int tick = Bukkit.getCurrentTick();
        if (tick == pressedAt) return;
        pressedAt = tick;
        aim(player.getEyeLocation());
        if (hovered == null) return;
        Button b = buttons.get(hovered);
        if (b != null && b.action != null) {
            player.playSound(player, Sound.UI_BUTTON_CLICK, 0.5f, 1.4f);
            b.action.run();
        }
    }

    private void showInfo(List<Component> lines) {
        if (infoText == null) return;
        List<Component> wrapped = new ArrayList<>();
        for (Component line : lines) {
            TextColor color = style.dim.equals(line.color()) ? style.dim : style.text;
            for (String part : wrap(PlainTextComponentSerializer.plainText().serialize(line), infoChars)) {
                wrapped.add(Component.text(part).color(color));
            }
        }
        int max = (int) textLines;
        if (wrapped.size() > max) {
            wrapped = new ArrayList<>(wrapped.subList(0, Math.max(0, max - 1)));
            wrapped.add(Component.text("…").color(style.dim));
        }
        Component out = Component.empty();
        for (int i = 0; i < wrapped.size(); i++) {
            if (i > 0) out = out.append(Component.newline());
            out = out.append(wrapped.get(i));
        }
        infoText.text(out);
        double line = 0.25 * style.textScale;
        float s = (float) style.textScale;
        infoText.setTransformation(place(cardX, textTop - Math.max(1, wrapped.size()) * line, 0.009, s, s, s));
    }

    public static List<String> wrap(String text, int width) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            while (word.length() > width) {
                if (!line.isEmpty()) {
                    out.add(line.toString());
                    line.setLength(0);
                }
                out.add(word.substring(0, width));
                word = word.substring(width);
            }
            if (!line.isEmpty() && line.length() + 1 + word.length() > width) {
                out.add(line.toString());
                line.setLength(0);
            }
            if (!line.isEmpty()) line.append(' ');
            line.append(word);
        }
        if (!line.isEmpty() || out.isEmpty()) out.add(line.toString());
        return out;
    }

    private static final class Events implements org.bukkit.event.Listener {
        private static WorldScreen of(Player player) {
            return OPEN.get(player.getUniqueId());
        }

        @EventHandler(priority = EventPriority.LOWEST)
        public void onSwing(io.papermc.paper.event.player.PlayerArmSwingEvent event) {
            WorldScreen s = of(event.getPlayer());
            if (s == null || event.getHand() != EquipmentSlot.HAND) return;
            event.setCancelled(true);
            s.press();
        }

        @EventHandler(priority = EventPriority.LOWEST)
        public void onInteract(PlayerInteractEvent event) {
            WorldScreen s = of(event.getPlayer());
            if (s == null) return;
            event.setCancelled(true);
            if (event.getHand() != null && event.getHand() != EquipmentSlot.HAND) return;
            if (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) s.close(true);
        }

        @EventHandler(priority = EventPriority.LOWEST)
        public void onInteractEntity(PlayerInteractEntityEvent event) {
            WorldScreen s = of(event.getPlayer());
            if (s == null) return;
            event.setCancelled(true);
            s.close(true);
        }

        @EventHandler(priority = EventPriority.LOWEST)
        public void onAttack(io.papermc.paper.event.player.PrePlayerAttackEntityEvent event) {
            if (of(event.getPlayer()) != null) event.setCancelled(true);
        }

        @EventHandler(priority = EventPriority.LOWEST)
        public void onHit(EntityDamageByEntityEvent event) {
            if (event.getDamager() instanceof Player player && of(player) != null) event.setCancelled(true);
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onHurt(EntityDamageEvent event) {
            if (event.getEntity() instanceof Player player && of(player) != null) of(player).close(true);
        }

        @EventHandler
        public void onSneak(PlayerToggleSneakEvent event) {
            if (event.isSneaking() && of(event.getPlayer()) != null) of(event.getPlayer()).close(true);
        }

        @EventHandler
        public void onSwitch(PlayerItemHeldEvent event) {
            if (of(event.getPlayer()) != null) of(event.getPlayer()).close(true);
        }

        @EventHandler
        public void onDrop(PlayerDropItemEvent event) {
            WorldScreen s = of(event.getPlayer());
            if (s == null) return;
            event.setCancelled(true);
            s.close(true);
        }

        @EventHandler
        public void onSwapHand(PlayerSwapHandItemsEvent event) {
            WorldScreen s = of(event.getPlayer());
            if (s == null) return;
            event.setCancelled(true);
            s.close(true);
        }

        @EventHandler
        public void onQuit(PlayerQuitEvent event) {
            if (of(event.getPlayer()) != null) of(event.getPlayer()).close(false);
        }
    }
}
