package com.l299l.newbedwars.config.data.sql;

import com.google.gson.JsonObject;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.player.AddonData;
import com.l299l.newbedwars.player.PlayerManager;
import com.l299l.newbedwars.player.PlayerStats;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.*;

class PlayerSqlAddonStatsTest {
    private final PlayerManager players = new PlayerManager();
    private final List<Database.Task> tasks = new ArrayList<>();
    private final Connection c = mock(Connection.class);
    private final PreparedStatement ps = mock(PreparedStatement.class);
    private final ResultSet rs = mock(ResultSet.class);
    private final Database database = mock(Database.class);
    private final List<String> warnings = new ArrayList<>();
    private MockedStatic<Bukkit> bukkit;
    private PlayerDataSql sql;

    @BeforeEach
    void setUp() throws SQLException {
        when(c.prepareStatement(anyString())).thenReturn(ps);
        when(c.createStatement()).thenReturn(mock(Statement.class));
        when(ps.executeQuery()).thenReturn(rs);
        NewBedwars plugin = mock(NewBedwars.class);
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                warnings.add(record.getMessage());
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });
        when(plugin.getLogger()).thenReturn(logger);
        when(plugin.getPlayerManager()).thenReturn(players);
        when(plugin.isEnabled()).thenReturn(true);
        doAnswer(i -> tasks.add(i.getArgument(1))).when(database).submit(anyString(), any());
        BukkitScheduler scheduler = mock(BukkitScheduler.class);
        doAnswer(i -> {
            i.<Runnable>getArgument(1).run();
            return null;
        }).when(scheduler).runTask(any(Plugin.class), any(Runnable.class));
        bukkit = mockStatic(Bukkit.class);
        bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
        sql = new PlayerDataSql(plugin, database);
    }

    @AfterEach
    void tearDown() {
        PlayerSqlRepo.useNewStatColumns(true);
        bukkit.close();
    }

    private void runTasks() throws SQLException {
        while (!tasks.isEmpty()) tasks.remove(0).run(c);
    }

    @Test
    void upsertSetsTheStreakInsteadOfAddingIt() {
        String sql = PlayerSqlRepo.ADD_STATS;
        int streak = sql.indexOf("win_streak = IF(VALUES(last_played) = 0, win_streak, IF(VALUES(win_streak) > 0, win_streak + VALUES(win_streak), 0))");
        int best = sql.indexOf("best_win_streak = GREATEST(best_win_streak, win_streak, VALUES(best_win_streak))");
        assertTrue(streak > 0 && best > streak);
        assertTrue(sql.contains("first_played = IF(first_played = 0, VALUES(first_played), first_played)"));
        assertTrue(sql.contains("last_played = GREATEST(last_played, VALUES(last_played))"));
        assertEquals(14, sql.chars().filter(ch -> ch == '?').count());
    }

    @Test
    void onlyMissingColumnsAreAddedAndADuplicateIsIgnored() throws SQLException {
        Statement st = mock(Statement.class);
        when(c.createStatement()).thenReturn(st);
        when(rs.next()).thenReturn(true, true, false);
        when(rs.getString(1)).thenReturn("win_streak", "BEST_WIN_STREAK");
        when(st.executeUpdate(anyString())).thenThrow(new SQLException("dup", "42S21", 1060));
        PlayerSqlRepo.ensureStatColumns(c);
        verify(st, times(3)).executeUpdate(anyString());
        verify(st).executeUpdate("ALTER TABLE nbw_player_stats ADD COLUMN playtime_seconds BIGINT NOT NULL DEFAULT 0");
    }

    private Statement denied(String keyword) throws SQLException {
        Statement st = mock(Statement.class);
        when(c.createStatement()).thenReturn(st);
        when(st.executeUpdate(anyString())).thenAnswer(i -> {
            if (i.<String>getArgument(0).startsWith(keyword)) throw new SQLException("denied", "42000", 1142);
            return 0;
        });
        return st;
    }

    @Test
    void withoutAlterPermissionTheOldStatementsAreUsed() throws SQLException {
        Statement st = denied("ALTER");
        UUID id = UUID.randomUUID();
        when(rs.next()).thenReturn(false);
        doAnswer(i -> tasks.add(i.getArgument(1))).when(database).submitRetrying(anyString(), any(), any());
        sql.recordGame(id, "Leo", PlayerStats.game(1, 0, 0, 0, true, 30, 500));
        runTasks();
        assertFalse(PlayerSqlRepo.hasNewStatColumns());
        verify(c).prepareStatement(PlayerSqlRepo.ADD_BASIC_STATS);
        verify(c, never()).prepareStatement(PlayerSqlRepo.ADD_STATS);
        verify(ps, never()).setLong(anyInt(), anyLong());
        verify(st, times(1)).executeUpdate(startsWith("ALTER"));
        assertEquals(1, warnings.stream().filter(w -> w.contains("needs ALTER permission")).count());
        assertFalse(PlayerSqlRepo.ADD_BASIC_STATS.contains("win_streak"));
        assertFalse(PlayerSqlRepo.IMPORT_BASIC_STATS.contains("playtime"));
        assertFalse(PlayerSqlRepo.RESET_BASIC_STATS.contains("last_played"));

        when(rs.next()).thenReturn(true, false);
        when(rs.getInt("wins")).thenReturn(3);
        PlayerStats read = PlayerSqlRepo.loadStats(c, id);
        assertEquals(new PlayerStats(3, 0, 0, 0, 0, 0, 0), read);
        verify(rs, never()).getInt("win_streak");
        assertTrue(PlayerSqlRepo.top(c, "best_win_streak", 10).isEmpty());
        assertTrue(PlayerSqlRepo.top(c, "playtime_seconds", 10).isEmpty());

        CompletableFuture<Boolean> set = sql.changeStats(id, "Leo", "win_streak", 2);
        runTasks();
        assertTrue(set.isCompletedExceptionally());
        assertThrows(SQLException.class, () -> PlayerSqlRepo.setStat(c, id, "playtime_seconds", 1));
    }

    @Test
    void withAllColumnsTheNewStatementsAreUsed() throws SQLException {
        when(rs.next()).thenReturn(false);
        PlayerSqlRepo.addStats(c, UUID.randomUUID(), "Leo", PlayerStats.game(0, 0, 0, 0, true, 30, 500));
        assertTrue(PlayerSqlRepo.createTables(c));
        verify(c).prepareStatement(PlayerSqlRepo.ADD_STATS);
        verify(ps).setLong(12, 30);
    }

    @Test
    void withoutTheAddonTableStatsStillWorkAndAddonLoadsFail() throws SQLException {
        denied("CREATE TABLE IF NOT EXISTS nbw_addon_data");
        DatabaseMetaData meta = mock(DatabaseMetaData.class);
        when(c.getMetaData()).thenReturn(meta);
        when(meta.getTables(any(), any(), any(), any())).thenReturn(mock(ResultSet.class));
        List<Exception> errors = new ArrayList<>();
        sql.readAddonData(UUID.randomUUID(), root -> fail("nothing to load"), errors::add);
        CompletableFuture<Boolean> set = sql.changeStats(UUID.randomUUID(), "Leo", "wins", 1);
        runTasks();
        assertEquals(1, errors.size());
        assertTrue(set.join());
        verify(c, never()).prepareStatement(PlayerSqlRepo.SELECT_ADDONS);
    }

    @Test
    void theNewTopsAreOnlyQueriedOnceRequested() throws SQLException {
        doAnswer(i -> tasks.add(i.getArgument(2))).when(database).submitLatest(anyString(), anyString(), any());
        when(rs.next()).thenReturn(false);
        sql.refreshLeaderboards();
        runTasks();
        verify(c, never()).prepareStatement(contains("ORDER BY best_win_streak"));
        verify(c, never()).prepareStatement(contains("ORDER BY playtime_seconds"));
        verify(c).prepareStatement(contains("ORDER BY wins"));
        players.requestBoard("playtime");
        sql.refreshLeaderboards();
        runTasks();
        verify(c).prepareStatement(contains("ORDER BY playtime_seconds"));
        verify(c, never()).prepareStatement(contains("ORDER BY best_win_streak"));
    }

    @Test
    void addonValuesAreUpsertedAndDeleted() throws SQLException {
        UUID id = UUID.randomUUID();
        PlayerSqlRepo.saveAddonValue(c, id, "Perks", "coins", "5", 9L);
        verify(c).prepareStatement(PlayerSqlRepo.UPSERT_ADDON);
        verify(ps).setString(4, "5");
        PlayerSqlRepo.saveAddonValue(c, id, "Perks", "coins", null, 9L);
        verify(c).prepareStatement(PlayerSqlRepo.DELETE_ADDON);
        assertTrue(PlayerSqlRepo.CREATE_ADDONS.startsWith("CREATE TABLE IF NOT EXISTS nbw_addon_data"));
        assertTrue(PlayerSqlRepo.CREATE_ADDONS.contains("PRIMARY KEY (uuid, owner, data_key)"));
    }

    @Test
    void aFailedAddonWriteStaysPendingAndOverlaysTheNextLoad() throws SQLException {
        AddonData data = players.getAddonData();
        data.onWrite(true, sql::flushAddonData);
        UUID id = UUID.randomUUID();
        JsonObject root = new JsonObject();
        JsonObject perks = new JsonObject();
        perks.addProperty("coins", 7);
        root.add("Perks", perks);
        when(ps.executeUpdate()).thenThrow(new SQLException("gone"));
        data.changed(id, root, "Perks", "coins");
        assertThrows(SQLException.class, this::runTasks);
        assertEquals(1, data.pending().size());
        assertEquals(7, data.snapshot(id, java.util.Map.of()).getAsJsonObject("Perks").get("coins").getAsInt());
        reset(ps);
        sql.flushAddonData();
        runTasks();
        assertTrue(data.pending().isEmpty());
    }

    @Test
    void offlineAddonDataIsReadFromTheDatabase() throws SQLException {
        when(rs.next()).thenReturn(true, false);
        when(rs.getString("owner")).thenReturn("Perks");
        when(rs.getString("data_key")).thenReturn("title");
        when(rs.getString("value")).thenReturn("\"Hero\"");
        List<JsonObject> loaded = new ArrayList<>();
        PlayerDataSql reading = sql;
        reading.readAddonData(UUID.randomUUID(), loaded::add, e -> fail(e));
        when(c.prepareStatement(PlayerSqlRepo.SELECT_COLUMNS)).thenReturn(mock(PreparedStatement.class, RETURNS_DEEP_STUBS));
        runTasks();
        assertEquals("Hero", loaded.get(0).getAsJsonObject("Perks").get("title").getAsString());
    }

    @Test
    void settingOneStatUpdatesOnlyThatColumn() throws SQLException {
        UUID id = UUID.randomUUID();
        when(rs.next()).thenReturn(false);
        CompletableFuture<Boolean> done = sql.changeStats(id, "Leo", "wins", 4);
        runTasks();
        assertTrue(done.join());
        verify(c).prepareStatement(PlayerSqlRepo.ADD_STATS);
        verify(c).prepareStatement("UPDATE nbw_player_stats SET wins = ? WHERE uuid = ?");
        verify(ps).setLong(1, 4);
    }

    @Test
    void resettingAPlayerWithoutStatsReportsNotFound() throws SQLException {
        when(rs.next()).thenReturn(false);
        CompletableFuture<Boolean> done = sql.changeStats(UUID.randomUUID(), "Leo", null, 0);
        runTasks();
        assertFalse(done.join());
        verify(c, never()).prepareStatement(PlayerSqlRepo.RESET_STATS);
        assertThrows(IllegalArgumentException.class, () -> PlayerSqlRepo.setStat(c, UUID.randomUUID(), "x = 1; --", 1));
    }
}
