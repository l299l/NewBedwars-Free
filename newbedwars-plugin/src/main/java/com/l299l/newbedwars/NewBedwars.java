package com.l299l.newbedwars;

import com.l299l.newbedwars.arena.setup.SetupSessions;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.api.NewBedwarsAPI;
import com.l299l.newbedwars.api.events.NewBedwarsReloadEvent;
import com.l299l.newbedwars.api.events.PlayerSendToLobbyEvent;
import com.l299l.newbedwars.apiimpl.ApiEvents;
import com.l299l.newbedwars.apiimpl.NewBedwarsApiImpl;
import com.l299l.newbedwars.arena.maintenance.MaintenanceEditGuard;
import com.l299l.newbedwars.arena.shops.customitems.GamePermissions;
import com.l299l.newbedwars.arena.team.TeamSelectorManager;
import com.l299l.newbedwars.bossbar.AddonBossBars;
import com.l299l.newbedwars.config.data.sql.Database;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.group.ArenaGroupManager;
import com.l299l.newbedwars.arena.group.MapVoteManager;
import com.l299l.newbedwars.arena.generators.leveling.GeneratorLeveling;
import com.l299l.newbedwars.display.TeamStyles;
import com.l299l.newbedwars.events.gameplay.SetupListener;
import com.l299l.newbedwars.extensions.PluginDetector;
import com.l299l.newbedwars.network.NetworkManager;
import com.l299l.newbedwars.placeholder.LeaderboardPlaceholders;
import com.l299l.newbedwars.placeholder.NewBedwarsExpansion;
import com.l299l.newbedwars.arena.shops.customitems.CustomItemManager;
import com.l299l.newbedwars.bossbar.BossBarManager;
import com.l299l.newbedwars.commands.LangStandaloneCommand;
import com.l299l.newbedwars.commands.LobbyStandaloneCommand;
import com.l299l.newbedwars.commands.bedwars.MainCommand;
import com.l299l.newbedwars.commands.party.PartyCommand;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.config.Updater;
import com.l299l.newbedwars.utils.ErrorOnce;
import com.l299l.newbedwars.config.data.DataManager;
import com.l299l.newbedwars.config.data.IOExecutor;
import com.l299l.newbedwars.placeholder.PapiText;
import com.l299l.newbedwars.placeholder.registry.RegistryDefaults;
import com.l299l.newbedwars.player.LobbyService;
import com.l299l.newbedwars.tablist.TablistManager;
import com.l299l.newbedwars.text.animation.Animations;
import com.l299l.newbedwars.update.UpdateNotifier;
import com.l299l.newbedwars.update.UpdateService;
import com.l299l.newbedwars.version.ServerSoftware;
import com.l299l.newbedwars.world.template.ArenaMaps;
import com.l299l.newbedwars.config.data.LobbyData;
import com.l299l.newbedwars.config.properties.LangMessages;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.events.gameplay.*;
import com.l299l.newbedwars.events.lifecycle.ChatEvent;
import com.l299l.newbedwars.events.lifecycle.InitializationEvent;
import com.l299l.newbedwars.events.lifecycle.LanguageEvent;
import com.l299l.newbedwars.gui.GUIManager;
import com.l299l.newbedwars.npc.JoinNpcManager;
import com.l299l.newbedwars.parties.PartyManager;
import com.l299l.newbedwars.player.PlayerManager;
import com.l299l.newbedwars.scoreboard.ScoreboardManager;
import com.l299l.newbedwars.world.chunkgenerators.VoidGenerator;
import com.l299l.newbedwars.world.template.ArenaResetPipeline;
import com.l299l.newbedwars.world.template.BackgroundTasks;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.plugin.Plugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Level;

public final class NewBedwars extends JavaPlugin {
    private MainCommand mainCommand;
    private NewBedwarsApiImpl apiImpl;
    private CombatTracker combatTracker;
    public static NewBedwars plugin;
    private Location lobbyLocation;
    private Updater updater;
    private GUIManager guiManager;
    private CustomItemManager customItemManager;
    private PlayerManager playerManager;
    private HashMap<String, GeneratorLeveling> generatorLeveling;
    private Messages messages;
    private Properties properties;
    private LangMessages langMessages;
    private DataManager dataManager;
    private PartyManager partyManager;
    private BossBarManager bossBarManager;
    private ScoreboardManager scoreboardManager;
    private TablistManager tablistManager;
    private AddonBossBars addonBossBars;
    private JoinNpcManager joinNpcManager;
    private ArenaGroupManager arenaGroupManager;
    private MapVoteManager mapVoteManager;
    private TeamSelectorManager teamSelectorManager;
    private UpdateService updateService;
    private BukkitTask safetyTask;

