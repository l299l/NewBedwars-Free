package com.l299l.newbedwars.config.data.sql;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.apiimpl.ApiEvents;
import com.l299l.newbedwars.player.AddonData;
import com.l299l.newbedwars.config.Languages;
import com.l299l.newbedwars.player.PlayerManager;
import com.l299l.newbedwars.player.PlayerProfile;
import com.l299l.newbedwars.player.PlayerStats;
import com.l299l.newbedwars.utils.MainThread;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.lang.reflect.Type;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.logging.Level;

public final class PlayerDataSql implements Listener {
    private static final Gson GSON = new Gson();
    private static final Type FAST_BUY = new TypeToken<Map<String, List<String>>>() {}.getType();

    static final Map<String, String> BOARDS = Map.of("wins", "wins", "kills", "kills", "beds", "beds_broken", "finalKills", "final_kills",
            "bestWinStreak", "best_win_streak", "playtime", "playtime_seconds");

    private final NewBedwars plugin;
    private final Database db;
    private final Set<UUID> loaded = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean addonFlushQueued = new AtomicBoolean();
    private volatile boolean schemaReady;
    private volatile boolean addonTableReady;
    private BukkitTask leaderboardTask;

    public PlayerDataSql(NewBedwars plugin) {
        this(plugin, Database.get(plugin.getLogger()));
    }

    PlayerDataSql(NewBedwars plugin, Database db) {
        this.plugin = plugin;
        this.db = db;
    }

    private PlayerManager pm() {
        return plugin.getPlayerManager();
    }

