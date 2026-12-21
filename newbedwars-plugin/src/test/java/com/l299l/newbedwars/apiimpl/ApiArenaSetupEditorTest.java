package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.edit.TeamEditor;
import com.l299l.newbedwars.apiimpl.edit.ApiEditor;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.generators.leveling.GeneratorLeveling;
import com.l299l.newbedwars.arena.phases.GamePhases;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.scoreboard.ScoreboardManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ApiArenaSetupEditorTest {
    private MockedStatic<Bukkit> bukkit;
    private IArena arena;
    private World world;
    private ApiEditor editor;
    private Map<String, GamePhases> savedPhases;

    @BeforeEach
    void setUp() {
        bukkit = mockStatic(Bukkit.class);
        bukkit.when(Bukkit::getScheduler).thenReturn(mock(BukkitScheduler.class));
        NewBedwars.plugin = mock(NewBedwars.class);
        savedPhases = new HashMap<>(Properties.GamePhases);
        world = mock(World.class);
        arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn("A1");
        when(arena.status()).thenReturn(GameStatus.waiting);
        when(arena.getArenaWorld()).thenReturn(world);
        editor = new ApiEditor(arena);
    }

    @AfterEach
    void tearDown() {
        Properties.GamePhases.clear();
        Properties.GamePhases.putAll(savedPhases);
        NewBedwars.plugin = null;
        bukkit.close();
    }

    private Location location(World in) {
        Location location = mock(Location.class);
        when(location.getWorld()).thenReturn(in);
        when(location.clone()).thenReturn(location);
        return location;
    }

    @Test
    void waitingRegionNeedsBothCornersInTheArena() {
        Location a = location(world);
        Location b = location(world);
        editor.setWaitingRegion(a, b);
        verify(arena).setWaitingPos1(a);
        verify(arena).setWaitingPos2(b);
        assertThrows(IllegalArgumentException.class, () -> editor.setWaitingRegion(a, location(mock(World.class))));
        assertThrows(IllegalArgumentException.class, () -> editor.setWaitingRegion(null, b));
    }

    @Test
    void timesAndVoidHeight() {
        editor.setWaitingTime(30);
        verify(arena).setWaitingTime(30);
        assertThrows(IllegalArgumentException.class, () -> editor.setWaitingTime(-1));
        editor.setRespawnTime(3);
        verify(arena).setRespawnTime(3);
        assertThrows(IllegalArgumentException.class, () -> editor.setRespawnTime(-1));
        editor.setQuickVoidY(10);
        verify(arena).setQuickVoidY(10);
        editor.setQuickVoidY(null);
        verify(arena).clearQuickVoidY();
    }

    @Test
    void gamePhasesAndGeneratorConfigMustExist() {
        GamePhases phases = mock(GamePhases.class);
        Properties.GamePhases.put("fast", phases);
        editor.setGamePhases("FAST");
        verify(arena).setGamePhases(phases);
        assertThrows(IllegalArgumentException.class, () -> editor.setGamePhases("nope"));
        assertThrows(IllegalArgumentException.class, () -> editor.setGamePhases(null));
        GeneratorLeveling leveling = mock(GeneratorLeveling.class);
        when(NewBedwars.plugin.getGeneratorLeveling()).thenReturn(new HashMap<>(Map.of("rich", leveling)));
        editor.setGeneratorConfig("rich");
        verify(arena).setGeneratorsLeveling(leveling);
        assertThrows(IllegalArgumentException.class, () -> editor.setGeneratorConfig("poor"));
    }

    @Test
    void scoreboardStateAndIdAreChecked() {
        ScoreboardManager boards = mock(ScoreboardManager.class);
        when(boards.find("mine")).thenReturn("Mine");
        when(NewBedwars.plugin.getScoreboardManager()).thenReturn(boards);
        when(arena.getScoreboardIds()).thenReturn(Map.of("Ending", "Old"));
        editor.setScoreboard("ingame", "mine");
        verify(arena).setScoreboardIds(Map.of("Ending", "Old", "InGame", "Mine"));
        editor.setScoreboard("Ending", null);
        verify(arena).setScoreboardIds(Map.of());
        assertThrows(IllegalArgumentException.class, () -> editor.setScoreboard("Lobby", "mine"));
        assertThrows(IllegalArgumentException.class, () -> editor.setScoreboard("Waiting", "unknown"));
    }

    @Test
    void resourcePackHashIsValidated() {
        String hash = "a".repeat(40);
        editor.setResourcePack("https://example.invalid/p.zip", hash);
        verify(arena).setResourcePackUrl("https://example.invalid/p.zip");
        verify(arena).setResourcePackHash(hash);
        editor.setResourcePack(null, null);
        verify(arena).setResourcePackUrl(null);
        assertThrows(IllegalArgumentException.class, () -> editor.setResourcePack("u", "abc"));
        assertThrows(IllegalArgumentException.class, () -> editor.setResourcePack(null, hash));
        assertThrows(IllegalArgumentException.class, () -> editor.setResourcePack(" ", null));
    }

    @Test
    void teamRegionsAreSetOnlyWithTwoValidCorners() {
        Team team = mock(Team.class);
        when(arena.getTeam("Red")).thenReturn(team);
        TeamEditor red = editor.getTeam("Red").orElseThrow();
        Location a = location(world);
        Location b = location(world);
        red.setBaseRegion(a, b);
        verify(team).setTeamBasePos1(a);
        verify(team).setTeamBasePos2(b);
        red.setBuildProtection(a, b);
        verify(team).setTeamBuildProtAreaPos1(a);
        verify(team).setTeamBuildProtAreaPos2(b);
        assertThrows(IllegalArgumentException.class, () -> red.setBaseRegion(a, null));
        assertThrows(IllegalArgumentException.class, () -> red.setBuildProtection(location(mock(World.class)), b));
    }

    @Test
    void nothingIsChangedWhileTheArenaRuns() {
        when(arena.status()).thenReturn(GameStatus.playing);
        assertThrows(IllegalStateException.class, () -> editor.setWaitingTime(1));
        assertThrows(IllegalStateException.class, () -> editor.setResourcePack(null, null));
        verify(arena, never()).setWaitingTime(anyInt());
        verify(arena, never()).setResourcePackUrl(any());
    }
}
