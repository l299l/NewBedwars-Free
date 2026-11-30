package com.l299l.newbedwars.apiimpl;

import com.google.gson.JsonObject;
import com.l299l.newbedwars.api.NewBedwarsAPI;
import com.l299l.newbedwars.api.view.GeneratorKind;
import com.l299l.newbedwars.arena.generators.Generator;
import com.l299l.newbedwars.arena.generators.GeneratorType;
import com.l299l.newbedwars.display.TeamStyles;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.utils.TeamColorId;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.apiimpl.view.ApiArena;
import com.l299l.newbedwars.apiimpl.view.ApiTeam;
import com.l299l.newbedwars.api.view.ArenaState;
import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.TeamView;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.arena.team.Team;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicesManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ApiViewsTest {
    private IArena arena;
    private Team red;
    private final NewBedwarsApiImpl api = new NewBedwarsApiImpl();

    @BeforeEach
    void setUp() {
        arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn("A1");
        red = new Team(TeamColorId.RED, "Red", arena);
        HashMap<String, Team> teams = new HashMap<>();
        teams.put("Red", red);
        when(arena.getTeams()).thenReturn(teams);
        when(arena.getTeam("Red")).thenReturn(red);
        when(arena.getSpectators()).thenReturn(new ArrayList<>());
        ArenaRegistry.register("A1", arena);
    }

    @AfterEach
    void tearDown() {
        ArenaRegistry.clear();
    }

    @Test
    void stateMapsEveryGameStatus() {
        for (GameStatus status : GameStatus.values()) {
            when(arena.status()).thenReturn(status);
            assertEquals(ArenaState.valueOf(status.name().toUpperCase()), new ApiArena(arena).getState());
        }
    }

    @Test
    void arenaExposesBasicData() {
        World world = mock(World.class);
        when(arena.getArenaWorld()).thenReturn(world);
        when(arena.isEnabled()).thenReturn(true);
        when(arena.getMinPlayers()).thenReturn(2);
        when(arena.getMaxInTeam()).thenReturn(4);
        when(arena.getGameTime()).thenReturn(90);
        when(arena.getCurrentGamePhase()).thenReturn("Diamond 2");
        ArenaView view = new ApiArena(arena);
        assertEquals("A1", view.getName());
        assertTrue(view.isEnabled());
        assertSame(world, view.getWorld());
        assertEquals(2, view.getMinPlayers());
        assertEquals(4, view.getMaxInTeam());
        assertEquals(90, view.getGameTime());
        assertEquals("Diamond 2", view.getCurrentPhase());
    }

    @Test
    void playersAreResolvedFromUuids() {
        UUID online = UUID.randomUUID();
        UUID offline = UUID.randomUUID();
        Player player = mock(Player.class);
        when(arena.getPlayers()).thenReturn(Set.of(online, offline));
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(online)).thenReturn(player);
            bukkit.when(() -> Bukkit.getPlayer(offline)).thenReturn(null);
            assertEquals(List.of(player), new ApiArena(arena).getPlayers());
        }
    }

    @Test
    void setupPlayersAndTheirArenaAreExposed() {
        UUID admin = UUID.randomUUID();
        UUID gone = UUID.randomUUID();
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(admin);
        Player other = mock(Player.class);
        when(other.getUniqueId()).thenReturn(UUID.randomUUID());
        ArrayList<UUID> setup = new ArrayList<>(List.of(admin, gone));
        when(arena.getPlayersOnSetup()).thenReturn(setup);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(admin)).thenReturn(player);
            bukkit.when(() -> Bukkit.getPlayer(gone)).thenReturn(null);
            assertEquals(List.of(player), new ApiArena(arena).getSetupPlayers());
            assertEquals("A1", api.getSetupArena(player).orElseThrow().getName());
            assertTrue(api.getSetupArena(other).isEmpty());
            assertEquals(Set.of(player), api.getSetupPlayers().keySet());
            assertEquals("A1", api.getSetupPlayers().get(player).getName());
        }
    }

    @Test
    void quickVoidAndBedAreNullUntilConfigured() {
        when(arena.getQuickVoidY()).thenReturn(null);
        assertNull(new ApiArena(arena).getQuickVoidY());
        when(arena.getQuickVoidY()).thenReturn(-40);
        assertEquals(-40, new ApiArena(arena).getQuickVoidY());
        TeamView team = new ApiArena(arena).getTeam("Red").orElseThrow();
        assertNull(team.getBed());
        Location bed = mock(Location.class);
        red.setTeamBed(bed);
        assertSame(bed, team.getBed());
    }

    @Test
    void teamViewReflectsTeamAndNullBedIsNotDestroyed() {
        Optional<TeamView> team = new ApiArena(arena).getTeam("Red");
        assertTrue(team.isPresent());
        assertEquals("Red", team.get().getName());
        assertEquals(ChatColor.RED, team.get().getColor());
        assertFalse(team.get().isBedDestroyed());
        assertTrue(team.get().getPlayers().isEmpty());
        assertTrue(new ApiArena(arena).getTeam("Nope").isEmpty());
        assertEquals(1, new ApiArena(arena).getTeams().size());
    }

    @Test
    void teamViewColorsNamesAndShortName() {
        TeamView view = new ApiTeam(red);
        assertEquals(NamedTextColor.RED, view.getTextColor());
        assertEquals("RED", view.getColorId());
        assertEquals("R", view.getShortName());
        assertEquals("Red", TextOut.plain(view.getDisplayNameComponent()));
        assertEquals(NamedTextColor.RED, view.getDisplayNameComponent().color());
        assertEquals(ChatColor.RED, view.getColor());
    }

    @Test
    void teamViewFollowsTeamsYmlStylesAndDisplayName() {
        TeamStyles.load(YamlConfiguration.loadConfiguration(new StringReader("""
                Teams:
                  RED:
                    Color: "#FF8800"
                    Short: "Rd"
                """)), Logger.getAnonymousLogger());
        try {
            red.setDisplayName("Crimson");
            TeamView view = new ApiTeam(red);
            assertEquals("Crimson", view.getDisplayName());
            assertEquals("Rd", view.getShortName());
            assertEquals(TextColor.color(0xFF8800), view.getTextColor());
            assertEquals("RED", view.getColorId());
            assertEquals(ChatColor.RED, view.getColor());
        } finally {
            TeamStyles.reset();
        }
    }

    @Test
    void teamViewPlayersAreACopy() {
        Player player = mock(Player.class);
        red.addPlayer(player);
        TeamView view = new ApiTeam(red);
        view.getPlayers().clear();
        assertEquals(1, red.getPlayers().size());
    }

    @Test
    void gamePlayerViewReflectsStats() {
        UUID id = UUID.randomUUID();
        GamePlayer gp = mock(GamePlayer.class);
        Player player = mock(Player.class);
        when(gp.getPlayer()).thenReturn(player);
        when(gp.getTeam()).thenReturn(red);
        when(gp.getKills()).thenReturn(3);
        when(gp.getFinalKills()).thenReturn(1);
        when(gp.getDeaths()).thenReturn(2);
        when(gp.getBedsBroken()).thenReturn(1);
        when(arena.getPlayer(id)).thenReturn(gp);
        var view = new ApiArena(arena).getGamePlayer(id).orElseThrow();
        assertSame(player, view.getPlayer());
        assertEquals("Red", view.getTeam().orElseThrow().getName());
        assertEquals(3, view.getKills());
        assertEquals(1, view.getFinalKills());
        assertEquals(2, view.getDeaths());
        assertEquals(1, view.getBedsBroken());
        assertTrue(new ApiArena(arena).getGamePlayer(UUID.randomUUID()).isEmpty());
    }

    @Test
    void gamePlayerWithoutTeamHasEmptyTeam() {
        UUID id = UUID.randomUUID();
        GamePlayer gp = mock(GamePlayer.class);
        when(arena.getPlayer(id)).thenReturn(gp);
        assertTrue(new ApiArena(arena).getGamePlayer(id).orElseThrow().getTeam().isEmpty());
    }

    @Test
    void apiFindsArenasByNameWorldAndPlayer() {
        World world = mock(World.class);
        Player inArena = mock(Player.class);
        Player spectator = mock(Player.class);
        Player outsider = mock(Player.class);
        ArenaRegistry.bindWorld(world, arena);
        when(arena.isPlayerInArena(inArena)).thenReturn(true);
        when(arena.isPlayerInArena(spectator)).thenReturn(false);
        when(arena.isPlayerInArena(outsider)).thenReturn(false);
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(spectator)));

        assertEquals("A1", api.getArena("A1").orElseThrow().getName());
        assertTrue(api.getArena("missing").isEmpty());
        assertEquals("A1", api.getArena(world).orElseThrow().getName());
        assertEquals("A1", api.getArena(inArena).orElseThrow().getName());
        assertEquals("A1", api.getArena(spectator).orElseThrow().getName());
        assertTrue(api.getArena(outsider).isEmpty());
        assertEquals(1, api.getArenas().size());
    }

    @Test
    void viewsOfTheSameArenaAreEqual() {
        assertEquals(new ApiArena(arena), new ApiArena(arena));
        assertEquals(new ApiTeam(red), new ApiTeam(red));
    }

    @Test
    void getReadsTheRegisteredService() {
        ServicesManager services = mock(ServicesManager.class);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getServicesManager).thenReturn(services);
            assertThrows(IllegalStateException.class, NewBedwarsAPI::get);
            when(services.load(NewBedwarsAPI.class)).thenReturn(api);
            assertSame(api, NewBedwarsAPI.get());
        }
    }

    @Test
    void generatorsAreExposedByKind() {
        var diamond = mock(Generator.class);
        when(diamond.getType()).thenReturn(GeneratorType.DIAMOND);
        var location = mock(Location.class);
        when(location.clone()).thenReturn(location);
        when(diamond.getLocation()).thenReturn(location);
        when(arena.getGenerators()).thenReturn(List.of(diamond));
        var generators = new ApiArena(arena).getGenerators();
        assertEquals(1, generators.size());
        assertEquals(GeneratorKind.DIAMOND, generators.get(0).getKind());
        assertSame(location, generators.get(0).getLocation());
    }

    @Test
    void unknownUpgradeAndMissingUpgradesGiveLevelZero() {
        assertEquals(0, new ApiTeam(red).getUpgradeLevel("SHARPNESS"));
        assertEquals(0, new ApiTeam(red).getUpgradeLevel("NOT_AN_UPGRADE"));
    }

    @Test
    void extraDataOfArenaAndTeamIsSeparatePerAddon() {
        var addon = mock(Plugin.class);
        when(addon.getName()).thenReturn("MyAddon");
        var json = new JsonObject();
        when(arena.getExtra()).thenReturn(json);
        try (MockedStatic<Bukkit> ignored = mockStatic(Bukkit.class)) {

            assertEquals(5, new ApiArena(arena).getExtra(addon).getInt("x", 5));
        }
        assertEquals("d", new ApiTeam(red).getExtra(addon).getString("x", "d"));
    }

    @Test
    void generatorConfigAndGamePhasesComeFromTheArenaIds() {
        when(arena.getGeneratorsLevelingId()).thenReturn("fast");
        when(arena.getGamePhasesId()).thenReturn("quick");
        assertEquals("fast", new ApiArena(arena).getGeneratorConfig());
        assertEquals("quick", new ApiArena(arena).getGamePhases());
        when(arena.getGeneratorsLevelingId()).thenReturn(null);
        when(arena.getGamePhasesId()).thenReturn(null);
        assertNull(new ApiArena(arena).getGeneratorConfig());
        assertNull(new ApiArena(arena).getGamePhases());
    }
}