    public void load() {
        try {
            db.runNow(c -> {
                prepareSchema(c);
                List<String> indexProblems = PlayerSqlRepo.ensureLeaderboardIndexes(c);
                if (!indexProblems.isEmpty()) {
                    plugin.getLogger().warning("[MySQL] Could not add the leaderboard indexes (leaderboards still work, only slower): "
                            + String.join("; ", indexProblems));
                }
                if (!PlayerSqlRepo.isEmpty(c)) return;
                c.setAutoCommit(false);
                try {
                    fillEmptyTables(c);
                    c.commit();
                } catch (SQLException | RuntimeException e) {
                    c.rollback();
                    throw e;
                } finally {
                    c.setAutoCommit(true);
                }
            });
            plugin.getLogger().info("[MySQL] Player data and stats are stored in MySQL");
        } catch (SQLException | RuntimeException e) {
            plugin.getLogger().log(Level.SEVERE, "[MySQL] Could not prepare the database (nothing was moved or imported; it is tried again on the next start); player data and stats may not be saved", e);
        }
        PendingStatsSpill spill = spill();
        if (spill != null && spill.hasPending()) db.submit("Saving kept stats", c -> {
            prepareSchema(c);
            spill.replay(c);
        });
        pm().getAllStats().clear();
        pm().setDropOfflineGameResults(true);
        AddonData addons = pm().getAddonData();
        if (addons != null) {
            addons.clear();
            addons.onWrite(true, this::flushAddonData);
            flushAddonData();
        }
        for (Player p : Bukkit.getOnlinePlayers()) loadPlayer(p);
        refreshLeaderboards();
        leaderboardTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            refreshLeaderboards();
            flushAddonData();

            for (Player p : Bukkit.getOnlinePlayers()) refreshStats(p.getUniqueId(), p.getName());
        }, 20L * 60, 20L * 60);
    }

    private void fillEmptyTables(Connection c) throws SQLException {
        PlayerSqlRepo.LegacyRows legacy = PlayerSqlRepo.readLegacy(c);
        if (!legacy.players().isEmpty() || !legacy.stats().isEmpty()) {
            int moved = PlayerSqlRepo.migrateLegacy(c, legacy);
            plugin.getLogger().info("[MySQL] Moved " + legacy.players().size() + " players and the stats of " + moved
                    + " players to the UUID tables " + PlayerSqlRepo.PLAYERS + " and " + PlayerSqlRepo.STATS
                    + " (the old tables " + PlayerSqlRepo.LEGACY_PLAYERS + " and " + PlayerSqlRepo.LEGACY_STATS + " are kept)");
        } else if (!pm().getAllStats().isEmpty() || !pm().getPlayers().isEmpty()) {
            long now = System.currentTimeMillis();
            for (PlayerProfile p : pm().getPlayers().values()) PlayerSqlRepo.savePlayer(c, row(p), now);
            for (Map.Entry<UUID, PlayerStats> e : pm().getAllStats().entrySet()) {
                String name = pm().nameOf(e.getKey());
                PlayerSqlRepo.addStats(c, e.getKey(), name != null ? name : e.getKey().toString(), e.getValue());
            }
            importAddonData(c, now);
            plugin.getLogger().info("[MySQL] Imported " + pm().getPlayers().size() + " players and "
                    + pm().getAllStats().size() + " stats from the JSON files");
        }
    }

    public void stop() {
        if (leaderboardTask != null) leaderboardTask.cancel();
        leaderboardTask = null;
        flushAddonData();
        pm().setDropOfflineGameResults(false);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        loadPlayer(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        MainThread.run(plugin, () -> {
            if (Bukkit.getPlayer(id) != null) return;
            loaded.remove(id);
            pm().evict(id);
        });
    }

    void loadPlayer(Player player) {
        String name = player.getName();
        UUID id = player.getUniqueId();
        loaded.remove(id);
        loadAddonData(id);
        db.submit("Loading " + name, c -> {
            try {
                prepareSchema(c);
                PlayerSqlRepo.PlayerRow row = PlayerSqlRepo.loadPlayer(c, id);
                PlayerStats stats = PlayerSqlRepo.loadStats(c, id);
                MainThread.run(plugin, () -> apply(name, id, row, stats));
            } catch (SQLException | RuntimeException e) {
                plugin.getLogger().log(Level.SEVERE, "[MySQL] Could not load the data of " + name + "; it will not be saved until it loads (retrying in 30s)", e);
                MainThread.run(plugin, () -> scheduleRetry(id));
            }
        });
    }

    private void scheduleRetry(UUID id) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Player online = Bukkit.getPlayer(id);
            if (online != null && !loaded.contains(id)) loadPlayer(online);
        }, 20L * 30);
    }

    boolean isLoaded(UUID id) {
        return loaded.contains(id);
    }

    private void refreshStats(UUID id, String name) {
        db.submit("Reading the stats of " + name, c -> {
            PlayerStats stats = PlayerSqlRepo.loadStats(c, id);
            if (stats != null) MainThread.run(plugin, () -> applyStats(id, name, stats));
        });
    }

    void applyStats(UUID id, String name, PlayerStats stats) {
        if (Bukkit.getPlayer(id) == null) return;
        pm().addStats(id, name, stats);
    }

    void apply(String name, UUID id, PlayerSqlRepo.PlayerRow row, PlayerStats stats) {
        if (Bukkit.getPlayer(id) == null) return;
        loaded.add(id);
        pm().identify(id, name);
        pm().addStats(id, name, stats != null ? stats : PlayerStats.empty());
        PlayerProfile current = pm().getPlayer(id);
        if (row == null) {

            savePlayer(name);
            return;
        }
        String lang = parseLanguage(row.language());
        Map<String, List<String>> fastBuy = parseFastBuy(row.fastBuyJson());
        pm().addPlayer(new PlayerProfile(id, name, lang != null ? lang : current != null ? current.language() : Languages.ENGLISH,
                fastBuy != null ? fastBuy : current != null ? current.fastBuyPerCategory() : PlayerProfile.defaultFastBuy()));
        if (!name.equals(row.name())) savePlayer(name);
    }

    public void savePlayer(String name) {
        UUID id = pm().idOf(name);
        if (id == null || !loaded.contains(id)) return;
        PlayerProfile p = pm().getPlayer(id);
        if (p == null) return;
        PlayerSqlRepo.PlayerRow row = row(p);
        db.submit("Saving " + name, c -> PlayerSqlRepo.savePlayer(c, row, System.currentTimeMillis()));
    }

    public void saveOnlinePlayers() {
        for (Player p : Bukkit.getOnlinePlayers()) savePlayer(p.getName());
    }

    public void recordGame(UUID id, String name, PlayerStats delta) {
        PendingStatsSpill spill = spill();
        boolean report = ApiEvents.hasStatsListeners();
        db.submitRetrying("Saving the stats of " + name, c -> {
            prepareSchema(c);
            PlayerStats before = report ? before(c, id) : null;
            PlayerSqlRepo.addStats(c, id, name, delta);
            if (before != null) MainThread.run(plugin, () -> ApiEvents.statsChange(id, before, PlayerSqlRepo.stored(before.apply(delta))));
            if (spill != null && spill.hasPending()) spill.replay(c);
        }, spill == null ? null : () -> spill.append(id, name, delta));
    }

    private PlayerStats before(Connection c, UUID id) {
        try {
            PlayerStats stats = PlayerSqlRepo.loadStats(c, id);
            return stats != null ? stats : PlayerStats.empty();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.WARNING, "[MySQL] Could not read the stats of " + id + " before saving them", e);
            return null;
        }
    }

    public CompletableFuture<Boolean> changeStats(UUID id, String name, String column, long value) {
        CompletableFuture<Boolean> done = new CompletableFuture<>();
        db.submit("Changing the stats of " + id, c -> {
            try {
                prepareSchema(c);
                if (column != null && !PlayerSqlRepo.hasNewStatColumns() && PlayerSqlRepo.ADDED_STAT_COLUMNS.containsKey(column)) {
                    MainThread.run(plugin, () -> done.completeExceptionally(new SQLException("The column " + column + " is missing")));
                    return;
                }
                PlayerStats before = PlayerSqlRepo.loadStats(c, id);
                if (before == null && column == null) {
                    MainThread.run(plugin, () -> done.complete(false));
                    return;
                }
                String known = name;
                if (known == null) {
                    PlayerSqlRepo.PlayerRow row = PlayerSqlRepo.loadPlayer(c, id);
                    known = row == null ? "" : row.name();
                }
                if (column == null) {
                    PlayerSqlRepo.resetStats(c, id);
                } else {
                    if (before == null) PlayerSqlRepo.addStats(c, id, known, PlayerStats.empty());
                    PlayerSqlRepo.setStat(c, id, column, value);
                }
                PlayerStats old = before != null ? before : PlayerStats.empty();
                PlayerStats next = column == null ? PlayerStats.empty() : old.with(column, value);
                String cached = known.isEmpty() ? null : known;
                MainThread.run(plugin, () -> {
                    if (pm().getAllStats().containsKey(id)) pm().addStats(id, cached, next);
                    ApiEvents.statsChange(id, old, next);
                    refreshLeaderboards();
                    done.complete(true);
                });
            } catch (SQLException | RuntimeException e) {
                MainThread.run(plugin, () -> done.completeExceptionally(e));
                throw e;
            }
        });
        return done;
    }

    private synchronized void prepareSchema(Connection c) throws SQLException {
        if (schemaReady) return;
        if (!PlayerSqlRepo.createTables(c)) {
            plugin.getLogger().warning("[MySQL] Could not add the new stats columns (needs ALTER permission); win streaks and playtime are not saved until they can be added, tried again on the next start");
        }
        try {
            PlayerSqlRepo.createAddonTable(c);
            addonTableReady = true;
        } catch (SQLException e) {
            plugin.getLogger().warning("[MySQL] Could not create the addon data table; addon player data is not saved, tried again on the next start: " + e.getMessage());
        }
        schemaReady = true;
    }

    public void loadAddonData(UUID id) {
        AddonData addons = pm().getAddonData();
        if (addons == null) return;
        addons.evict(id);
        readAddonData(id, root -> {
            if (Bukkit.getPlayer(id) != null) addons.install(id, root);
        }, e -> {});
    }

    public void readAddonData(UUID id, Consumer<JsonObject> onLoad, Consumer<Exception> onError) {
        AddonData addons = pm().getAddonData();
        long version = addons.version(id);
        db.submit("Loading the addon data of " + id, c -> {
            try {
                prepareSchema(c);
                if (!addonTableReady) {
                    MainThread.run(plugin, () -> onError.accept(new IllegalStateException("addon data is not available")));
                    return;
                }
                Map<String, Map<String, String>> rows = PlayerSqlRepo.loadAddonData(c, id);
                MainThread.run(plugin, () -> {
                    if (addons.version(id) != version) readAddonData(id, onLoad, onError);
                    else onLoad.accept(addons.snapshot(id, rows));
                });
            } catch (SQLException | RuntimeException e) {
                MainThread.run(plugin, () -> onError.accept(e));
                throw e;
            }
        });
    }

    public void flushAddonData() {
        AddonData addons = pm().getAddonData();
        if (addons == null || addons.pending().isEmpty() || !addonFlushQueued.compareAndSet(false, true)) return;
        db.submit("Saving addon data", c -> {
            addonFlushQueued.set(false);
            prepareSchema(c);
            if (addonTableReady) writeAddonData(c, addons);
        });
    }

    static void writeAddonData(Connection c, AddonData addons) throws SQLException {
        for (Map.Entry<AddonData.Key, AddonData.Write> e : addons.pending().entrySet()) {
            AddonData.Key key = e.getKey();
            PlayerSqlRepo.saveAddonValue(c, key.player(), key.owner(), key.key(), e.getValue().value(), System.currentTimeMillis());
            addons.pending().remove(key, e.getValue());
        }
    }

    private void importAddonData(Connection c, long now) throws SQLException {
        AddonData addons = pm().getAddonData();
        if (addons == null || !addonTableReady) return;
        for (Map.Entry<UUID, JsonObject> player : addons.all().entrySet()) {
            for (Map.Entry<String, JsonElement> owner : player.getValue().entrySet()) {
                if (!owner.getValue().isJsonObject()) continue;
                for (Map.Entry<String, JsonElement> value : owner.getValue().getAsJsonObject().entrySet()) {
                    PlayerSqlRepo.saveAddonValue(c, player.getKey(), owner.getKey(), value.getKey(), value.getValue().toString(), now);
                }
            }
        }
    }

    private PendingStatsSpill spill() {
        File folder = plugin.getDataFolder();
        if (folder == null) return null;
        return new PendingStatsSpill(new File(new File(folder, "data"), "pending-stats.jsonl").toPath(), plugin.getLogger());
    }

    public void refreshLeaderboards() {
        db.submitLatest("leaderboards", "Reading leaderboards", c -> {
            prepareSchema(c);
            Map<String, List<Map.Entry<String, PlayerStats>>> boards = new HashMap<>();
            for (Map.Entry<String, String> b : BOARDS.entrySet()) {
                if (PlayerManager.LAZY_BOARDS.contains(b.getKey()) && !pm().isBoardRequested(b.getKey())) continue;
                boards.put(b.getKey(), new ArrayList<>(PlayerSqlRepo.top(c, b.getValue(), 10)));
            }
            MainThread.run(plugin, () -> pm().setSharedLeaderboards(boards));
        });
    }

    static PlayerSqlRepo.PlayerRow row(PlayerProfile p) {
        return new PlayerSqlRepo.PlayerRow(p.id() == null ? "" : p.id().toString(), p.name(),
                p.language() == null ? Languages.ENGLISH : p.language(),
                p.fastBuyPerCategory() == null ? null : GSON.toJson(p.fastBuyPerCategory()));
    }

    static String parseLanguage(String s) {
        return Languages.migrate(s);
    }

    static Map<String, List<String>> parseFastBuy(String json) {
        if (json == null || json.isEmpty()) return null;
        try {
            return GSON.fromJson(json, FAST_BUY);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
