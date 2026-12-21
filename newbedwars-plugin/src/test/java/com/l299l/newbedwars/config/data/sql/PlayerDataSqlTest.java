package com.l299l.newbedwars.config.data.sql;

import com.l299l.newbedwars.player.AddonData;
import org.mockito.ArgumentCaptor;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.logging.Level;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.player.PlayerManager;
import com.l299l.newbedwars.player.PlayerProfile;
import com.l299l.newbedwars.player.PlayerStats;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import org.mockito.MockedStatic;

import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PlayerDataSqlTest {

    private PlayerDataSql create(PlayerManager pm) {
        Properties.MySQLHost = "localhost";
        Properties.MySQLPort = 3306;
        Properties.MySQLDatabase = "test";
        Properties.MySQLUser = "test";
        Properties.MySQLPassword = "test";
        NewBedwars plugin = mock(NewBedwars.class);
        when(plugin.getLogger()).thenReturn(Logger.getAnonymousLogger());
        when(plugin.getPlayerManager()).thenReturn(pm);
        return new PlayerDataSql(plugin);
    }

    @Test
    void playerIsNotLoadedUntilApplied() {
        PlayerManager pm = mock(PlayerManager.class);
        PlayerDataSql sql = create(pm);
        UUID id = UUID.randomUUID();
        assertFalse(sql.isLoaded(id));
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(id)).thenReturn(mock(Player.class));
            sql.apply("Leo", id, null, null);
        }
        assertTrue(sql.isLoaded(id));
        verify(pm).identify(id, "Leo");
    }

    @Test
    void saveIsSkippedBeforeTheLoadSucceeded() {
        PlayerManager pm = mock(PlayerManager.class);
        PlayerDataSql sql = create(pm);
        when(pm.idOf("Leo")).thenReturn(UUID.randomUUID());
        sql.savePlayer("Leo");
        verify(pm, never()).getPlayer(any(UUID.class));
    }

    @Test
    void saveReadsTheProfileOnceLoaded() {
        PlayerManager pm = mock(PlayerManager.class);
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID(), "Leo", null, PlayerProfile.defaultFastBuy());
        when(pm.idOf("Leo")).thenReturn(profile.id());
        when(pm.getPlayer(profile.id())).thenReturn(profile);
        PlayerDataSql sql = create(pm);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(profile.id())).thenReturn(mock(Player.class));
            sql.apply("Leo", profile.id(), null, PlayerStats.empty());
        }
        clearInvocations(pm);
        sql.savePlayer("Leo");
        verify(pm).getPlayer(profile.id());
    }

    @Test
    void applyForAPlayerWhoAlreadyLeftDoesNothing() {
        PlayerManager pm = mock(PlayerManager.class);
        PlayerDataSql sql = create(pm);
        UUID id = UUID.randomUUID();
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(id)).thenReturn(null);
            sql.apply("Leo", id, null, PlayerStats.empty());
            sql.applyStats(id, "Leo", PlayerStats.empty());
        }
        assertFalse(sql.isLoaded(id));
        verify(pm, never()).identify(any(), any());
        verify(pm, never()).addStats(any(), any(), any());
    }

    @Test
    void refreshedStatsAreStoredForOnlinePlayers() {
        PlayerManager pm = mock(PlayerManager.class);
        PlayerDataSql sql = create(pm);
        UUID id = UUID.randomUUID();
        PlayerStats stats = new PlayerStats(1, 0, 0, 0, 0, 0, 1);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(id)).thenReturn(mock(Player.class));
            sql.applyStats(id, "Leo", stats);
        }
        verify(pm).addStats(id, "Leo", stats);
    }

    @Test
    void gameResultOfAnOfflinePlayerIsSkippedOnlyWhileSqlIsActive() {
        PlayerManager pm = new PlayerManager();
        UUID id = UUID.randomUUID();
        GamePlayer gp = mock(GamePlayer.class);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(id)).thenReturn(null);
            pm.setDropOfflineGameResults(true);
            pm.addGameResult(id, "Leo", PlayerStats.game(0, 0, 0, 0, true, 0, 1));
            assertTrue(pm.getAllStats().isEmpty());
            assertNull(pm.idOf("Leo"));
            pm.setDropOfflineGameResults(false);
            pm.addGameResult(id, "Leo", PlayerStats.game(0, 0, 0, 0, true, 0, 1));
            assertEquals(1, pm.getStats(id).wins());
        }
    }

    @Test
    void missingAddonTableIsReportedInOneLineWithoutStackTrace() throws Exception {
        NewBedwars plugin = mock(NewBedwars.class);
        Logger log = mock(Logger.class);
        PlayerManager pm = mock(PlayerManager.class);
        AddonData addons = mock(AddonData.class);
        Database db = mock(Database.class);
        when(plugin.getLogger()).thenReturn(log);
        when(plugin.getPlayerManager()).thenReturn(pm);
        when(pm.getAddonData()).thenReturn(addons);
        doReturn(Map.of(mock(AddonData.Key.class), mock(AddonData.Write.class))).when(addons).pending();
        Connection c = mock(Connection.class, RETURNS_DEEP_STUBS);
        when(c.createStatement().executeUpdate(PlayerSqlRepo.CREATE_ADDONS)).thenThrow(new SQLException("CREATE command denied"));
        when(c.getMetaData().getTables(any(), any(), any(), any()).next()).thenReturn(false);
        ArgumentCaptor<Database.Task> task = ArgumentCaptor.forClass(Database.Task.class);

        new PlayerDataSql(plugin, db).flushAddonData();
        verify(db).submit(eq("Saving addon data"), task.capture());
        task.getValue().run(c);
        task.getValue().run(c);

        verify(log, times(1)).warning(contains("CREATE command denied"));
        verify(log, never()).log(any(Level.class), anyString(), any(Throwable.class));
    }
}
