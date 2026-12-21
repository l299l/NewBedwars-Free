package com.l299l.newbedwars.arena;

import com.l299l.newbedwars.parties.PartyLookup;
import com.l299l.newbedwars.arena.shops.customitems.GamePermissions;
import com.l299l.newbedwars.arena.team.TeamPicks;
import com.l299l.newbedwars.bossbar.AddonBossBars;
import com.l299l.newbedwars.bossbar.ManagedBossBar;
import com.l299l.newbedwars.scoreboard.ScoreboardOverrides;
import com.l299l.newbedwars.tablist.TablistManager;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.utils.TeamColorId;
import com.l299l.newbedwars.text.TextParser;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import com.l299l.newbedwars.arena.dragon.DragonController;
import com.l299l.newbedwars.api.events.GameEndEvent;
import com.l299l.newbedwars.api.events.GameStartingEvent;
import com.l299l.newbedwars.api.events.PlayerSpectateEvent;
import com.l299l.newbedwars.api.events.LeaveReason;
import com.l299l.newbedwars.api.events.PlayerSendToLobbyEvent;
import com.l299l.newbedwars.apiimpl.ApiEvents;
import com.l299l.newbedwars.player.LobbyService;
import com.google.gson.JsonObject;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.gamerules.Gamerules;
import com.l299l.newbedwars.parties.Party;
import com.l299l.newbedwars.arena.team.TeamAssigner;
import com.l299l.newbedwars.arena.team.TeamSelectorManager;
import com.l299l.newbedwars.arena.generators.Generator;
import com.l299l.newbedwars.arena.generators.GeneratorType;
import com.l299l.newbedwars.arena.generators.leveling.GeneratorLeveling;
import com.l299l.newbedwars.arena.phases.GamePhases;
import com.l299l.newbedwars.arena.phases.Phase;
import com.l299l.newbedwars.arena.phases.PhaseActionRun;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.arena.player.PlayerStateResetter;
import com.l299l.newbedwars.arena.player.inventory.ArmorContents;
import com.l299l.newbedwars.arena.setup.Setup;
import com.l299l.newbedwars.arena.shops.TeamShop;
import com.l299l.newbedwars.arena.shops.TeamUpgrades;
import com.l299l.newbedwars.arena.shops.customitems.customitemlogic.logics.IronGolemLogic;
import com.l299l.newbedwars.arena.shops.customitems.customitemlogic.logics.SilverfishLogic;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.player.PlayerStats;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.player.PlayerManager;
import com.l299l.newbedwars.arena.group.MapVoteManager;
import com.l299l.newbedwars.arena.setup.DecoUtils;
import com.l299l.newbedwars.scoreboard.NScoreboard;
import com.l299l.newbedwars.scoreboard.ScoreboardManager;
import com.l299l.newbedwars.world.template.ArenaMaps;
import com.l299l.newbedwars.utils.TeamColor;
import com.l299l.newbedwars.version.CompatRule;
import com.l299l.newbedwars.version.VersionCompat;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;

