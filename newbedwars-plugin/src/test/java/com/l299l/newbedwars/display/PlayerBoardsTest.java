package com.l299l.newbedwars.display;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PlayerBoardsTest {
    private MockedStatic<Bukkit> bukkit;
    private Scoreboard main;
    private Scoreboard fresh;
    private Scoreboard other;
    private Player player;

    @BeforeEach
    void setUp() {
        bukkit = mockStatic(Bukkit.class);
        main = mock(Scoreboard.class);
        fresh = mock(Scoreboard.class);
        other = mock(Scoreboard.class);
        ScoreboardManager manager = mock(ScoreboardManager.class);
        when(manager.getNewScoreboard()).thenReturn(fresh);
        when(manager.getMainScoreboard()).thenReturn(main);
        bukkit.when(Bukkit::getScoreboardManager).thenReturn(manager);
        player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.isOnline()).thenReturn(true);
        when(player.getScoreboard()).thenReturn(other);
        PlayerBoards.clear();
    }

    @AfterEach
    void tearDown() {
        PlayerBoards.clear();
        bukkit.close();
    }

    @Test
    void acquireCreatesOneBoardAndShowsIt() {
        PlayerBoard board = PlayerBoards.acquire(player, "sidebar");
        assertSame(fresh, board.scoreboard());
        assertSame(other, board.previous());
        verify(player).setScoreboard(fresh);
        when(player.getScoreboard()).thenReturn(fresh);
        assertSame(board, PlayerBoards.acquire(player, "tablist"));
        verify(player, times(1)).setScoreboard(fresh);
    }

    @Test
    void releaseRestoresThePreviousBoardNotTheMainOne() {
        PlayerBoards.acquire(player, "sidebar");
        when(player.getScoreboard()).thenReturn(fresh);
        PlayerBoards.release(player, "sidebar");
        verify(player).setScoreboard(other);
        verify(player, never()).setScoreboard(main);
        assertNull(PlayerBoards.get(player));
    }

    @Test
    void theBoardStaysUntilTheLastHolderLeaves() {
        PlayerBoards.acquire(player, "sidebar");
        PlayerBoards.acquire(player, "tablist");
        when(player.getScoreboard()).thenReturn(fresh);
        PlayerBoards.release(player, "sidebar");
        verify(player, never()).setScoreboard(other);
        assertNotNull(PlayerBoards.get(player));
        PlayerBoards.release(player, "tablist");
        verify(player).setScoreboard(other);
    }

    @Test
    void aBoardAnotherPluginPutOnThePlayerIsLeftAlone() {
        PlayerBoards.acquire(player, "sidebar");
        when(player.getScoreboard()).thenReturn(mock(Scoreboard.class));
        PlayerBoards.release(player, "sidebar");
        verify(player, times(1)).setScoreboard(fresh);
        verify(player, never()).setScoreboard(other);
    }

    @Test
    void offlinePlayersAreNotTouchedAndGetPruned() {
        PlayerBoards.acquire(player, "sidebar");
        when(player.isOnline()).thenReturn(false);
        PlayerBoards.prune();
        assertNull(PlayerBoards.get(player));
    }

    @Test
    void releasingAHolderThatNeverAcquiredIsHarmless() {
        PlayerBoards.release(player, "sidebar");
        verify(player, never()).setScoreboard(ArgumentMatchers.any());
    }
}
