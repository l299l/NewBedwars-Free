package com.l299l.newbedwars.player;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlayerStatsExtensionTest {

    private static PlayerStats game(boolean won, long seconds, long now) {
        return PlayerStats.game(0, 0, 0, 0, won, seconds, now);
    }

    @Test
    void streakCountsWinsAndALossResetsItButKeepsTheBest() {
        PlayerStats s = PlayerStats.empty().apply(game(true, 10, 100)).apply(game(true, 20, 200));
        assertEquals(2, s.winStreak());
        assertEquals(2, s.bestWinStreak());
        s = s.apply(game(false, 5, 300));
        assertEquals(0, s.winStreak());
        assertEquals(2, s.bestWinStreak());
        s = s.apply(game(true, 1, 400));
        assertEquals(1, s.winStreak());
        assertEquals(2, s.bestWinStreak());
        assertEquals(36, s.playtimeSeconds());
        assertEquals(100, s.firstPlayed());
        assertEquals(400, s.lastPlayed());
    }

    @Test
    void addedStatsThatAreNotAGameKeepTheStreak() {
        PlayerStats s = PlayerStats.empty().apply(game(true, 0, 100));
        PlayerStats added = s.plus(new PlayerStats(0, 3, 0, 0, 0, 0, 0));
        assertEquals(1, added.winStreak());
        assertEquals(3, added.losses());
        assertEquals(100, added.lastPlayed());
    }

    @Test
    void mergingWithEmptyKeepsEverything() {
        PlayerStats full = new PlayerStats(1, 2, 3, 4, 5, 6, 7, 1, 8, 9L, 10L, 11L);
        assertEquals(full, PlayerStats.empty().plus(full));
        assertEquals(full, full.plus(PlayerStats.empty()));
    }

    @Test
    void columnsCanBeReadAndSet() {
        PlayerStats s = PlayerStats.empty();
        for (String column : PlayerStats.COLUMNS) {
            assertEquals(5, s.with(column, 5).get(column), column);
            assertFalse(PlayerStats.fits(column, -1), column);
        }
        assertTrue(PlayerStats.fits("last_played", 1_800_000_000_000L));
        assertFalse(PlayerStats.fits("wins", Integer.MAX_VALUE + 1L));
        assertFalse(PlayerStats.fits("elo", 1));
        assertThrows(IllegalArgumentException.class, () -> s.get("elo"));
    }
}
