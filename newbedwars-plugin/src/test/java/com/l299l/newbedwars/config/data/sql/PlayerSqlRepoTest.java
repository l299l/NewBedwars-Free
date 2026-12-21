package com.l299l.newbedwars.config.data.sql;

import com.l299l.newbedwars.player.PlayerManager;
import com.l299l.newbedwars.player.PlayerProfile;
import com.l299l.newbedwars.player.PlayerStats;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class PlayerSqlRepoTest {

    @Test
    void addStatsIsAnIncrement() throws Exception {
        assertTrue(PlayerSqlRepo.ADD_STATS.contains("wins = wins + VALUES(wins)"));
        assertTrue(PlayerSqlRepo.ADD_STATS.contains("games_played = games_played + VALUES(games_played)"));
        Connection c = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        when(c.prepareStatement(PlayerSqlRepo.ADD_STATS)).thenReturn(ps);
        PlayerStats delta = PlayerStats.game(3, 1, 2, 1, true, 60, 1000);
        UUID id = UUID.randomUUID();
        PlayerSqlRepo.addStats(c, id, "Leo", delta);
        verify(ps).setString(1, id.toString());
        verify(ps).setString(2, "Leo");
        verify(ps).setInt(3, 1);
        verify(ps).setInt(5, 3);
        verify(ps).setInt(9, 1);
        verify(ps).executeUpdate();
    }

    @Test
    void createTablesAndEmptyCheck() throws Exception {
        Connection c = mock(Connection.class);
        Statement st = mock(Statement.class);
        ResultSet rs = mock(ResultSet.class);
        when(c.createStatement()).thenReturn(st);
        when(st.executeQuery(anyString())).thenReturn(rs);
        when(rs.next()).thenReturn(true);
        when(rs.getInt(1)).thenReturn(0, 0);
        PreparedStatement ps = mock(PreparedStatement.class);
        when(c.prepareStatement(PlayerSqlRepo.SELECT_COLUMNS)).thenReturn(ps);
        when(ps.executeQuery()).thenReturn(mock(ResultSet.class));
        PlayerSqlRepo.createTables(c);
        verify(st).executeUpdate(PlayerSqlRepo.CREATE_PLAYERS);
        verify(st).executeUpdate(PlayerSqlRepo.CREATE_STATS);
        assertTrue(PlayerSqlRepo.isEmpty(c));
    }

    @Test
    void loadPlayerAndStats() throws Exception {
        Connection c = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);
        when(c.prepareStatement(anyString())).thenReturn(ps);
        when(ps.executeQuery()).thenReturn(rs);
        when(rs.next()).thenReturn(true, false);
        when(rs.getString("name")).thenReturn("Leo");
        when(rs.getString("uuid")).thenReturn("u");
        when(rs.getString("language")).thenReturn("Polish");
        when(rs.getString("fast_buy")).thenReturn(null);
        PlayerSqlRepo.PlayerRow row = PlayerSqlRepo.loadPlayer(c, UUID.randomUUID());
        assertEquals("Polish", row.language());
        assertEquals("Leo", row.name());
        assertNull(PlayerSqlRepo.loadPlayer(c, UUID.randomUUID()));
    }

    @Test
    void topOnlyAcceptsKnownColumns() throws Exception {
        Connection c = mock(Connection.class);
        assertThrows(IllegalArgumentException.class, () -> PlayerSqlRepo.top(c, "wins; DROP TABLE x", 10));
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);
        when(c.prepareStatement("SELECT * FROM nbw_player_stats ORDER BY final_kills DESC, name ASC LIMIT ?")).thenReturn(ps);
        when(ps.executeQuery()).thenReturn(rs);
        when(rs.next()).thenReturn(true, false);
        when(rs.getString("name")).thenReturn("Leo");
        when(rs.getInt("final_kills")).thenReturn(9);
        List<Map.Entry<String, PlayerStats>> top = PlayerSqlRepo.top(c, "final_kills", 10);
        assertEquals("Leo", top.get(0).getKey());
        assertEquals(9, top.get(0).getValue().finalKills());
        verify(ps).setInt(1, 10);
    }

    @Test
    void profileRowRoundTrip() {
        UUID id = UUID.randomUUID();
        PlayerProfile p = new PlayerProfile(id, "Leo", "pl", Map.of("blocks", List.of("WOOL")));
        PlayerSqlRepo.PlayerRow row = PlayerDataSql.row(p);
        assertEquals(id.toString(), row.uuid());
        assertEquals("pl", PlayerDataSql.parseLanguage(row.language()));
        assertEquals(Map.of("blocks", List.of("WOOL")), PlayerDataSql.parseFastBuy(row.fastBuyJson()));
        assertEquals("klingon", PlayerDataSql.parseLanguage("Klingon"));
        assertEquals("pl", PlayerDataSql.parseLanguage("Polish"));
        assertNull(PlayerDataSql.parseFastBuy("{broken"));
    }

    @Test
    void sharedLeaderboardsReplaceLocalOnes() {
        PlayerManager pm = new PlayerManager();
        pm.addStats(PlayerManager.offlineId("Local"), "Local", new PlayerStats(50, 0, 0, 0, 0, 0, 50));
        assertEquals("Local", pm.getTopByWins(10).get(0).getKey());
        pm.setSharedLeaderboards(Map.of("wins", List.of(Map.entry("Net1", new PlayerStats(99, 0, 0, 0, 0, 0, 99)),
                Map.entry("Net2", new PlayerStats(80, 0, 0, 0, 0, 0, 80)))));
        assertEquals(List.of("Net1"), pm.getTopByWins(1).stream().map(Map.Entry::getKey).toList());
        assertEquals("Local", pm.getTopByKills(10).get(0).getKey(), "boards the database did not send stay local");
    }

    @Test
    void findNamesEscapesWildcards() throws Exception {
        Connection c = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);
        when(c.prepareStatement(anyString())).thenReturn(ps);
        when(ps.executeQuery()).thenReturn(rs);
        when(rs.next()).thenReturn(true, false);
        when(rs.getString("name")).thenReturn("Al_x");
        assertEquals(List.of("Al_x"), PlayerSqlRepo.findNames(c, "A%_!", 5));
        verify(ps).setString(1, "a!%!_!!%");
        verify(ps).setInt(2, 5);
    }

    @Test
    void legacyRowsMoveToUuidRowsWithStatsOfOneUuidMerged() throws Exception {
        Connection c = mock(Connection.class);
        PreparedStatement players = mock(PreparedStatement.class);
        PreparedStatement stats = mock(PreparedStatement.class);
        when(c.prepareStatement(PlayerSqlRepo.IMPORT_PLAYER)).thenReturn(players);
        when(c.prepareStatement(PlayerSqlRepo.IMPORT_STATS)).thenReturn(stats);
        UUID leo = UUID.randomUUID();
        Map<String, PlayerStats> legacyStats = new LinkedHashMap<>();
        legacyStats.put("Leo", new PlayerStats(2, 0, 0, 0, 0, 0, 2));
        legacyStats.put("leo", new PlayerStats(1, 0, 0, 0, 0, 0, 1));
        legacyStats.put("Ghost", new PlayerStats(5, 0, 0, 0, 0, 0, 5));
        PlayerSqlRepo.LegacyRows legacy = new PlayerSqlRepo.LegacyRows(
                List.of(new PlayerSqlRepo.PlayerRow(leo.toString(), "Leo", "English", null),
                        new PlayerSqlRepo.PlayerRow("broken", "Bad", "English", null)),
                Map.of("Leo", 42L), legacyStats);

        assertEquals(2, PlayerSqlRepo.migrateLegacy(c, legacy));

        verify(players).setString(1, leo.toString());
        verify(players).setLong(5, 42L);
        verify(players, times(1)).executeUpdate();
        verify(stats).setString(1, leo.toString());
        verify(stats).setInt(3, 3);
        verify(stats).setString(1, PlayerManager.offlineId("Ghost").toString());
        verify(stats).setInt(3, 5);
        verify(stats, times(2)).executeUpdate();
        assertTrue(PlayerSqlRepo.IMPORT_STATS.startsWith("INSERT IGNORE"));
    }
}