    public NewBedwars() {
        plugin = this;
    }

    private boolean started;

    @Override
    public void onEnable() {
        ServerSoftware.Check check = ServerSoftware.check(ServerSoftware.isPaper(getClassLoader()), Bukkit.getBukkitVersion());
        if (check != ServerSoftware.Check.OK) {
            if (check == ServerSoftware.Check.NOT_PAPER) {
                getLogger().severe("This NewBedwars version needs Paper 1.21.4 or newer (or a Paper fork). Spigot is not supported.");
            } else {
                getLogger().severe("This NewBedwars version needs Paper 1.21.4 or newer (this server runs "
                        + Bukkit.getBukkitVersion() + "). NewBedwars 2.8-beta is the last build for 1.17-1.21.3.");
            }
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        guiManager = new GUIManager();
        customItemManager = new CustomItemManager();
        updater = new Updater();
        playerManager = new PlayerManager();
        generatorLeveling = new HashMap<>();
        joinNpcManager = new JoinNpcManager();
        arenaGroupManager = new ArenaGroupManager();
        mapVoteManager = new MapVoteManager();
        teamSelectorManager = new TeamSelectorManager();
        started = true;
        updateService = new UpdateService(this);
        reloadAll();
        mainCommand = new MainCommand();
        Objects.requireNonNull(getCommand("bw")).setExecutor(mainCommand);
        Objects.requireNonNull(getCommand("lobby")).setExecutor(new LobbyStandaloneCommand());
        LangStandaloneCommand langCmd = new LangStandaloneCommand();
        Objects.requireNonNull(getCommand("lang")).setExecutor(langCmd);
        Objects.requireNonNull(getCommand("lang")).setTabCompleter(langCmd);
        PartyCommand partyCmd = new PartyCommand();
        Objects.requireNonNull(getCommand("party")).setExecutor(partyCmd);
        Objects.requireNonNull(getCommand("party")).setTabCompleter(partyCmd);
        Objects.requireNonNull(getCommand("p")).setExecutor(partyCmd);
        Objects.requireNonNull(getCommand("p")).setTabCompleter(partyCmd);
        if (PluginDetector.isPlaceholderAPIPresent()) {
            new NewBedwarsExpansion(this).register();
            PapiText.enable();
        }
        joinNpcManager.start();
        addonBossBars = new AddonBossBars();
        addonBossBars.start();
        apiImpl = new NewBedwarsApiImpl();
        getServer().getPluginManager().registerEvents(apiImpl, this);
        getServer().getServicesManager().register(NewBedwarsAPI.class, apiImpl, this, ServicePriority.Normal);
        getServer().getConsoleSender().sendMessage(Component.text("[NewBedwars]: NewBedwars v" + getPluginMeta().getVersion() + " is ", NamedTextColor.GREEN).append(Component.text("Enabled", NamedTextColor.DARK_GREEN)));
    }

    @Override
    public void onDisable() {
        if (!started) return;
        shutdownStep("tasks", () -> {
            cancelSafetyTask();
            LeaderboardPlaceholders.stop();
            PapiText.disable();
            GamePermissions.revokeAll();
            getServer().getServicesManager().unregisterAll(this);
            if (updateService != null) updateService.stop();
            if (bossBarManager != null) bossBarManager.stopAll();
            if (tablistManager != null) tablistManager.stop();
            if (scoreboardManager != null) scoreboardManager.stopAll();
            if (addonBossBars != null) addonBossBars.stop();
        });
        shutdownStep("join NPCs", joinNpcManager::shutdown);
        int active = 0;
        for (IArena arena : new ArrayList<>(ArenaRegistry.all())) {
            if (!arena.getPlayers().isEmpty() || !arena.getSpectators().isEmpty()) active++;
            else if (!arena.getPlayersOnSetup().isEmpty()) {
                shutdownStep("setup players of " + arena.getArenaName(), () -> {
                    for (UUID p : new ArrayList<>(arena.getPlayersOnSetup())) {
                        Player pl = Bukkit.getPlayer(p);
                        if (pl == null) continue;
                        SetupSessions.leave(arena, pl);
                        LobbyService.sendToLobby(pl, PlayerSendToLobbyEvent.Reason.SERVER_SHUTDOWN);
                        pl.kick(messages.component(pl, Msg.SHUTDOWN_KICK, RenderContext.of(pl)));
                    }
                });
            }
        }
        if (active > 0) {
            getServer().getConsoleSender().sendMessage(Component.text("[NewBedwars]: " + active + " arena(s) still active — forcing shutdown...", NamedTextColor.YELLOW));
        }
        for (IArena arena : new ArrayList<>(ArenaRegistry.all())) {
            shutdownStep("arena " + arena.getArenaName(), arena::forceShutdown);
        }
        shutdownStep("lobby location", () -> LobbyData.save(lobbyLocation));
        if (BackgroundTasks.running() > 0) {
            getLogger().info("Waiting for arena maintenance (enable, copy, import, restore, delete) to finish...");
            if (!BackgroundTasks.await(30_000L)) {
                getLogger().warning("Arena maintenance did not finish in 30 seconds; check the affected arenas after the restart");
            }
        }
        IOExecutor.flush();
        shutdownStep("data", () -> {
            if (dataManager != null) dataManager.save();
        });
        if (ArenaMaps.isEnabled() && Properties.RollbackRestoreOnShutdown) {
            ArenaResetPipeline.awaitRunningCopies(30_000L);
            for (IArena arena : ArenaRegistry.all()) {
                String name = arena.getArenaName();
                if (!ArenaMaps.hasTemplate(name) || !ArenaMaps.isDirty(name)) continue;
                if (ArenaResetPipeline.isCopying(name)) continue;
                try {
                    ArenaMaps.restoreOffline(name, arena.getArenaWorld().getName());
                } catch (IOException | RuntimeException e) {
                    getLogger().warning("Could not restore map of arena " + name + " on shutdown: " + e.getMessage());
                }
            }
        }
        shutdownStep("network", NetworkManager::shutdown);
        shutdownStep("data", () -> {
            if (dataManager != null) dataManager.stop();
        });
        shutdownStep("database", Database::shutdown);
        IOExecutor.flush();
        getServer().getConsoleSender().sendMessage(Component.text("[NewBedwars]: NewBedwars v" + getPluginMeta().getVersion() + " is ", NamedTextColor.RED).append(Component.text("Disabled", NamedTextColor.DARK_RED)));
    }

    private void shutdownStep(String what, Runnable step) {
        try {
            step.run();
        } catch (RuntimeException | LinkageError e) {
            getLogger().log(Level.SEVERE, "Error while stopping (" + what + "); continuing with the shutdown", e);
        }
    }

    private boolean loadedOnce;

    public void reloadAll() {
        boolean reload = loadedOnce;
        if (reload) ApiEvents.reload(NewBedwarsReloadEvent.Stage.PRE);
        ErrorOnce.reset();
        RegistryDefaults.install();
        NetworkManager.shutdown();
        HandlerList.unregisterAll(this);
        cancelSafetyTask();
        for (IArena arena : new ArrayList<>(ArenaRegistry.all())) {
            if (!arena.getPlayers().isEmpty() || !arena.getSpectators().isEmpty()) {
                arena.stop();
            }
        }
        ArenaRegistry.clear();
        updater.reloadLanguages();
        updater.reloadBossBars();
        updater.reloadScoreboards();
        updater.reloadTablists();
        updater.reloadAnimations();
        Animations.load(updater.getAnimationsConf(), getLogger());
        updater.reloadTeams();
        TeamStyles.load(updater.getTeamsConf(), getLogger());
        updater.reloadGeneratorsConfigurations();
        if (langMessages == null) langMessages = new LangMessages(updater.getLangConfs());
        langMessages.reloadMessages();
        if (messages == null) messages = new Messages(this, updater);
        updater.updateConf();
        properties = new Properties();
        if (dataManager != null) dataManager.stop();
        dataManager = new DataManager();
        dataManager.load(updater.takeLegacyUpgradePrices());
        arenaGroupManager.load();
        mapVoteManager.clear();
        partyManager = keepParties(partyManager, this, messages);
        if (bossBarManager != null) bossBarManager.stopAll();
        bossBarManager = new BossBarManager(updater.getBossBarsConf());
        bossBarManager.loadBossBars();
        bossBarManager.startLobbyBossBar();
        if (scoreboardManager != null) scoreboardManager.stopAll();
        scoreboardManager = new ScoreboardManager(updater.getScoreboardsConf());
        scoreboardManager.loadScoreboards();
        if (tablistManager != null) tablistManager.stop();
        TablistManager previousTablists = tablistManager;
        tablistManager = TablistManager.load(updater.getTablistsConf(), getLogger());
        if (previousTablists != null) tablistManager.inheritOverrides(previousTablists);
        tablistManager.start();
        reloadGenerators();
        reloadEvents();
        lobbyLocation = null;
        NetworkManager.restart(this);
        if (NetworkManager.get() == null) partyManager.forgetNetworkParties();
        if (updateService != null) updateService.restart();
        loadedOnce = true;
        if (reload) ApiEvents.reload(NewBedwarsReloadEvent.Stage.POST);
    }

    static PartyManager keepParties(PartyManager current, Plugin plugin, Messages messages) {
        return current != null ? current : new PartyManager(plugin, messages);
    }

    public Properties getProperties() {
        return properties;
    }
    public LangMessages getLangMessages() {
        return langMessages;
    }
    public Messages getMessages() {
        return messages;
    }
    public GUIManager getGuiManager() {
        return guiManager;
    }
    public PlayerManager getPlayerManager() {
        return playerManager;
    }
    public CustomItemManager getCustomItemManager() {
        return customItemManager;
    }
    public DataManager getDataManager() {
        return dataManager;
    }
    public PartyManager getPartyManager() {
        return partyManager;
    }

    public BossBarManager getBossBarManager() {
        return bossBarManager;
    }

    public AddonBossBars getAddonBossBars() {
        return addonBossBars;
    }

    public TablistManager getTablistManager() {
        return tablistManager;
    }

    public ScoreboardManager getScoreboardManager() {
        return scoreboardManager;
    }

    public ArenaGroupManager getArenaGroupManager() {
        return arenaGroupManager;
    }

    public MapVoteManager getMapVoteManager() {
        return mapVoteManager;
    }

    public JoinNpcManager getJoinNpcManager() {
        return joinNpcManager;
    }

    public UpdateService getUpdateService() {
        return updateService;
    }

    public File getPluginFile() {
        return getFile();
    }

    public CombatTracker getCombatTracker() {
        return combatTracker;
    }

    public MainCommand getMainCommand() {
        return mainCommand;
    }

    public Location getLobbyLocation() {
        if (lobbyLocation == null) {
            lobbyLocation = LobbyData.load();
        }
        return lobbyLocation != null ? lobbyLocation : Bukkit.getWorlds().get(0).getSpawnLocation();
    }

    public void setLobbyLocation(Location location) {
        this.lobbyLocation = location;
        LobbyData.save(location);
    }

    public HashMap<String, GeneratorLeveling> getGeneratorLeveling() {
        return generatorLeveling;
    }

    @Override
    public ChunkGenerator getDefaultWorldGenerator(String worldName, String id) {
        return new VoidGenerator();
    }

    private void cancelSafetyTask() {
        if (safetyTask != null) {
            safetyTask.cancel();
            safetyTask = null;
        }
    }

    private void reloadEvents(){
        getServer().getPluginManager().registerEvents(new LanguageEvent(this), this);
        getServer().getPluginManager().registerEvents(new InitializationEvent(this), this);
        combatTracker = new CombatTracker();
        CombatTracker combat = combatTracker;
        CombatListener deaths = new CombatListener(combat);
        for (Listener listener : List.of(new ConnectionListener(this), new SpectatorListener(this), new SetupListener(),
                new InventoryListener(), new ArenaCommandListener(this), deaths, new MobListener(),
                new BlockListener(this), new MovementListener(combat, deaths), new CustomItemListener(this))) {
            getServer().getPluginManager().registerEvents(listener, this);
        }
        cancelSafetyTask();
        safetyTask = getServer().getScheduler().runTaskTimer(this, new ArenaSafetyTask(deaths),
                ArenaSafetyTask.PERIOD_TICKS, ArenaSafetyTask.PERIOD_TICKS);
        if (PluginDetector.isPlaceholderAPIPresent()) {
            LeaderboardPlaceholders.start(this, playerManager, Properties.LeaderboardRefreshSeconds);
        }
        getServer().getPluginManager().registerEvents(new ChatEvent(this), this);
        getServer().getPluginManager().registerEvents(new MaintenanceEditGuard(), this);
        if (dataManager != null && dataManager.getPlayerDataSql() != null) {
            getServer().getPluginManager().registerEvents(dataManager.getPlayerDataSql(), this);
        }
        if (apiImpl != null) {
            getServer().getPluginManager().registerEvents(apiImpl, this);
        }
        joinNpcManager.registerListeners();
        getServer().getPluginManager().registerEvents(mapVoteManager, this);
        getServer().getPluginManager().registerEvents(teamSelectorManager, this);
        if (updateService != null) {
            getServer().getPluginManager().registerEvents(new UpdateNotifier(this, updateService), this);
        }
        guiManager.reloadGuis();
    }

    public void reloadGeneratorConfigs() {
        updater.reloadGeneratorsConfigurations();
        reloadGenerators();
    }

    private void reloadGenerators() {
        generatorLeveling.clear();
        for (int i = 0; i < updater.getGeneratorsConfigurations().size(); i++) {
            FileConfiguration configuration = updater.getGeneratorsConfigurations().get(i);
            generatorLeveling.put(configuration.getString("ConfigurationId"), new GeneratorLeveling(configuration));
        }
    }
}