public class Arena implements IArena {
    public static void updateTablist(Player player) {
        if (!NewBedwars.plugin.isEnabled()) return;
        TablistManager tablists = NewBedwars.plugin.getTablistManager();
        if (tablists != null) tablists.update(player);
        if (!Properties.TablistIsolationEnabled) return;
        IArena playerArena = ArenaRegistry.byWorld(player.getWorld());
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.equals(player)) continue;
            IArena otherArena = ArenaRegistry.byWorld(other.getWorld());
            if (playerArena == null && otherArena == null) {
                player.showPlayer(NewBedwars.plugin, other);
                other.showPlayer(NewBedwars.plugin, player);
            } else if (playerArena != null && playerArena == otherArena) {
                boolean playerSpectator = playerArena.getSpectators().contains(player);
                boolean otherSpectator = playerArena.getSpectators().contains(other);
                if (!otherSpectator) player.showPlayer(NewBedwars.plugin, other);
                if (!playerSpectator) other.showPlayer(NewBedwars.plugin, player);
            } else {
                player.hidePlayer(NewBedwars.plugin, other);
                other.hidePlayer(NewBedwars.plugin, player);
            }
        }
    }

    private final HashMap<String, Team> teams = new HashMap<>();
    private Gamerules gamerules;
    private final TeamPicks teamPicks = new TeamPicks();
    private boolean enabled = false;
    private Setup setup = Setup.NO_SETUP;
    private Boolean persistedEnabled;
    private Setup persistedSetup;
    private GameStatus gameStatus;
    private final String arenaName;
    private final ArrayList<UUID> onSetupList = new ArrayList<>();
    private final ArrayList<Generator> generators = new ArrayList<>();
    private GeneratorLeveling generatorsLeveling;
    private int minPlayers;
    private int maxInTeam;
    private final RejoinManager rejoin = new RejoinManager();
    private int waitingTime;
    private GamePhases gamePhases;
    private int nextPhaseTime = 0;
    private final Set<String> eliminatedTeams = new HashSet<>();
    private int respawnTime;
    private World world;
    private final ArrayList<Player> spectatorsList = new ArrayList<>();
    private final HashMap<UUID, GamePlayer> players = new HashMap<>();
    private final HashMap<UUID, GamePlayer> finishedPlayers = new HashMap<>();
    private final Set<UUID> forfeited = new HashSet<>();
    private boolean statsRecorded = true;
    private Plugin statsOptOutOwner;
    private GameEndEvent.Reason endReason;
    private boolean endAnnounced;
    private final Set<UUID> leaving = new HashSet<>();
    private final HashMap<UUID, NScoreboard> scoreboards = new HashMap<>();
    private final HashMap<UUID, String> scoreboardBases = new HashMap<>();
    private final String worldName;
    private Location waitingPos1;
    private Location waitingPos2;
    private Location waitingSpawn;
    private ManagedBossBar arenaBossBar;
    private CountdownTimer countdownTimer;
    private BukkitTask endingTimer;
    private final ScoreboardManager scoreboardManager;
    private final DragonController dragons = new DragonController(this);
    private final ArenaResetCoordinator reset = new ArenaResetCoordinator(this);
    private final List<String> loadProblems = new ArrayList<>();
    private JsonObject extra = new JsonObject();
    private JsonObject unknownFields = new JsonObject();
    private String unresolvedGamePhasesId;
    private String unresolvedGeneratorsLevelingId;
    private final BlockTracker blocks = new BlockTracker();
    private final HashSet<UUID> playersWithResourcePack = new HashSet<>();
    private String resourcePackUrl;
    private String resourcePackHash;
    private BukkitTask tntParticleTask;
    private Integer quickVoidY;
    private long gameStartMillis = 0;
    private long gameEndMillis = 0;
    private String shopGuiId;
    private String upgradeGuiId;
    private String tablistId;
    private Map<String, String> scoreboardIds = Map.of();

    public Arena(String arenaName, World world) {
        this.arenaName = arenaName;
        this.world = world;
        this.gameStatus = GameStatus.restarting;
        worldName = world.getName();
        minPlayers = Properties.DefaultMinPlayers;
        maxInTeam = Properties.DefaultMaxInTeam;
        waitingTime = Properties.DefaultWaitingTime;
        generatorsLeveling = NewBedwars.plugin.getGeneratorLeveling().get(Properties.DefaultGeneratorConfig);
        scoreboardManager = NewBedwars.plugin.getScoreboardManager();
        GamePhases defaultPhases = Properties.GamePhases.get(Properties.DefaultGamePhase);
        gamePhases = defaultPhases != null ? new GamePhases(defaultPhases) : null;
        respawnTime = Properties.DefaultRespawnTime;
        gamerules = new Gamerules();
        world.setAutoSave(false);
        shopGuiId = Properties.DefaultTeamShopGui;
        upgradeGuiId = Properties.DefaultUpgradeShopGui;
        ArenaRegistry.register(arenaName, this);
        ArenaRegistry.bindWorld(world, this);
    }

    @Override
    public void setArenaStarting() {
        starting();
    }

    @Override
    public void start() {
        if (countdownTimer != null && gameStatus == GameStatus.starting) {
            countdownTimer.cancel();
        }
        DecoUtils.removeAllArmorStands(this);
        endAnnounced = false;
        setStatus(GameStatus.playing);
        gameStartMillis = System.currentTimeMillis();
        gameEndMillis = 0;
        finishedPlayers.clear();
        forfeited.clear();
        if (world != null) CompatRule.NATURAL_REGENERATION.set(world, !Boolean.FALSE.equals(gamerules.NaturalRegeneration));
        if (ArenaMaps.isEnabled() && ArenaMaps.hasTemplate(arenaName)) {
            ArenaMaps.markDirty(arenaName);
        }
        broadcast(Msg.GAME_STARTED);
        clearWaitingArea();
        assignTeams();
        teamPicks.clearAll();
        ApiEvents.teamsAssigned(this);
        for (Team team : teams.values()) {
            team.start();
        }
        for (Generator generator : generators) {
            generator.start();
        }
        updateBossBars();
        updateScoreboards();
        if (gamePhases != null) gamePhases.start(this);
        startTntParticleTask();
        for (Team team : new ArrayList<>(teams.values())) {
            if (team.getPlayers().isEmpty()) {
                team.stop();
            }
        }
        eliminatedTeams.clear();
        for (Team team : teams.values()) {
            if (!team.isAlive()) eliminatedTeams.add(team.getName());
        }
        ApiEvents.gameStart(this);
        if (gamePhases != null && gamePhases.getCurrentPhase() != null) {
            ApiEvents.phaseChange(this, null, gamePhases.getCurrentPhase().getName(), false);
        }
        checkWin();
    }

    private void clearWaitingArea() {
        if (waitingPos1 == null || waitingPos2 == null) return;
        int minX = Math.min(waitingPos1.getBlockX(), waitingPos2.getBlockX());
        int minY = Math.min(waitingPos1.getBlockY(), waitingPos2.getBlockY());
        int minZ = Math.min(waitingPos1.getBlockZ(), waitingPos2.getBlockZ());
        int maxX = Math.max(waitingPos1.getBlockX(), waitingPos2.getBlockX());
        int maxY = Math.max(waitingPos1.getBlockY(), waitingPos2.getBlockY());
        int maxZ = Math.max(waitingPos1.getBlockZ(), waitingPos2.getBlockZ());
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    Block b = world.getBlockAt(x, y, z);
                    if (b.getType() != Material.AIR) {
                        b.setType(Material.AIR, false);
                    }
                }
            }
        }
    }

    @Override
    public void stop() {
        shutdown(false);
    }

    @Override
    public void forceShutdown() {
        shutdown(true);
    }

    private void shutdown(boolean force) {
        abortGame(GameEndEvent.Reason.OTHER);
        setStatus(GameStatus.restarting);
        GamePermissions.revokeArena(arenaName);
        if (!force) MapVoteManager.resetArena(this);
        teamPicks.clearAll();

        if (tntParticleTask != null) {
            tntParticleTask.cancel();
            tntParticleTask = null;
        }
        if (endingTimer != null) {
            endingTimer.cancel();
            endingTimer = null;
        }
        if (countdownTimer != null) {
            countdownTimer.cancel();
            countdownTimer = null;
        }
        if (gamePhases != null) {
            gamePhases.stop();
        }
        rejoin.cancelAll();

        LeaveReason reason = force ? LeaveReason.KICKED : LeaveReason.OTHER;
        for (UUID playerId : new ArrayList<>(players.keySet())) {
            GamePlayer gp = players.get(playerId);
            if (gp != null) gp.cancelRespawnTask();
            Player player = Bukkit.getPlayer(playerId);
            if (player != null && player.getWorld() == world) {
                leave(player, reason);
            }
        }
        players.clear();
        finishedPlayers.clear();
        forfeited.clear();
        for (Player spectator : new ArrayList<>(spectatorsList)) {
            if (spectator.getWorld() == world) leave(spectator, reason);
        }
        spectatorsList.clear();
        nextPhaseTime = 0;
        gameEndMillis = 0;
        gameStartMillis = 0;
        statsRecorded = true;
        statsOptOutOwner = null;
        endReason = null;
        endAnnounced = false;

        for (Generator generator : generators) {
            generator.stop();
        }
        for (Team team : teams.values()) {
            team.stop();
        }
        discardBossBar();
        for (NScoreboard scoreboard : scoreboards.values()) {
            scoreboard.kill();
        }
        scoreboards.clear();
        scoreboardBases.clear();
        playersWithResourcePack.clear();

        IronGolemLogic.cleanupAllForArena(arenaName);
        SilverfishLogic.cleanupAllForArena(this);

        if (force) {
            dragons.removeAll();
            return;
        }
        boolean correctRollback = rollback();
        if (!correctRollback) {
            Bukkit.getServer().getLogger().severe("Could not rollback arena " + arenaName);
        }
        if (!ArenaMaps.isEnabled()) {
            setStatus(GameStatus.waiting);
        }
    }

    @Override
    public boolean rollback() {
        return reset.rollback();
    }

    public void finishReset(World newWorld) {
        reset.finishReset(newWorld);
    }

    public boolean resetMap() {
        return reset.resetMap();
    }

    public void failReset(String reason) {
        reset.failReset(reason);
    }

    void setStatus(GameStatus status) {
        GameStatus previous = gameStatus;
        gameStatus = status;
        if (previous != status) ApiEvents.stateChange(this, previous, status);
    }

    void disableBroken(String reason) {
        rememberPersisted();
        enabled = false;
        setup = Setup.NO_SETUP;
        loadProblems.add(reason);
    }

    public void autoDisable() {
        boolean wasEnabled = persistedEnabled != null ? persistedEnabled : enabled;
        Setup wasSetup = persistedEnabled != null ? persistedSetup : setup;
        disable();
        if (!enabled) {
            persistedEnabled = wasEnabled;
            persistedSetup = wasSetup;
        }
    }

    public boolean isAutoDisabled() {
        return persistedEnabled != null;
    }

    public void clearAutoDisabled() {
        persistedEnabled = null;
        persistedSetup = null;
    }

    private void rememberPersisted() {
        if (persistedEnabled != null) return;
        persistedEnabled = enabled;
        persistedSetup = setup;
    }

    boolean enabledToSave() {
        return persistedEnabled != null ? persistedEnabled : enabled;
    }

    Setup setupToSave() {
        return persistedEnabled != null ? persistedSetup : setup;
    }

    public void unbindWorld() {
        ArenaRegistry.unbindWorld(world);
    }

    public void rebindWorld(World newWorld) {
        world = newWorld;
        ArenaRegistry.bindWorld(newWorld, this);
        if (waitingSpawn != null) waitingSpawn.setWorld(newWorld);
        if (waitingPos1 != null) waitingPos1.setWorld(newWorld);
        if (waitingPos2 != null) waitingPos2.setWorld(newWorld);
        for (Team team : teams.values()) {
            team.updateWorldReference(newWorld);
        }
        for (Generator generator : generators) {
            generator.getLocation().setWorld(newWorld);
        }
    }

    @Override
    public List<String> getLoadProblems() {
        return loadProblems;
    }

    @Override
    public JsonObject getExtra() { return extra; }

    @Override
    public void setExtra(JsonObject extra) { this.extra = extra != null ? extra : new JsonObject(); }

    @Override
    public void setUnresolvedIds(String gamePhasesId, String generatorsLevelingId) {
        this.unresolvedGamePhasesId = gamePhasesId;
        this.unresolvedGeneratorsLevelingId = generatorsLevelingId;
    }

    @Override
    public JsonObject getUnknownFields() { return unknownFields; }

    @Override
    public void setUnknownFields(JsonObject unknownFields) { this.unknownFields = unknownFields != null ? unknownFields : new JsonObject(); }

    @Override
    public int getGameTime() {
        if (gameStartMillis == 0) return 0;
        if (gameStatus == GameStatus.ending && gameEndMillis > 0) return (int) ((gameEndMillis - gameStartMillis) / 1000);
        if (gameStatus != GameStatus.playing) return 0;
        return (int) ((System.currentTimeMillis() - gameStartMillis) / 1000);
    }

    @Override
    public void upgradeGenerators(GeneratorType type, Integer level) {
        for (Generator generator : generators) {
            if (generator.getType() == type) {
                generator.upgrade(level);
            }
        }
        if (type != null && level != null) ApiEvents.generatorUpgrade(this, type, level);
    }

    private void applyJoinSetup(Player player) {
        player.teleport(waitingSpawn);
        PlayerStateResetter.reset(player, GameMode.ADVENTURE);
        PlayerStateResetter.clearEffects(player);
        player.setInvulnerable(true);
        player.getInventory().setItem(8, NewBedwars.plugin.getGuiManager().getLeaveItem(player));
        addToBossBar(player);
        showScoreboard(ScoreboardManager.WAITING, player);
        players.put(player.getUniqueId(), new GamePlayer(player, null));
        TeamSelectorManager.joined(this, player);
        updateTablist(player);
        sendResourcePack(player);
    }

    @Override
    public boolean join(Player player) {
        if (players.size() >= getMaxPlayers()) return false;
        if (!tryAdmit(player)) return false;
        broadcast(Msg.PLAYER_JOINED_ARENA, viewer -> RenderContext.about(viewer, player).with("player", coloredName(player)).withText("players", Integer.toString(players.size())).withText("maxplayers", Integer.toString(getMaxPlayers())));
        checkIfCanStart();
        return true;
    }

    private boolean tryAdmit(Player player) {
        if (gameStatus != GameStatus.waiting && gameStatus != GameStatus.starting) return false;
        if (players.containsKey(player.getUniqueId())) return false;
        if (playsInOtherArena(player)) return false;
        if (!ApiEvents.playerJoin(this, player, false)) return false;
        leaveOtherSpectating(player);
        forfeitOtherRejoins(player);
        applyJoinSetup(player);
        return true;
    }

    private void leaveOtherSpectating(Player player) {
        for (IArena other : new ArrayList<>(ArenaRegistry.all())) {
            if (other != this && other.getSpectators().contains(player)
                    && (!other.isPlayerInArena(player) || player.getWorld() != other.getArenaWorld())) {
                other.leave(player, LeaveReason.COMMAND);
            }
        }
    }

    private boolean playsInOtherArena(Player player) {
        for (IArena other : ArenaRegistry.all()) {
            if (other != this && other.isPlayerInArena(player)
                    && player.getWorld() == other.getArenaWorld()) return true;
        }
        return false;
    }

    private void forfeitOtherRejoins(Player player) {
        for (IArena other : new ArrayList<>(ArenaRegistry.all())) {
            if (other != this) other.forfeitRejoin(player);
        }
    }

    @Override
    public boolean forfeitRejoin(Player player) {
        if (!players.containsKey(player.getUniqueId()) || player.getWorld() == world) return false;
        rejoin.cancel(player.getUniqueId());
        GamePlayer gp = players.get(player.getUniqueId());
        retire(player.getUniqueId());
        if (gp != null) gp.cancelRespawnTask();
        NewBedwars.plugin.getMessages().send(player, Msg.REJOIN_FORFEITED, RenderContext.of(player).withText("arena", arenaName));
        return true;
    }

    @Override
    public boolean joinParty(List<Player> partyMembers) {
        if (partyMembers.isEmpty()) return false;
        int newTotal = players.size() + partyMembers.size();
        if (newTotal > getMaxPlayers()) return false;

        List<Player> joined = new ArrayList<>();
        for (Player member : partyMembers) {
            if (tryAdmit(member)) joined.add(member);
        }

        int currentSize = players.size();
        int maxSize = getMaxPlayers();
        for (Player member : joined) {
            final String name = member.getName();
            broadcast(Msg.PLAYER_JOINED_ARENA, viewer -> RenderContext.about(viewer, member).withText("player", name).withText("players", Integer.toString(currentSize)).withText("maxplayers", Integer.toString(maxSize)));
        }
        checkIfCanStart();
        return !joined.isEmpty();
    }

    @Override
    public Map<UUID, Long> getRejoinSlots() {
        return rejoin.slots();
    }

    @Override
    public boolean rejoin(Player player) {
        if (gameStatus != GameStatus.playing) {
            return false;
        }
        if (!players.containsKey(player.getUniqueId()) || !rejoin.waiting().contains(player.getUniqueId())) {
            return false;
        }
        GamePlayer gamePlayer = players.get(player.getUniqueId());
        Team team = gamePlayer.getTeam();
        if (!team.isAlive()) {
            rejoin.cancel(player.getUniqueId());
            retire(player.getUniqueId());
            return false;
        }
        if (!ApiEvents.playerJoin(this, player, true)) return false;
        rejoin.cancel(player.getUniqueId());
        forfeited.remove(player.getUniqueId());
        gamePlayer.setLeftAt(0);
        team.addPlayer(player);
        GamePermissions.restore(NewBedwars.plugin, player, arenaName);
        addToBossBar(player);
        showScoreboard(ScoreboardManager.IN_GAME, player);
        killPlayer(player);
        updateTablist(player);
        return true;
    }

    @Override
    public void leave(Player player, LeaveReason reason) {
        if (!leaving.add(player.getUniqueId())) return;
        try {
            doLeave(player, reason);
        } finally {
            leaving.remove(player.getUniqueId());
            if (arenaBossBar != null) arenaBossBar.removePlayer(player);
        }
    }

    private void doLeave(Player player, LeaveReason reason) {
        MapVoteManager.playerLeft(this, player);
        if (teamPicks.clear(player.getUniqueId())) {
            TeamSelectorManager.refresh(this);
            TeamSelectorManager.refreshTablists(this);
        }
        if (gameStatus == GameStatus.playing && players.containsKey(player.getUniqueId())) {
            GamePermissions.suspend(player);
        } else {
            GamePermissions.revoke(player);
        }
        if (players.containsKey(player.getUniqueId()) || spectatorsList.contains(player)) {
            ApiEvents.playerLeave(this, player, reason);
        }
        Location lobby = NewBedwars.plugin.getLobbyLocation();
        if (player.getWorld() == world) LobbyService.sendToLobby(player, PlayerSendToLobbyEvent.Reason.LEFT_ARENA);
        player.setInvulnerable(false);
        PlayerStateResetter.reset(player, GameMode.SURVIVAL);
        PlayerStateResetter.clearEffects(player);
        player.setRespawnLocation(lobby, true);
        playersWithResourcePack.remove(player.getUniqueId());
        if (spectatorsList.contains(player)) {
            spectatorsList.remove(player);
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.showPlayer(NewBedwars.plugin, player);
            }
        }
        updateTablist(player);
        if (arenaBossBar != null) {
            arenaBossBar.removePlayer(player);
        }
        NScoreboard playerScoreboard = scoreboards.remove(player.getUniqueId());
        if (playerScoreboard != null) {
            playerScoreboard.kill();
        }
        scoreboardBases.remove(player.getUniqueId());
        ScoreboardOverrides.forget(player);
        AddonBossBars addonBars = NewBedwars.plugin.getAddonBossBars();
        if (addonBars != null) addonBars.removeForArena(player, arenaName);
        GamePlayer finished = finishedPlayers.get(player.getUniqueId());
        if (finished != null && finished.getLeftAt() == 0 && gameStatus == GameStatus.playing) {
            finished.setLeftAt(System.currentTimeMillis());
        }
        GamePlayer leavingPlayer = players.get(player.getUniqueId());
        if (leavingPlayer == null) return;
        leavingPlayer.cancelRespawnTask();
        final Component playerName = coloredName(player);
        if (gameStatus == GameStatus.playing) {
            leaveRunningGame(player, leavingPlayer, playerName);
        } else {
            finishLeave(player, leavingPlayer);
        }
    }

    private void leaveRunningGame(Player player, GamePlayer leavingPlayer, Component playerName) {
        forfeited.add(player.getUniqueId());
        leavingPlayer.setLeftAt(System.currentTimeMillis());
        leavingPlayer.getTeam().removePlayer(player);
        if (checkWin()) {
            retire(player.getUniqueId());
            finishLeave(player, leavingPlayer);
            return;
        }
        if (Properties.RejoinTimeEnabled && leavingPlayer.getTeam().isAlive()) {
            broadcast(Msg.PLAYER_LEFT_ARENA_GAME, viewer -> RenderContext.about(viewer, player).with("player", playerName).withText("players", Integer.toString(players.size() - 1)).withText("maxplayers", Integer.toString(getMaxPlayers())));
            rejoin.schedule(player.getUniqueId(), 20L * 60 * Properties.RejoinTime, () -> {
                retire(player.getUniqueId());
                NewBedwars.plugin.getMessages().send(player, Msg.REJOIN_TIME_OVER);
            });
        } else {
            retire(player.getUniqueId());
            broadcast(Msg.PLAYER_LEFT_ARENA_GAME, viewer -> RenderContext.about(viewer, player).with("player", playerName).withText("players", Integer.toString(players.size())).withText("maxplayers", Integer.toString(getMaxPlayers())));
        }
    }

    void retire(UUID playerId) {
        GamePermissions.forget(playerId, arenaName);
        GamePlayer gp = players.remove(playerId);
        if (gp != null && gp.getTeam() != null) finishedPlayers.putIfAbsent(playerId, gp);
    }

    private void finishLeave(Player player, GamePlayer leavingPlayer) {
        final Component playerName = coloredName(player);
        if (leavingPlayer.getTeam() != null) leavingPlayer.getTeam().removePlayer(player);
        players.remove(player.getUniqueId());
        if (!teamPicks.isEmpty()) {
            TeamSelectorManager.refresh(this);
            TeamSelectorManager.refreshTablists(this);
        }
        if (gameStatus != GameStatus.restarting) broadcast(Msg.PLAYER_LEFT_ARENA, viewer -> RenderContext.about(viewer, player).with("player", playerName).withText("players", Integer.toString(players.size())).withText("maxplayers", Integer.toString(getMaxPlayers())));
        if (gameStatus == GameStatus.starting && (players.size() < minPlayers || !hasEnoughTeams())) {
            cancelStart();
        }
    }

    @Override
    public void killPlayer(Player player) {
        if (!isPlayerInArena(player)) {
            throw new IllegalArgumentException("Player is not in arena");
        }
        Team team = getTeam(player);
        if (team == null) {
            throw new IllegalArgumentException("Player is not in team");
        }
        if (team.isBedDestroyed()) {
            GamePermissions.revoke(player);
            ApiEvents.spectate(this, player, PlayerSpectateEvent.Reason.FINAL_DEATH);
            addSpectator(player, true);
            team.removePlayer(player);
            retire(player.getUniqueId());
            checkWin();
        } else {
            ApiEvents.spectate(this, player, PlayerSpectateEvent.Reason.DEATH);
            addSpectator(player, false);
            startRespawnCountdown(player);
        }
    }

    private void startRespawnCountdown(Player player) {
        GamePlayer gp = players.get(player.getUniqueId());
        if (gp != null) gp.cancelRespawnTask();
        BukkitTask task = new BukkitRunnable() {
            int time = Math.max(1, gp != null ? gp.takeRespawnDelay(respawnTime) : respawnTime);
            @Override
            public void run() {
                if (gameStatus != GameStatus.playing || !isPlayerInArena(player)
                        || !player.isOnline() || !spectatorsList.contains(player)) {
                    cancel();
                    return;
                }
                if (gp != null) gp.setRespawnSecondsLeft(time);
                sendTitle(player, Msg.RESPAWN_COUNTDOWN_TITLE, Msg.RESPAWN_COUNTDOWN_SUBTITLE, viewer -> RenderContext.of(viewer).withText("time", Integer.toString(time)), 0, 20, 0);
                time--;
                if (time <= 0) {
                    cancel();
                    sendTitle(player, Msg.RESPAWNED_TITLE, null, RenderContext::of, 0, 20, 0);
                    respawnPlayer(player);
                }
            }
        }.runTaskTimer(NewBedwars.plugin, 0, 20);
        if (gp != null) gp.setRespawnTask(task);
    }

    @Override
    public boolean ensureRespawning(Player player) {
        if (gameStatus != GameStatus.playing || !player.isOnline() || !spectatorsList.contains(player)) return false;
        GamePlayer gp = players.get(player.getUniqueId());
        if (gp == null || gp.isRespawning() || rejoin.waiting().contains(player.getUniqueId())) return false;
        Team team = getTeam(player);
        if (team == null || team.isBedDestroyed()) return false;
        startRespawnCountdown(player);
        return true;
    }

    @Override
    public boolean isPlayerInArena(Player player) {
        return players.containsKey(player.getUniqueId());
    }

    @Override
    public Set<UUID> getPlayers() {
        return players.keySet();
    }

    @Override
    public int getActivePlayerCount() {

        if (gameStatus == GameStatus.waiting || gameStatus == GameStatus.starting) return players.size();
        int count = 0;
        for (Team team : teams.values()) {
            count += team.getPlayers().size();
        }
        return count;
    }

    @Override
    public GamePlayer getPlayer(UUID player) {
        return players.get(player);
    }

    private void abortCountdown() {
        if (countdownTimer != null) countdownTimer.cancel();
        setStatus(GameStatus.waiting);
        nextPhaseTime = 0;
        broadcast(Msg.START_CANCELED);
    }

    @Override
    public boolean vetoStart(boolean forced, GameStartingEvent.Stage stage) {
        if (!ApiEvents.gameStarting(this, forced, stage)) return false;
        if (stage == GameStartingEvent.Stage.START && !forced && gameStatus == GameStatus.starting) abortCountdown();
        return true;
    }

    @Override
    public boolean setCountdown(int seconds) {
        if (gameStatus != GameStatus.starting || countdownTimer == null) return false;
        countdownTimer.setLeft(seconds);
        nextPhaseTime = seconds;
        return true;
    }

    @Override
    public boolean hasPhaseTimer() {
        Phase current = gamePhases == null ? null : gamePhases.getCurrentPhase();
        return gameStatus == GameStatus.playing && current != null && current.hasTimer();
    }

    @Override
    public boolean setPhaseTimeLeft(int seconds) {
        if (!hasPhaseTimer()) return false;
        gamePhases.getCurrentPhase().setDuration(seconds, this);
        return true;
    }

    @Override
    public List<Phase> getPhaseList() {
        return gamePhases == null ? List.of() : gamePhases.getPhases();
    }

    @Override
    public int getCurrentPhaseIndex() {
        return gamePhases == null ? 0 : gamePhases.getCurrentIndex();
    }

    @Override
    public long getGameStartMillis() {
        return gameStartMillis;
    }

    @Override
    public Collection<GamePlayer> getFinishedPlayers() {
        return finishedPlayers.values();
    }

    @Override
    public void endGameWithWinner(Team winner) {
        if (gameStatus != GameStatus.playing || winner == null) return;
        startEnding(winner);
    }

    @Override
    public boolean movePlayerToTeam(Player player, Team target) {
        if (gameStatus != GameStatus.playing || target == null || !target.isAlive()) return false;
        GamePlayer gp = players.get(player.getUniqueId());
        if (gp == null || gp.getTeam() == null || gp.getTeam() == target || !player.isOnline()
                || rejoin.waiting().contains(player.getUniqueId())) return false;
        boolean living = !spectatorsList.contains(player);
        gp.getTeam().removePlayer(player);
        target.addPlayer(player);
        gp.setTeam(target);
        if (living) {
            target.equip(player);
            if (target.getTeamUpgrades() != null) target.getTeamUpgrades().applyPlayerUpgrades(player);
        } else {
            target.registerArmor(player);
        }
        TeamSelectorManager.refreshTablists(this);
        updateTablist(player);
        checkWin();
        return true;
    }

    @Override
    public boolean eliminatePlayer(UUID id) {
        GamePlayer gp = players.get(id);
        if (gameStatus != GameStatus.playing || gp == null) return false;
        gp.cancelRespawnTask();
        rejoin.cancel(id);
        Player online = Bukkit.getPlayer(id);
        if (online != null && online.isOnline()) {
            GamePermissions.revoke(online);
            ApiEvents.spectate(this, online, PlayerSpectateEvent.Reason.ELIMINATED);
            addSpectator(online, true);
        }
        if (gp.getTeam() != null) gp.getTeam().removePlayer(gp.getPlayer());
        retire(id);
        checkWin();
        return true;
    }

    @Override
    public boolean respawnNow(Player player) {
        if (gameStatus != GameStatus.playing || !player.isOnline() || !spectatorsList.contains(player)) return false;
        GamePlayer gp = players.get(player.getUniqueId());
        if (gp == null || !gp.isRespawning()) return false;
        gp.cancelRespawnTask();
        sendTitle(player, Msg.RESPAWNED_TITLE, null, RenderContext::of, 0, 20, 0);
        respawnPlayer(player);
        return true;
    }

    @Override
    public boolean forfeitRejoinSlot(UUID id) {
        if (!rejoin.waiting().contains(id)) return false;
        rejoin.cancel(id);
        retire(id);
        Player online = Bukkit.getPlayer(id);
        if (online != null) NewBedwars.plugin.getMessages().send(online, Msg.REJOIN_TIME_OVER);
        return true;
    }

    @Override
    public void cancelStart() {
        abortCountdown();
        broadcast(Msg.NOT_ENOUGH_PLAYERS, viewer -> RenderContext.of(viewer).withText("arenaname", arenaName).withText("minplayers", Integer.toString(minPlayers)).withText("players", Integer.toString(players.size())));
    }

    private List<Player> audience() {
        Set<Player> audience = new LinkedHashSet<>();
        for (UUID uuid : players.keySet()) {
            Player player = Bukkit.getServer().getPlayer(uuid);
            if (player != null && !leaving.contains(uuid)) audience.add(player);
        }
        for (Player spectator : spectatorsList) {
            if (spectator != null && spectator.isOnline() && !leaving.contains(spectator.getUniqueId())) audience.add(spectator);
        }
        return new ArrayList<>(audience);
    }

    @Override
    public void broadcast(String message) {
        for (Player player : audience()) {
            deliver(player, message, RenderContext.of(player));
        }
    }

    @Override
    public void broadcast(MessageKey key, Function<Player, RenderContext> context) {
        for (Player player : audience()) {
            deliver(player, key.name(), context.apply(player));
        }
    }

    private void deliver(Player player, String key, RenderContext ctx) {
        NewBedwars.plugin.getMessages().send(player, key, ctx, text -> ApiEvents.arenaMessage(this, key, player, text));
    }

    private Component text(Player player, MessageKey key, Function<Player, RenderContext> context) {
        if (key == null) return Component.empty();
        return NewBedwars.plugin.getMessages().render(player, key, context.apply(player));
    }

    private static Title.Times times(int fadeIn, int stay, int fadeOut) {
        return Title.Times.times(Duration.ofMillis(fadeIn * 50L), Duration.ofMillis(stay * 50L), Duration.ofMillis(fadeOut * 50L));
    }

    private void sendTitle(Player player, MessageKey titleKey, MessageKey subtitleKey, Function<Player, RenderContext> replace,
                           int fadeIn, int stay, int fadeOut) {
        player.showTitle(Title.title(text(player, titleKey, replace), text(player, subtitleKey, replace),
                times(fadeIn, stay, fadeOut)));
    }

    private void broadcastTitleKeys(MessageKey titleKey, MessageKey subtitleKey, Function<Player, RenderContext> replace,
                                    int fadeIn, int stay, int fadeOut) {
        for (Player player : audience()) {
            Component title = text(player, titleKey, replace);
            if (titleKey != null) title = ApiEvents.arenaMessage(this, titleKey.name(), player, title);
            if (title == null) continue;
            player.showTitle(Title.title(title, text(player, subtitleKey, replace), times(fadeIn, stay, fadeOut)));
        }
    }

    @Override
    public void broadcastTitle(String title, String subtitle, Integer fadeIn, Integer stay, Integer fadeOut) {
        for (Player player : audience()) {
            player.showTitle(Title.title(TextParser.parse(title), TextParser.parse(subtitle), times(fadeIn, stay, fadeOut)));
        }
    }

    public World getArenaWorld() {
        return world;
    }

    public void enable() {
        DecoUtils.removeAllArmorStands(this);
        clearAutoDisabled();
        enabled = true;
        setup = Setup.READY;
        setStatus(GameStatus.waiting);
        discardBossBar();
        arenaBossBar = NewBedwars.plugin.getBossBarManager().createBossBar("WaitingBeforeStart", this);
    }

    public void disable() {
        if (gameStatus != GameStatus.waiting) return;
        List<UUID> playersList = new ArrayList<>(players.keySet());
        for (UUID p : playersList) {
            Player player = Bukkit.getServer().getPlayer(p);
            if (player == null) {
                continue;
            }
            leave(player, LeaveReason.KICKED);
            NewBedwars.plugin.getMessages().send(player, Msg.KICKED_FROM_ARENA);
        }
        discardBossBar();
        clearAutoDisabled();
        enabled = false;
        setup = Setup.NO_SETUP;
        setStatus(GameStatus.restarting);
        DecoUtils.summonAllArmorStands(this);
    }

    @Override
    public void setGamePhases(GamePhases gamePhases) {
        this.gamePhases = gamePhases != null ? new GamePhases(gamePhases) : null;
    }

    @Override
    public String getNextGamePhase() {
        if (gamePhases == null || gamePhases.getNextPhase() == null) return "";
        return gamePhases.getNextPhase().getName();
    }

    @Override
    public String getCurrentGamePhase() {
        if (gamePhases == null) return "";
        Phase p = gamePhases.getCurrentPhase();
        return p != null ? p.getName() : "";
    }

    @Override
    public void nextPhase() {
        if (gamePhases == null) return;
        Phase before = gamePhases.getCurrentPhase();
        gamePhases.nextPhase(this);
        firePhaseChange(before, false);
    }

    @Override
    public void advancePhase() {
        if (gameStatus != GameStatus.playing || gamePhases == null || gamePhases.isLastPhase()) return;
        Phase before = gamePhases.getCurrentPhase();
        before.cancel();
        PhaseActionRun.forcing(() -> gamePhases.nextPhase(this));
        firePhaseChange(before, true);
    }

    private void firePhaseChange(Phase before, boolean forced) {
        Phase after = gamePhases == null ? null : gamePhases.getCurrentPhase();
        if (after == null || after == before) return;
        ApiEvents.phaseChange(this, before == null ? null : before.getName(), after.getName(), forced);
    }

    @Override
    public int getPhaseTime() {
        return nextPhaseTime;
    }

    @Override
    public int getPhaseDuration() {
        Phase current = gamePhases == null ? null : gamePhases.getCurrentPhase();
        return current == null ? 0 : current.getInitialDuration();
    }

    @Override
    public void setPhaseTime(int time) {
        nextPhaseTime = time;
    }

    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public boolean canBeEnabled() {
        if (!inWorld(waitingPos1) || !inWorld(waitingPos2) || !inWorld(waitingSpawn)) return false;
        if (teams.size() <= 1 || generators.isEmpty() || gamerules == null || quickVoidY == null) return false;
        for (Team team : teams.values()) {
            if (!teamReady(team)) return false;
        }
        return true;
    }

    private boolean inWorld(Location location) {
        return location != null && world.equals(location.getWorld());
    }

    private boolean teamReady(Team team) {
        return inWorld(team.getTeamSpawn())
                && team.getTeamBed() != null && inWorld(team.getTeamBed().getLocation())
                && team.getTeamShop() != null && inWorld(team.getTeamShop().getLocation())
                && team.getTeamUpgrades() != null && inWorld(team.getTeamUpgrades().getLocation())
                && team.getGenerator() != null && inWorld(team.getGenerator().getLocation())
                && team.isBuildProtAreaPosSet() && team.isBasePosSet();
    }

    @Override
    public GameStatus status() {
        return gameStatus;
    }

    @Override
    public int getMinPlayers() {
        return minPlayers;
    }

    @Override
    public void setMinPlayers(int min) {
        minPlayers = min;
    }

    @Override
    public int getMaxInTeam() {
        return maxInTeam;
    }

    @Override
    public void setMaxInTeam(int max) {
        maxInTeam = max;
    }

    @Override
    public Gamerules getGamerules() {
        return gamerules;
    }

    @Override
    public void setGamerules(Gamerules gamerules) {
        this.gamerules = gamerules;
    }

    public Map<String, Team> getTeams() {
        return Collections.unmodifiableMap(teams);
    }

    @Override
    public boolean removeTeam(String name) {
        return teams.remove(name) != null;
    }

    @Override
    public List<TeamShop> getTeamShops() {
        ArrayList<TeamShop> teamShops = new ArrayList<>();
        for (Team team : teams.values()) {
            if (team.getTeamShop() != null) {
                teamShops.add(team.getTeamShop());
            }
        }
        return teamShops;
    }

    @Override
    public List<TeamUpgrades> getTeamUpgrades() {
        ArrayList<TeamUpgrades> teamUpgrades = new ArrayList<>();
        for (Team team : teams.values()) {
            if (team.getTeamUpgrades() != null) {
                teamUpgrades.add(team.getTeamUpgrades());
            }
        }
        return teamUpgrades;
    }

    public List<Generator> getGenerators() {
        return Collections.unmodifiableList(generators);
    }

    @Override
    public Generator removeGenerator(int index) {
        if (index < 0 || index >= generators.size()) return null;
        return generators.remove(index);
    }

    public GeneratorLeveling getGeneratorsLeveling() {
        return generatorsLeveling;
    }

    @Override
    public void setGeneratorsLeveling(GeneratorLeveling generatorLeveling) {
        if (generatorsLeveling == generatorLeveling) return;
        generatorsLeveling = generatorLeveling;
        if (gameStatus == GameStatus.playing || gameStatus == GameStatus.ending) return;
        for (Generator generator : generators) generator.stop();
        for (Team team : teams.values()) {
            if (team.getGenerator() != null) team.getGenerator().stop();
        }
    }

    @Override
    public void addGenerator(Generator generator) {
        generators.add(generator);
    }

    @Override
    public ArrayList<Player> getSpectators() {
        return spectatorsList;
    }

    @Override
    public void addSpectator(Player player, boolean canExit) {
        addSpectatorInternal(player, canExit);
    }

    @Override
    public boolean joinAsSpectator(Player player) {
        if (gameStatus != GameStatus.playing && gameStatus != GameStatus.ending) return false;
        if (gamerules == null || !gamerules.AllowSpectators) return false;
        if (spectatorsList.contains(player)) return false;
        if (players.containsKey(player.getUniqueId())) return false;
        if (playsInOtherArena(player)) return false;
        if (!ApiEvents.spectate(this, player, PlayerSpectateEvent.Reason.JOIN_AS_SPECTATOR)) return false;
        leaveOtherSpectating(player);
        forfeitOtherRejoins(player);
        addSpectatorInternal(player, true);
        updateTablist(player);
        addToBossBar(player);
        showScoreboard(ScoreboardManager.IN_GAME, player);
        MapVoteManager.spectatorJoined(this, player);
        return true;
    }

    public void createTeam(String name, TeamColorId color) {
        Team team = new Team(color, name, this);
        teams.put(name, team);
    }

    public Team getTeam(String name) {
        return teams.get(name);
    }

    public Team getTeam(Player player) {
        for (Team team : teams.values()) {
            if (team.getPlayers().contains(player)) {
                return team;
            }
        }
        return null;
    }

    public Team getTeamByBed(Location bed) {
        for (Team team : teams.values()) {
            if (team.getTeamBed() == null) continue;
            Location bedLocation = team.getTeamBed().getLocation();
            if (Math.abs(bedLocation.getBlockX() - bed.getBlockX()) <= 2
                    && Math.abs(bedLocation.getBlockY() - bed.getBlockY()) <= 2
                    && Math.abs(bedLocation.getBlockZ() - bed.getBlockZ()) <= 2) {
                return team;
            }
        }
        return null;
    }

    public void changeSetup(Setup setup) {
        clearAutoDisabled();
        this.setup = setup;
    }

    public Setup getSetupMode() {
        return setup;
    }

    public ArrayList<UUID> getPlayersOnSetup() {
        return onSetupList;
    }

    public String getArenaName() {
        return arenaName;
    }

    @Override
    public String getResourcePackUrl() { return resourcePackUrl; }

    @Override
    public void setResourcePackUrl(String url) {
        boolean changed = !Objects.equals(this.resourcePackUrl, url);
        this.resourcePackUrl = url;
        if (changed) refreshResourcePack();
    }

    @Override
    public String getResourcePackHash() { return resourcePackHash; }

    @Override
    public void setResourcePackHash(String hash) {
        boolean changed = !Objects.equals(this.resourcePackHash, hash);
        this.resourcePackHash = hash;
        if (changed) refreshResourcePack();
    }

    @Override
    public String getShopGuiId() { return shopGuiId; }
    @Override
    public void setShopGuiId(String id) { this.shopGuiId = id; }
    @Override
    public String getUpgradeGuiId() { return upgradeGuiId; }
    @Override
    public void setUpgradeGuiId(String id) { this.upgradeGuiId = id; }
    @Override
    public String getTablistId() { return tablistId; }
    @Override
    public void setTablistId(String id) { this.tablistId = id; }
    @Override
    public Map<String, String> getScoreboardIds() { return scoreboardIds; }
    @Override
    public void setScoreboardIds(Map<String, String> ids) { this.scoreboardIds = ids == null ? Map.of() : Map.copyOf(ids); }

    public void setWaitingPos1(Location waitingPos1) {
        this.waitingPos1 = waitingPos1;
    }

    public void setWaitingPos2(Location waitingPos2) {
        this.waitingPos2 = waitingPos2;
    }

    public void setWaitingSpawn(Location waitingSpawn) {
        this.waitingSpawn = waitingSpawn;
        world.setSpawnLocation(waitingSpawn);
    }

    public void setWaitingTime(int time) {
        waitingTime = time;
    }

    @Override
    public void setQuickVoidY(int y) {
        this.quickVoidY = y;
    }

    @Override
    public void clearQuickVoidY() {
        this.quickVoidY = null;
    }

    @Override
    public Integer getQuickVoidY() {
        return quickVoidY;
    }

    @Override
    public boolean isInTeamBase(Location loc) {
        for (Team team : teams.values()) {
            if (team.isInBuildProtArea(loc)) return true;
        }
        return false;
    }

    @Override
    public boolean isNearIslandGenerator(Location loc) {
        for (Generator generator : generators) {
            if (generator.getType() == GeneratorType.BASIC) continue;
            Location gLoc = generator.getLocation();
            if (gLoc.getWorld() != loc.getWorld()) continue;
            if (Math.abs(gLoc.getBlockX() - loc.getBlockX()) <= 2
                    && Math.abs(gLoc.getBlockY() - loc.getBlockY()) <= 2
                    && Math.abs(gLoc.getBlockZ() - loc.getBlockZ()) <= 2) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void setRespawnTime(int time) {
        respawnTime = time;
    }

    @Override
    public Location getWaitingSpawn() {
        return waitingSpawn;
    }

    @Override
    public int getWaitingTime() {
        return waitingTime;
    }

    @Override
    public Location getWaitingPos1() {
        return waitingPos1;
    }

    @Override
    public Location getWaitingPos2() {
        return waitingPos2;
    }

    @Override
    public void bedDestruction() {
        List<Team> destroyed = new ArrayList<>();
        for (Team team : teams.values()) {
            if (team.getTeamBed() != null && team.getTeamBed().isAlive()) {
                destroyed.add(team);
                team.getTeamBed().destroy();
                clearBedBlocks(team.getTeamBed().getLocation());
            }
        }
        broadcast(Msg.BEDS_DESTROYED);
        broadcastTitleKeys(Msg.BEDS_DESTROYED_TITLE, Msg.BEDS_DESTROYED_SUBTITLE, RenderContext::of, 10, 60, 20);
        if (!destroyed.isEmpty()) ApiEvents.bedsDestroyed(this, destroyed);
    }

    private static void clearBedBlocks(Location loc) {
        if (loc == null || loc.getWorld() == null) return;
        loc.getBlock().setType(Material.AIR, false);
        for (BlockFace face : new BlockFace[]{BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST}) {
            Block relative = loc.getBlock().getRelative(face);
            if (TeamColor.kindOf(relative.getType()) == TeamColor.Kind.BED) {
                relative.setType(Material.AIR, false);
            }
        }
    }

    @Override
    public boolean destroyBed(Team team) {
        if (gameStatus != GameStatus.playing || team == null || team.getTeamBed() == null || !team.getTeamBed().isAlive()) {
            return false;
        }
        if (!ApiEvents.bedBreak(this, team, null)) return false;
        if (!team.getTeamBed().isAlive()) return false;
        team.getTeamBed().destroy();
        clearBedBlocks(team.getTeamBed().getLocation());
        broadcast(Msg.BED_DESTROYED_NO_BREAKER, viewer -> RenderContext.of(viewer).with("team", team.coloredName()));
        for (Player member : new ArrayList<>(team.getPlayers())) {
            sendTitle(member, Msg.BED_DESTROYED_TITLE, Msg.BED_DESTROYED_SUBTITLE, RenderContext::of, 10, 40, 10);
        }
        return true;
    }

    @Override
    public boolean eliminateTeam(Team team) {
        if (gameStatus != GameStatus.playing || team == null || !team.isAlive()) return false;
        if (team.getTeamBed() != null && team.getTeamBed().isAlive()) {
            team.getTeamBed().destroy();
            clearBedBlocks(team.getTeamBed().getLocation());
        }
        for (Player member : new ArrayList<>(team.getPlayers())) {
            GamePlayer gp = players.get(member.getUniqueId());
            if (gp != null) gp.cancelRespawnTask();
            GamePermissions.revoke(member);
            if (member.isOnline()) {
                ApiEvents.spectate(this, member, PlayerSpectateEvent.Reason.ELIMINATED);
                addSpectator(member, true);
            }
            team.removePlayer(member);
            retire(member.getUniqueId());
        }
        team.eliminate();
        TeamSelectorManager.refreshTablists(this);
        broadcast(Msg.TEAM_ELIMINATED_BROADCAST, viewer -> RenderContext.of(viewer).with("team", team.coloredName()));
        checkWin();
        return true;
    }

    @Override
    public void abortGame(GameEndEvent.Reason reason) {
        if (gameStatus != GameStatus.playing || endAnnounced) return;
        endAnnounced = true;
        ApiEvents.gameEnd(this, null, reason, List.of());
    }

    @Override
    public void endGameByAdmin() {
        if (gameStatus != GameStatus.playing) return;
        endReason = GameEndEvent.Reason.FORCE_STOP;
        endGame("DRAW");
    }

    @Override
    public boolean isStatsRecorded() {
        return statsRecorded;
    }

    @Override
    public void setStatsRecorded(Plugin owner, boolean recorded) {
        statsRecorded = recorded;
        statsOptOutOwner = recorded ? null : owner;
        if (!recorded) {
            NewBedwars.plugin.getLogger().info("Arena " + arenaName + ": " + (owner == null ? "an addon" : owner.getName())
                    + " turned off saving the stats of this game");
        }
    }

    @Override
    public void releaseStatsOptOut(Plugin owner) {
        if (!statsRecorded && statsOptOutOwner == owner) {
            statsRecorded = true;
            statsOptOutOwner = null;
        }
    }

    @Override
    public void endGame(String criteria) {
        if (gameStatus != GameStatus.playing) return;
        Team winner = null;
        if ("MOST_KILLS".equalsIgnoreCase(criteria)) {
            winner = mostKillsWinner();
            if (winner != null && endReason == null) endReason = GameEndEvent.Reason.MOST_KILLS;
        } else if (!"DRAW".equalsIgnoreCase(criteria)) {
            NewBedwars.plugin.getLogger().warning("Arena " + arenaName + ": unknown game end '" + criteria
                    + "' (use DRAW or MOST_KILLS); the game ends as a draw");
        }
        if (winner == null) {
            broadcast(Msg.GAME_DRAW);
            broadcastTitleKeys(Msg.DRAW_TITLE, Msg.DRAW_SUBTITLE, RenderContext::of, 10, 60, 20);
        }
        startEnding(winner);
    }

    private Team mostKillsWinner() {
        Map<Team, Integer> kills = new HashMap<>();
        Map<UUID, GamePlayer> everyone = new LinkedHashMap<>(finishedPlayers);
        everyone.putAll(players);
        for (GamePlayer gp : everyone.values()) {
            if (gp.getTeam() != null) kills.merge(gp.getTeam(), gp.getKills(), Integer::sum);
        }
        Team best = null;
        int most = -1;
        boolean tie = false;
        for (Team team : teams.values()) {
            if (!team.isAlive()) continue;
            int value = kills.getOrDefault(team, 0);
            if (value > most) {
                most = value;
                best = team;
                tie = false;
            } else if (value == most) {
                tie = true;
            }
        }
        return tie ? null : best;
    }

    @Override
    public void enderDragonEnd() {
        dragons.removeAll();
    }

    @Override
    public void enderDragonStart() {
        if (dragons.spawn()) {
            broadcast(Msg.ENDER_DRAGON_SPAWNED);
        }
    }

    @Override
    public void disableRegeneration() {
        CompatRule.NATURAL_REGENERATION.set(world, false);
        broadcast(Msg.REGENERATION_DISABLED);
    }

    @Override
    public void disableTeamsForge() {
        for (Team team : teams.values()) {
            Generator gen = team.getGenerator();
            if (gen != null) {
                gen.stop();
            }
        }
        broadcast(Msg.FORGE_DISABLED);
    }

    @Override
    public void addPlacedBlock(Location loc) {
        blocks.addPlaced(loc);
    }

    @Override
    public void removePlacedBlock(Location loc) {
        blocks.removePlaced(loc);
        blocks.removeBlastProtected(loc);
    }

    @Override
    public boolean isPlacedBlock(Location loc) {
        return blocks.isPlaced(loc);
    }

    @Override
    public void clearPlacedBlocks() {
        blocks.clear();
    }

    @Override
    public void addBlastProtBlock(Location loc) {
        blocks.addBlastProtected(loc);
    }

    @Override
    public boolean isBlastProtBlock(Location loc) {
        return blocks.isBlastProtected(loc);
    }

    @Override
    public void removeBlastProtBlock(Location loc) {
        blocks.removeBlastProtected(loc);
    }

    private void sendResourcePack(Player player) {
        if (resourcePackUrl == null || resourcePackUrl.isEmpty()) return;

        if (playersWithResourcePack.contains(player.getUniqueId())) return;

        if (resourcePackHash != null && !resourcePackHash.isEmpty()) {
            player.setResourcePack(resourcePackUrl, resourcePackHash);
        } else {
            player.setResourcePack(UUID.nameUUIDFromBytes(resourcePackUrl.getBytes(StandardCharsets.UTF_8)), resourcePackUrl, (byte[]) null, (Component) null, false);
        }

        playersWithResourcePack.add(player.getUniqueId());
    }

    private void refreshResourcePack() {
        playersWithResourcePack.clear();
        resendResourcePackToAll();
    }

    private void resendResourcePackToAll() {
        if (resourcePackUrl == null || resourcePackUrl.isEmpty()) return;

        for (UUID uuid : players.keySet()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null && p.isOnline()) {
                sendResourcePack(p);
            }
        }
    }

    private void startTntParticleTask() {
        if (!Properties.TntParticlesEnabled) return;
        tntParticleTask = new BukkitRunnable() {
            @Override
            public void run() {
                for (UUID uuid : players.keySet()) {
                    Player p = Bukkit.getPlayer(uuid);
                    if (p == null || spectatorsList.contains(p)) continue;
                    if (p.getInventory().contains(Material.TNT)) {
                        VersionCompat.spawnDust(world, p.getLocation().add(0, 2.2, 0), 6, 0.3, 0.2, 0.3, Color.RED, 1.2f);
                    }
                }
            }
        }.runTaskTimer(NewBedwars.plugin, 0L, 5L);
    }

    @Override
    public String toJson() {
        return ArenaSerializer.toJson(this);
    }

    String getWorldName() {
        return worldName;
    }

    @Override
    public int getRespawnTime() {
        return respawnTime;
    }

    GamePhases getGamePhases() {
        return gamePhases;
    }

    String getUnresolvedGamePhasesId() {
        return unresolvedGamePhasesId;
    }

    String getUnresolvedGeneratorsLevelingId() {
        return unresolvedGeneratorsLevelingId;
    }

    @Override
    public String getGamePhasesId() {
        return gamePhases != null ? gamePhases.getID() : unresolvedGamePhasesId;
    }

    @Override
    public String getGeneratorsLevelingId() {
        return generatorsLeveling != null ? generatorsLeveling.getId() : unresolvedGeneratorsLevelingId;
    }

    private void checkIfCanStart() {
        if (gameStatus == GameStatus.waiting && players.size() >= minPlayers && !hasEnoughTeams()) {
            broadcast(Msg.WAITING_FOR_OTHER_TEAMS);
            return;
        }
        if (players.size() < minPlayers || gameStatus != GameStatus.waiting) {
            return;
        }
        if (vetoStart(false, GameStartingEvent.Stage.COUNTDOWN)) return;
        starting();
    }

    private void starting() {
        setStatus(GameStatus.starting);
        nextPhaseTime = waitingTime;
        if (countdownTimer != null) countdownTimer.cancel();
        countdownTimer = new CountdownTimer(players.keySet(), waitingTime, this);
        countdownTimer.start();
    }

    private boolean splitPartiesToStart() {
        return gamerules.SplitPartiesToStart == null || gamerules.SplitPartiesToStart;
    }

    private List<List<Player>> buildGroups(boolean keepParties) {
        List<List<Player>> groups = new ArrayList<>();
        Set<UUID> grouped = new HashSet<>();
        for (UUID id : players.keySet()) {
            if (grouped.contains(id)) continue;
            Player player = Bukkit.getPlayer(id);
            if (player == null) continue;
            List<Player> group = new ArrayList<>();
            group.add(player);
            grouped.add(id);
            if (keepParties) {
                Party party = PartyLookup.of(player);
                if (party != null) {
                    for (UUID memberId : party.getMembers()) {
                        Player member = Bukkit.getPlayer(memberId);
                        if (member != null && players.containsKey(memberId) && grouped.add(memberId)) {
                            group.add(member);
                        }
                    }
                }
            }
            groups.add(group);
        }
        return groups;
    }

    private List<List<Player>> computeAssignment(boolean keepParties) {
        List<Team> teamList = new ArrayList<>(teams.values());
        List<List<Player>> prefilled = new ArrayList<>();
        for (int i = 0; i < teamList.size(); i++) prefilled.add(new ArrayList<>());
        Set<UUID> placed = new HashSet<>();
        if (teamSelectionEnabled()) {
            for (Map.Entry<UUID, String> pick : teamPicks.all().entrySet()) {
                Player picker = Bukkit.getPlayer(pick.getKey());
                if (picker == null || !players.containsKey(pick.getKey())) continue;
                int index = teamList.indexOf(teams.get(pick.getValue()));
                if (index < 0) continue;
                List<Player> group = new ArrayList<>();
                for (Player member : pickGroup(picker)) {
                    if (!placed.contains(member.getUniqueId())) group.add(member);
                }
                if (group.isEmpty() || prefilled.get(index).size() + group.size() > maxInTeam) continue;
                prefilled.get(index).addAll(group);
                for (Player member : group) placed.add(member.getUniqueId());
            }
        }
        List<List<Player>> groups = new ArrayList<>();
        for (List<Player> group : buildGroups(keepParties)) {
            List<Player> rest = new ArrayList<>();
            for (Player member : group) {
                if (!placed.contains(member.getUniqueId())) rest.add(member);
            }
            if (!rest.isEmpty()) groups.add(rest);
        }
        return TeamAssigner.assign(groups, teamList.size(), maxInTeam,
                gamerules.RandomTeams, ThreadLocalRandom.current(), prefilled);
    }

    private boolean teamSelectionEnabled() {
        return Boolean.TRUE.equals(gamerules.TeamSelection);
    }

    private boolean partyLeaderPicks() {
        return Boolean.TRUE.equals(gamerules.AllowParties) && !Boolean.FALSE.equals(gamerules.TeamSelectionPartyLeader);
    }

    @Override
    public TeamPicks getTeamPicks() {
        return teamPicks;
    }

    @Override
    public List<Player> pickGroup(Player picker) {
        List<Player> group = new ArrayList<>();
        if (!players.containsKey(picker.getUniqueId())) return group;
        if (!partyLeaderPicks()) {
            group.add(picker);
            return group;
        }
        Party party = PartyLookup.of(picker);
        if (party == null) {
            group.add(picker);
            return group;
        }
        if (!party.isAdmin(picker.getUniqueId())) return group;
        group.add(picker);
        for (UUID memberId : party.getMembers()) {
            if (memberId.equals(picker.getUniqueId()) || !players.containsKey(memberId)) continue;
            Player member = Bukkit.getPlayer(memberId);
            if (member != null) group.add(member);
        }
        return group;
    }

    @Override
    public void onTeamPicksChanged() {
        if (gameStatus == GameStatus.starting && !hasEnoughTeams()) {
            if (countdownTimer != null) countdownTimer.cancel();
            setStatus(GameStatus.waiting);
            broadcast(Msg.START_CANCELED);
            broadcast(Msg.WAITING_FOR_OTHER_TEAMS);
            return;
        }
        checkIfCanStart();
    }

    private static int nonEmptyTeams(List<List<Player>> assignment) {
        int count = 0;
        for (List<Player> team : assignment) if (!team.isEmpty()) count++;
        return count;
    }

    private boolean hasEnoughTeams() {
        boolean keepParties = gamerules.AllowParties;
        if (nonEmptyTeams(computeAssignment(keepParties)) >= 2) return true;
        return keepParties && splitPartiesToStart() && nonEmptyTeams(computeAssignment(false)) >= 2;
    }

    private void assignTeams() {
        boolean keepParties = gamerules.AllowParties;
        List<List<Player>> assignment = computeAssignment(keepParties);
        if (keepParties && nonEmptyTeams(assignment) < 2 && splitPartiesToStart()) {
            assignment = computeAssignment(false);
        }
        List<Team> teamList = new ArrayList<>(teams.values());
        for (int i = 0; i < teamList.size(); i++) {
            for (Player player : assignment.get(i)) {
                teamList.get(i).addPlayer(player);
                players.get(player.getUniqueId()).setTeam(teamList.get(i));
            }
        }
        notifyDroppedPicks();
        TeamSelectorManager.refreshTablists(this);
    }

    private void notifyDroppedPicks() {
        if (!teamSelectionEnabled()) return;
        for (Map.Entry<UUID, String> pick : teamPicks.all().entrySet()) {
            GamePlayer gp = players.get(pick.getKey());
            Player picker = Bukkit.getPlayer(pick.getKey());
            Team wanted = teams.get(pick.getValue());
            if (gp == null || picker == null || wanted == null) continue;
            if (wanted.equals(gp.getTeam())) continue;
            NewBedwars.plugin.getMessages().send(picker, Msg.TEAM_PICK_NOT_KEPT, RenderContext.of(picker).with("team", wanted.coloredName()));
        }
    }

    private void updateScoreboards() {
        for (NScoreboard scoreboard : scoreboards.values()) {
            scoreboard.kill();
        }
        for (UUID player : players.keySet()) {
            Player p = Bukkit.getPlayer(player);
            if (p == null) {
                continue;
            }
            showScoreboard(ScoreboardManager.IN_GAME, p);
        }
    }

    private void showScoreboard(String defaultTemplate, Player player) {
        String template = scoreboardManager.templateFor(defaultTemplate, this);
        scoreboardBases.put(player.getUniqueId(), template);
        String effective = scoreboardManager.effectiveTemplate(template, this, player);
        if (effective == null) return;
        NScoreboard scoreboard = scoreboardManager.createPlayerScoreboard(effective, this, player);
        if (scoreboard != null) {
            scoreboards.put(player.getUniqueId(), scoreboard);
        }
    }

    @Override
    public void refreshScoreboard(Player player) {
        String base = scoreboardBases.get(player.getUniqueId());
        if (base == null) return;
        NScoreboard old = scoreboards.get(player.getUniqueId());
        if (old != null && old.getName().equals(scoreboardManager.effectiveTemplate(base, this, player))) {
            old.refresh();
            return;
        }
        scoreboards.remove(player.getUniqueId());
        if (old != null) old.kill();
        showScoreboard(base, player);
    }

    @Override
    public String getCurrentScoreboardId(Player player) {
        NScoreboard shown = scoreboards.get(player.getUniqueId());
        return shown == null ? null : shown.getName();
    }

    @Override
    public void discardDisplay() {
        discardBossBar();
        for (NScoreboard scoreboard : new ArrayList<>(scoreboards.values())) {
            scoreboard.kill();
        }
        scoreboards.clear();
        scoreboardBases.clear();
    }

    private void discardBossBar() {
        if (arenaBossBar != null) {
            NewBedwars.plugin.getBossBarManager().removeBossBar(arenaBossBar);
            arenaBossBar = null;
        }
    }

    private void addToBossBar(Player player) {
        if (arenaBossBar == null && (gameStatus == GameStatus.waiting || gameStatus == GameStatus.starting)) {
            arenaBossBar = NewBedwars.plugin.getBossBarManager().createBossBar("WaitingBeforeStart", this);
        }
        if (arenaBossBar != null) {
            arenaBossBar.addPlayer(player);
        }
    }

    private void updateBossBars() {
        List<Player> online = new ArrayList<>();
        for (UUID id : players.keySet()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) online.add(p);
        }
        switchBossBar("GameInProgress", online);
    }

    private void switchBossBar(String template, List<Player> viewers) {
        discardBossBar();
        arenaBossBar = NewBedwars.plugin.getBossBarManager().createBossBar(template, this);
        if (arenaBossBar != null) {
            arenaBossBar.setVisible(true);
            for (Player viewer : viewers) {
                arenaBossBar.addPlayer(viewer);
            }
        }
    }

    private void addSpectatorInternal(Player player, boolean canExit) {
        if (!spectatorsList.contains(player)) spectatorsList.add(player);
        if (player.isDead()) {
            Bukkit.getScheduler().runTask(NewBedwars.plugin, () -> {
                if (!player.isOnline() || !spectatorsList.contains(player)) return;
                if (player.isDead()) player.spigot().respawn();
                player.teleport(waitingSpawn);
                player.setAllowFlight(true);
                player.setFlying(true);
            });
        }
        PlayerStateResetter.reset(player, GameMode.ADVENTURE);
        player.setFallDistance(0f);
        player.setVelocity(new Vector(0, 0, 0));
        player.setInvulnerable(true);
        player.teleport(waitingSpawn);
        player.setAllowFlight(true);
        player.setFlying(true);
        Bukkit.getScheduler().runTaskLater(NewBedwars.plugin, () -> {
            if (spectatorsList.contains(player) && player.isOnline()) {
                player.setAllowFlight(true);
                player.setFlying(true);
            }
        }, 1L);
        if (canExit) {
            player.getInventory().setItem(8, NewBedwars.plugin.getGuiManager().getLeaveItem(player));
        }
        player.getInventory().setItem(0, NewBedwars.plugin.getGuiManager().getSpectatorItem(player));
        player.getInventory().setItem(4, NewBedwars.plugin.getGuiManager().getSpectatorEffectsItem(player));
        sendResourcePack(player);
        TeamSelectorManager.refreshTablists(this);
        for (UUID p : players.keySet()) {
            Player pl = Bukkit.getServer().getPlayer(p);
            if (pl == null) {
                continue;
            }
            if (spectatorsList.contains(pl)) {
                continue;
            }
            pl.hidePlayer(NewBedwars.plugin, player);
        }
    }

    private void respawnPlayer(Player player) {
        if (!spectatorsList.contains(player)) {
            throw new IllegalArgumentException("Player is not spectator");
        }
        Team team = getTeam(player);
        if (team == null) {
            throw new IllegalArgumentException("Player is not in team");
        }
        spectatorsList.remove(player);
        player.setFallDistance(0f);
        player.teleport(team.getTeamSpawn());
        PlayerStateResetter.reset(player, GameMode.SURVIVAL);
        ArmorContents armorContents = team.getArmorContents(player);
        if (armorContents != null) {
            if (!gamerules.MakeSwordsPermanent) {
                armorContents.resetSword();
            }
            if (!gamerules.MakeToolsPermanent) {
                armorContents.resetTools();
            }
            armorContents.loadPlayerArmorContents(player);
        }
        GamePlayer respawning = players.get(player.getUniqueId());
        if (respawning != null) {
            for (ItemStack kept : respawning.takeKeptResources()) ArmorContents.giveOrDrop(player, kept);
        }
        player.setInvulnerable(false);
        PlayerStateResetter.clearEffects(player);
        if (team.getTeamUpgrades() != null) team.getTeamUpgrades().applyPlayerUpgrades(player);
        for (UUID p : players.keySet()) {
            Player pl = Bukkit.getServer().getPlayer(p);
            if (pl == null) {
                continue;
            }
            pl.showPlayer(NewBedwars.plugin, player);
        }
        for (Player spectator : spectatorsList) {
            if (!spectator.equals(player)) player.hidePlayer(NewBedwars.plugin, spectator);
        }
        ApiEvents.respawn(this, player, team);
    }

    private void dropRejoinOfDeadTeams() {
        for (UUID id : rejoin.waiting()) {
            GamePlayer gp = players.get(id);
            if (gp == null || (gp.getTeam() != null && !gp.getTeam().isAlive())) {
                rejoin.cancel(id);
                retire(id);
            }
        }
    }

    private void reportEliminations() {
        for (Team team : teams.values()) {
            if (!team.isAlive() && eliminatedTeams.add(team.getName())) {
                if (team.getGenerator() != null) team.getGenerator().stop();
                ApiEvents.teamEliminated(this, team);
            }
        }
    }

    private boolean checkWin() {
        if (gameStatus != GameStatus.playing) return false;
        reportEliminations();
        dropRejoinOfDeadTeams();
        int alive = teamsAlive();
        if (alive == 1) {
            for (Team team : teams.values()) {
                if (team.isAlive()) {
                    startEnding(team);
                    return true;
                }
            }
        } else if (alive == 0) {

            startEnding(null);
            return true;
        }
        return false;
    }

    private int teamsAlive() {
        int alive = 0;
        for (Team team : teams.values()) {
            if (team.isAlive()) {
                alive++;
            }
        }
        return alive;
    }

    private void sendWinMessage(Team team) {
        broadcast(Msg.GAME_ENDED, viewer -> RenderContext.of(viewer).with("team", team.coloredName()));
        broadcastTitleKeys(Msg.GAME_ENDED_TITLE, Msg.GAME_ENDED_SUBTITLE, viewer -> RenderContext.of(viewer).with("team", team.coloredName()), 10, 40, 10);
        FireworkEffect effect = FireworkEffect.builder()
                .withColor(TeamColor.firework(team.getColor()))
                .withFade(Color.YELLOW)
                .with(FireworkEffect.Type.BALL_LARGE)
                .trail(true)
                .flicker(true)
                .build();
        for (Player player : team.getPlayers()) {
            Firework fw = world.spawn(player.getLocation(), Firework.class);
            FireworkMeta meta = fw.getFireworkMeta();
            meta.addEffect(effect);
            meta.setPower(1);
            fw.setFireworkMeta(meta);
        }
    }

    void persistStats(Team winner) {
        if (!statsRecorded) return;
        PlayerManager pm = NewBedwars.plugin.getPlayerManager();
        Map<UUID, GamePlayer> everyone = new LinkedHashMap<>(finishedPlayers);
        everyone.putAll(players);
        long now = System.currentTimeMillis();
        for (GamePlayer gp : everyone.values()) {
            UUID id = gp.getPlayer().getUniqueId();
            boolean won = winner != null && gp.getTeam() == winner && !forfeited.contains(id);
            long until = gp.getLeftAt() > 0 ? gp.getLeftAt() : now;
            long played = gameStartMillis > 0 ? Math.max(0, (until - gameStartMillis) / 1000) : 0;
            PlayerStats delta = PlayerStats.game(gp.getKills(), gp.getDeaths(), gp.getFinalKills(), gp.getBedsBroken(),
                    won, played, now);
            pm.addGameResult(id, gp.getPlayer().getName(), delta);
            NewBedwars.plugin.getDataManager().recordGameResult(id, gp.getPlayer().getName(), delta);
        }
        NewBedwars.plugin.getDataManager().savePlayerStats();
    }

    void watchEnding() {
        for (UUID uuid : new ArrayList<>(players.keySet())) {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null) {
                players.remove(uuid);
            } else if (p.getWorld() == world) {
                if (spectatorsList.contains(p)) {
                    p.getInventory().setItem(8, NewBedwars.plugin.getGuiManager().getLeaveItem(p));
                } else {
                    ApiEvents.spectate(this, p, PlayerSpectateEvent.Reason.GAME_END);
                    addSpectatorInternal(p, true);
                }
            }
        }
    }

    private List<UUID> winnerIds(Team winner) {
        if (winner == null) return List.of();
        Map<UUID, GamePlayer> everyone = new LinkedHashMap<>(finishedPlayers);
        everyone.putAll(players);
        List<UUID> ids = new ArrayList<>();
        for (Map.Entry<UUID, GamePlayer> e : everyone.entrySet()) {
            if (e.getValue().getTeam() == winner && !forfeited.contains(e.getKey())) ids.add(e.getKey());
        }
        return ids;
    }

    void startEnding(Team winner) {
        if (gameStatus != GameStatus.playing) return;
        GameEndEvent.Reason reason = endReason != null ? endReason
                : winner != null ? GameEndEvent.Reason.WIN : GameEndEvent.Reason.DRAW;
        endReason = null;
        List<UUID> winners = winnerIds(winner);
        persistStats(winner);
        gameEndMillis = System.currentTimeMillis();
        setStatus(GameStatus.ending);
        GamePermissions.revokeArena(arenaName);
        if (!endAnnounced) {
            endAnnounced = true;
            ApiEvents.gameEnd(this, winner, reason, winners);
        }
        runEnding(winner);
    }

    void runEnding(Team winner) {
        if (gamePhases != null && gamePhases.getCurrentPhase() != null) {
            gamePhases.getCurrentPhase().cancel();
        }

        for (GamePlayer gp : players.values()) {
            if (gp != null) gp.cancelRespawnTask();
        }

        IronGolemLogic.cleanupAllForArena(arenaName);
        SilverfishLogic.cleanupAllForArena(this);

        for (Generator generator : generators) generator.stop();
        for (Team team : teams.values()) {
            if (team.getGenerator() != null) team.getGenerator().stop();
        }
        world.getEntitiesByClass(Item.class).forEach(item -> item.remove());
        if (winner != null) {
            sendWinMessage(winner);
        } else {
            broadcast(Msg.GAME_ENDED_DRAW);
        }
        watchEnding();
        ArrayList<Player> allSpectators = new ArrayList<>(spectatorsList);
        for (Player p1 : allSpectators) {
            for (Player p2 : allSpectators) {
                if (p1 != p2 && p1.isOnline() && p2.isOnline()) {
                    p1.showPlayer(NewBedwars.plugin, p2);
                }
            }
        }
        for (NScoreboard sb : scoreboards.values()) sb.kill();
        scoreboards.clear();
        for (Player p : allSpectators) {
            if (p == null || !p.isOnline()) continue;
            showScoreboard(ScoreboardManager.ENDING, p);
        }

        switchBossBar("GameEnding", audience());
        MapVoteManager.gameEnded(this);
        endingTimer = new BukkitRunnable() {
            int timeLeft = Properties.AfterGameWatchTime;
            @Override
            public void run() {
                if (timeLeft <= 0) {
                    cancel();
                    Runnable moveToVotedArena = MapVoteManager.closeEndVote(Arena.this);
                    stop();
                    if (moveToVotedArena != null) moveToVotedArena.run();
                    return;
                }
                if (timeLeft <= 5) {
                    broadcastTitleKeys(Msg.ARENA_RESETTING_TITLE, null, viewer -> RenderContext.of(viewer).withText("time", Integer.toString(timeLeft)), 0, 25, 0);
                }
                timeLeft--;
            }
        }.runTaskTimer(NewBedwars.plugin, 0, 20);
    }
}
