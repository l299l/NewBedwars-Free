package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.api.view.Region;
import com.l299l.newbedwars.apiimpl.view.ApiArena;
import com.l299l.newbedwars.apiimpl.view.ApiTeam;
import com.l299l.newbedwars.arena.BuildRules;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.team.Team;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ApiBuildStateTest {
    private World world;
    private IArena arena;
    private Player player;
    private Location spot;

    @BeforeEach
    void setUp() {
        world = mock(World.class);
        arena = mock(IArena.class);
        player = mock(Player.class);
        spot = new Location(world, 5, 64, 5);
        when(arena.status()).thenReturn(GameStatus.playing);
        when(arena.isPlayerInArena(player)).thenReturn(true);
        when(arena.getSpectators()).thenReturn(new ArrayList<>());
    }

    @Test
    void aPlayingPlayerMayBuildOutsideProtectedAreas() {
        assertTrue(BuildRules.canBuild(arena, player, spot));
        assertTrue(new ApiArena(arena).canBuild(player, spot));
    }

    @Test
    void teamBasesAndGeneratorsAreProtected() {
        when(arena.isInTeamBase(spot)).thenReturn(true);
        assertFalse(BuildRules.canBuild(arena, player, spot));
        assertTrue(BuildRules.isProtected(arena, spot));
        when(arena.isInTeamBase(spot)).thenReturn(false);
        when(arena.isNearIslandGenerator(spot)).thenReturn(true);
        assertFalse(new ApiArena(arena).canBuild(player, spot));
        assertTrue(new ApiArena(arena).isNearGenerator(spot));
    }

    @Test
    void nobodyBuildsOutsideARunningGameOrAsASpectator() {
        when(arena.status()).thenReturn(GameStatus.waiting);
        assertFalse(BuildRules.canBuild(arena, player, spot));
        when(arena.status()).thenReturn(GameStatus.playing);
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(player)));
        assertFalse(BuildRules.canBuild(arena, player, spot));
        when(arena.getSpectators()).thenReturn(new ArrayList<>());
        when(arena.isPlayerInArena(player)).thenReturn(false);
        assertFalse(BuildRules.canBuild(arena, player, spot));
    }

    @Test
    void placedBlocksCanBeMarkedQueriedAndUnmarked() {
        ApiArena view = new ApiArena(arena);
        view.markPlacedBlock(spot);
        verify(arena).addPlacedBlock(spot);
        when(arena.isPlacedBlock(spot)).thenReturn(true);
        assertTrue(view.isPlacedBlock(spot));
        view.unmarkPlacedBlock(spot);
        verify(arena).removePlacedBlock(spot);
        assertFalse(view.isInTeamBase(spot));
        when(arena.isInTeamBase(spot)).thenReturn(true);
        assertTrue(view.isInTeamBase(spot));
    }

    @Test
    void teamRegionsAreEmptyUntilBothCornersAreSet() {
        Team team = mock(Team.class);
        ApiTeam view = new ApiTeam(team);
        assertTrue(view.getBase().isEmpty());
        assertTrue(view.getBuildProtection().isEmpty());
        when(team.getTeamBuildProtAreaPos1()).thenReturn(new Location(world, 10, 70, -3));
        assertTrue(view.getBuildProtection().isEmpty());
        when(team.getTeamBuildProtAreaPos2()).thenReturn(new Location(world, 0, 60, 4));
        Region region = view.getBuildProtection().orElseThrow();
        assertEquals(0, region.min().getBlockX());
        assertEquals(60, region.min().getBlockY());
        assertEquals(-3, region.min().getBlockZ());
        assertEquals(10, region.max().getBlockX());
        assertEquals(70, region.max().getBlockY());
        assertEquals(4, region.max().getBlockZ());
    }

    @Test
    void teamBaseQueriesDelegateToTheTeam() {
        Team team = mock(Team.class);
        when(team.isInBase(spot)).thenReturn(true);
        when(team.isInBuildProtArea(spot)).thenReturn(true);
        ApiTeam view = new ApiTeam(team);
        assertTrue(view.isInBase(spot));
        assertTrue(view.isInBuildProtection(spot));
    }

    @Test
    void regionContainsItsBlocksOnBothBordersInTheSameWorldOnly() {
        Region region = new Region(new Location(world, 4, 60, 4), new Location(world, 0, 70, 0));
        assertTrue(region.contains(new Location(world, 0, 60, 0)));
        assertTrue(region.contains(new Location(world, 4.9, 70.9, 4.9)));
        assertFalse(region.contains(new Location(world, 5, 65, 2)));
        assertFalse(region.contains(new Location(world, 2, 59, 2)));
        assertFalse(region.contains(new Location(mock(World.class), 2, 65, 2)));
    }

    @Test
    void regionKeepsCopiesOfItsCorners() {
        Location low = new Location(world, 0, 0, 0);
        Region region = new Region(low, new Location(world, 2, 2, 2));
        low.setX(100);
        assertEquals(0, region.min().getBlockX());
        region.min().setX(50);
        assertEquals(0, region.min().getBlockX());
    }
}
