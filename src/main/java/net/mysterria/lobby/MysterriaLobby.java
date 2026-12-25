package net.mysterria.lobby;

import dev.rollczi.litecommands.LiteCommands;
import dev.rollczi.litecommands.bukkit.LiteBukkitFactory;
import dev.rollczi.litecommands.bukkit.LiteBukkitMessages;
import dev.rollczi.litecommands.message.LiteMessages;
import net.kyori.adventure.text.Component;
import net.mysterria.lobby.commands.ArtifactCommand;
import net.mysterria.lobby.commands.LobbyCommands;
import net.mysterria.lobby.commands.RulesCommand;
import net.mysterria.lobby.commands.ZonesCommand;
import net.mysterria.lobby.config.ConfigManager;
import net.mysterria.lobby.domain.items.JoinItemManager;
import net.mysterria.lobby.domain.pathway.listener.ArtifactChunkListener;
import net.mysterria.lobby.domain.pathway.service.ArtifactService;
import net.mysterria.lobby.domain.pathway.service.PathwayService;
import net.mysterria.lobby.domain.player.PlayerVisibilityManager;
import net.mysterria.lobby.domain.protection.WorldProtectionManager;
import net.mysterria.lobby.domain.spawn.SpawnManager;
import net.mysterria.lobby.domain.zones.TeleportManager;
import net.mysterria.lobby.feature.actionbar.ActionBarManager;
import net.mysterria.lobby.feature.announcement.AnnouncementManager;
import net.mysterria.lobby.feature.bossbar.BossBarManager;
import net.mysterria.lobby.feature.doublejump.DoubleJumpManager;
import net.mysterria.lobby.gui.GuiManager;
import net.mysterria.lobby.listeners.*;
import net.mysterria.lobby.util.ChatKind;
import net.mysterria.lobby.util.screen.WorldScreen;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class MysterriaLobby extends JavaPlugin {

    private static MysterriaLobby instance;

    private ConfigManager configManager;
    private GuiManager guiManager;
    private TeleportManager teleportManager;
    private PlayerVisibilityManager playerVisibilityManager;
    private WorldProtectionManager worldProtectionManager;
    private JoinItemManager joinItemManager;
    private SpawnManager spawnManager;
    private RulesCommand rulesCommand;
    private PathwayService pathwayService;
    private ArtifactService artifactService;

    private ActionBarManager actionBarManager;
    private AnnouncementManager announcementManager;
    private BossBarManager bossBarManager;
    private DoubleJumpManager doubleJumpManager;

    private LiteCommands<CommandSender> liteCommands;
    private final ExecutorService fileWriter = Executors.newSingleThreadExecutor();

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        this.configManager = new ConfigManager(this);
        this.guiManager = new GuiManager(this);
        this.teleportManager = new TeleportManager(this);
        this.playerVisibilityManager = new PlayerVisibilityManager(this);
        this.worldProtectionManager = new WorldProtectionManager(this);
        this.joinItemManager = new JoinItemManager(this);
        this.spawnManager = new SpawnManager(this);
        this.rulesCommand = new RulesCommand(this);
        this.pathwayService = new PathwayService(this);
        this.artifactService = new ArtifactService(this, pathwayService);

        this.actionBarManager = new ActionBarManager(this);
        this.announcementManager = new AnnouncementManager(this);
        this.bossBarManager = new BossBarManager(this);
        this.doubleJumpManager = new DoubleJumpManager(this);

        setupCommands();
        registerListeners();

        getLogger().info("MysterriaLobby has been enabled!");
    }

    @Override
    public void onDisable() {
        if (liteCommands != null) liteCommands.unregister();
        WorldScreen.shutdown();
        if (artifactService != null) artifactService.stop();
        if (teleportManager != null) teleportManager.cancelAllTeleports();
        if (actionBarManager != null) actionBarManager.stop();
        if (announcementManager != null) announcementManager.stop();
        if (bossBarManager != null) bossBarManager.stop();
        if (doubleJumpManager != null) doubleJumpManager.stop();
        fileWriter.shutdown();
        try {
            if (!fileWriter.awaitTermination(10, TimeUnit.SECONDS)) getLogger().severe("A file save did not finish in 10 s");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        getLogger().info("MysterriaLobby has been disabled!");
    }

    /** Runs a file save away from the server thread, in the order the saves were asked for. */
    public void saveLater(Runnable save) {
        fileWriter.execute(save);
    }

    private void setupCommands() {
        this.liteCommands = LiteBukkitFactory.builder("mysterria-lobby", this)
                .commands(new LobbyCommands(this), new ArtifactCommand(this), new ZonesCommand(this), rulesCommand)
                .message(LiteMessages.MISSING_PERMISSIONS, "This command is for staff.")
                .message(LiteBukkitMessages.PLAYER_NOT_FOUND, name -> name + " is not online.")
                .invalidUsage((invocation, usage, chain) -> chain.resolve(invocation, "Use " + String.join(" or ", usage.getSchematic().all())))
                .result(String.class, (invocation, text, chain) -> ChatKind.WARNING.send(invocation.sender(), ChatKind.LOBBY, Component.text(text)))
                .build();
    }

    private void registerListeners() {
        getServer().getPluginManager().registerEvents(new JoinListener(this), this);
        getServer().getPluginManager().registerEvents(new TeleportListener(this), this);
        getServer().getPluginManager().registerEvents(new WorldProtectionListener(this), this);
        getServer().getPluginManager().registerEvents(new MenuListener(this), this);
        getServer().getPluginManager().registerEvents(new VoidDamageListener(this), this);
        getServer().getPluginManager().registerEvents(new JumpPadListener(), this);
        getServer().getPluginManager().registerEvents(new DoubleJumpListener(this), this);
        getServer().getPluginManager().registerEvents(new ArtifactChunkListener(artifactService), this);
    }

    public void reload() {
        configManager.reload();
        guiManager.reload();
        teleportManager.reload();
        playerVisibilityManager.reload();
        worldProtectionManager.reload();
        spawnManager.reload();
        rulesCommand.reload();
        actionBarManager.reload();
        announcementManager.reload();
        bossBarManager.reload();
        doubleJumpManager.reload();
        pathwayService.reload();
        artifactService.reload();
    }

    public static MysterriaLobby getInstance() { return instance; }

    public ConfigManager getConfigManager() { return configManager; }
    public GuiManager getGuiManager() { return guiManager; }
    public TeleportManager getTeleportManager() { return teleportManager; }
    public PlayerVisibilityManager getPlayerVisibilityManager() { return playerVisibilityManager; }
    public WorldProtectionManager getWorldProtectionManager() { return worldProtectionManager; }
    public JoinItemManager getJoinItemManager() { return joinItemManager; }
    public SpawnManager getSpawnManager() { return spawnManager; }
    public RulesCommand getRulesCommand() { return rulesCommand; }
    public ActionBarManager getActionBarManager() { return actionBarManager; }
    public AnnouncementManager getAnnouncementManager() { return announcementManager; }
    public BossBarManager getBossBarManager() { return bossBarManager; }
    public DoubleJumpManager getDoubleJumpManager() { return doubleJumpManager; }
    public PathwayService getPathwayService() { return pathwayService; }
    public ArtifactService getArtifactService() { return artifactService; }
}
