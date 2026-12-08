package com.l299l.newbedwars.scoreboard;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.apiimpl.ApiEvents;
import com.l299l.newbedwars.display.PlayerBoards;
import com.l299l.newbedwars.placeholder.registry.RegistryDefaults;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.RETURNS_DEFAULTS;
import static org.mockito.Mockito.never;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LobbySidebarLifecycleTest {
    private final List<BukkitTask> tasks = new ArrayList<>();
    private ScoreboardManager manager;
    private Player player;

    @BeforeEach
    void setUp() {
        RegistryDefaults.install();
        NewBedwars plugin = mock(NewBedwars.class);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("test"));
        NewBedwars.plugin = plugin;
        YamlConfiguration conf = new YamlConfiguration();
        conf.set("Scoreboards.Lobby.Enabled", true);
        conf.set("Scoreboards.Lobby.Title", "Lobby");
        conf.set("Scoreboards.Lobby.Lines", List.of("Line"));
        manager = new ScoreboardManager(conf);
        manager.loadScoreboards();
        player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.isOnline()).thenReturn(true);
    }

    @AfterEach
    void tearDown() {
        NewBedwars.plugin = null;
    }

    private MockedStatic<Bukkit> bukkit() {
        MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class);
        BukkitScheduler scheduler = mock(BukkitScheduler.class);
        when(scheduler.runTaskTimer(any(Plugin.class), any(Runnable.class), anyLong(), anyLong())).thenAnswer(inv -> {
            BukkitTask task = mock(BukkitTask.class);
            tasks.add(task);
            return task;
        });
        bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
        org.bukkit.scoreboard.ScoreboardManager bukkitManager = mock(org.bukkit.scoreboard.ScoreboardManager.class);
        when(bukkitManager.getNewScoreboard()).thenAnswer(inv -> {
            Scoreboard board = mock(Scoreboard.class, call -> call.getMethod().getName().equals("registerNewObjective")
                    ? mock(Objective.class) : RETURNS_DEFAULTS.answer(call));
            return board;
        });
        bukkit.when(Bukkit::getScoreboardManager).thenReturn(bukkitManager);
        return bukkit;
    }

    @Test
    void quitKillsLobbySidebarAndRejoinShowsNewOne() {
        try (MockedStatic<Bukkit> bukkit = bukkit();
             MockedStatic<ApiEvents> events = mockStatic(ApiEvents.class)) {
            manager.syncLobby(player, "Lobby");
            BukkitTask first = tasks.get(0);
            manager.syncLobby(player, "Lobby");
            assertEquals(1, tasks.size());
            manager.dropLobby(player);
            verify(first).cancel();
            manager.syncLobby(player, "Lobby");
            assertEquals(2, tasks.size());
            verify(tasks.get(1), never()).cancel();
        } finally {
            PlayerBoards.release(player, NScoreboard.HOLDER);
        }
    }

    @Test
    void updateKillsTheBoardWhenThePlayerIsOffline() {
        try (MockedStatic<Bukkit> bukkit = bukkit();
             MockedStatic<ApiEvents> events = mockStatic(ApiEvents.class)) {
            NScoreboard board = manager.createPlayerScoreboard("Lobby", null, player);
            assertNotNull(board);
            BukkitTask task = tasks.get(0);
            when(player.isOnline()).thenReturn(false);
            board.update();
            verify(task, times(1)).cancel();
        } finally {
            PlayerBoards.release(player, NScoreboard.HOLDER);
        }
    }
}
