package com.l299l.newbedwars.placeholder;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.placeholder.registry.PlaceholderRegistry;
import com.l299l.newbedwars.placeholder.registry.PlaceholderScope;
import com.l299l.newbedwars.placeholder.registry.RegistryDefaults;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.arena.team.TeamSelectorManager;
import com.l299l.newbedwars.player.PlayerManager;
import com.l299l.newbedwars.player.PlayerStats;
import com.l299l.newbedwars.utils.TeamColorId;
import net.kyori.adventure.text.Component;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class NewBedwarsExpansionTest {
    private String savedServerName;
    private Player player;
    private World world;
    private IArena arena;
    private NewBedwarsExpansion expansion;

    @BeforeEach
    void setUp() {
        RegistryDefaults.install();
        savedServerName = Properties.ServerName;
        Properties.ServerName = "&aMyNet";
        player = mock(Player.class);
        world = mock(World.class);
        when(player.getWorld()).thenReturn(world);
        arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn("castle");
        when(arena.getMaxPlayers()).thenReturn(8);
        when(arena.getActivePlayerCount()).thenReturn(3);
        when(arena.status()).thenReturn(GameStatus.playing);
        NewBedwars plugin = mock(NewBedwars.class);
        NewBedwars.plugin = plugin;
        expansion = new NewBedwarsExpansion(plugin);
    }

    @AfterEach
    void tearDown() {
        Properties.ServerName = savedServerName;
        NewBedwars.plugin = null;
    }

    @Test
    void serverPlaceholdersResolveWithoutAPlayerThroughTheRegistry() {
        assertEquals("§aMyNet", expansion.onPlaceholderRequest(null, "server_name"));
        assertEquals("§aMyNet", expansion.onPlaceholderRequest(null, "servername"));
        assertEquals("", expansion.onPlaceholderRequest(null, "arena"));
    }

    @Test
    void addonPlaceholdersAreAvailableInThePlaceholderApiExpansion() {
        Plugin owner = mock(Plugin.class);
        PlaceholderRegistry.get().register(owner, "zzAddonValue", PlaceholderScope.SERVER, ctx -> Component.text("hello"));
        try {
            assertEquals("hello", expansion.onPlaceholderRequest(player, "zz_addon_value"));
            assertEquals("hello", expansion.onPlaceholderRequest(null, "zzaddonvalue"));
        } finally {
            PlaceholderRegistry.get().unregisterAll(owner);
        }
        assertNull(expansion.onPlaceholderRequest(player, "zz_addon_value"));
    }

    @Test
    void arenaPlaceholdersUseTheArenaOfThePlayer() {
        try (MockedStatic<ArenaRegistry> registry = mockStatic(ArenaRegistry.class)) {
            registry.when(() -> ArenaRegistry.byWorld(world)).thenReturn(arena);
            assertEquals("castle", expansion.onPlaceholderRequest(player, "arena"));
            assertEquals("castle", expansion.onPlaceholderRequest(player, "map"));
            assertEquals("castle", expansion.onPlaceholderRequest(player, "arena_name"));
            assertEquals("8", expansion.onPlaceholderRequest(player, "max_players"));
            assertEquals("3", expansion.onPlaceholderRequest(player, "players"));
            assertEquals("playing", expansion.onPlaceholderRequest(player, "status"));
        }
    }

    @Test
    void theExpansionSwitchWinsOverTheRegistryOnNameClashes() {
        try (MockedStatic<ArenaRegistry> registry = mockStatic(ArenaRegistry.class)) {
            registry.when(() -> ArenaRegistry.byWorld(world)).thenReturn(null);
            assertEquals("lobby", expansion.onPlaceholderRequest(player, "status"));
            assertEquals("0", expansion.onPlaceholderRequest(player, "max_players"));
        }
    }

    @Test
    void unknownNamesStayUnresolved() {
        try (MockedStatic<ArenaRegistry> registry = mockStatic(ArenaRegistry.class)) {
            registry.when(() -> ArenaRegistry.byWorld(world)).thenReturn(null);
            assertNull(expansion.onPlaceholderRequest(player, "definitely_not_a_placeholder"));
        }
    }

    private Team blueTeam(String display) {
        Team team = mock(Team.class);
        when(team.getColor()).thenReturn(TeamColorId.BLUE);
        when(team.getDisplayName()).thenReturn(display);
        when(team.colored(anyString())).thenAnswer(i -> "\u00a79" + i.getArgument(0));
        return team;
    }

    @Test
    void teamColorIsTheSameInBothSpellings() {
        Team team = blueTeam("blue");
        when(arena.getTeam(player)).thenReturn(team);
        try (MockedStatic<ArenaRegistry> registry = mockStatic(ArenaRegistry.class)) {
            registry.when(() -> ArenaRegistry.byWorld(world)).thenReturn(arena);
            assertEquals("\u00a79", expansion.onPlaceholderRequest(player, "team_color"));
            assertEquals("\u00a79", expansion.onPlaceholderRequest(player, "teamColor"));
        }
    }

    @Test
    void teamPlaceholdersShowThePickedTeamWhileWaiting() {
        Team picked = blueTeam("blue");
        when(arena.getTeam(player)).thenReturn(null);
        when(arena.status()).thenReturn(GameStatus.waiting);
        when(arena.getTeams()).thenReturn(Map.of("blue", picked));
        TeamSelectorManager selector = mock(TeamSelectorManager.class);
        when(selector.enabled(arena)).thenReturn(true);
        when(selector.pickedTeam(player, arena)).thenReturn("blue");
        try (MockedStatic<ArenaRegistry> registry = mockStatic(ArenaRegistry.class);
             MockedStatic<TeamSelectorManager> manager = mockStatic(TeamSelectorManager.class)) {
            registry.when(() -> ArenaRegistry.byWorld(world)).thenReturn(arena);
            manager.when(TeamSelectorManager::get).thenReturn(selector);
            assertEquals("blue", expansion.onPlaceholderRequest(player, "team"));
            assertEquals("blue", expansion.onPlaceholderRequest(player, "team_name"));
            assertEquals("\u00a79", expansion.onPlaceholderRequest(player, "team_color"));
            assertEquals("\u00a79", expansion.onPlaceholderRequest(player, "teamColor"));
            assertEquals("B", expansion.onPlaceholderRequest(player, "team_short"));
            assertEquals("#5555FF", expansion.onPlaceholderRequest(player, "team_hex"));
            assertEquals("blue", expansion.onPlaceholderRequest(player, "team_colored").replaceAll("\u00a7.", ""));
        }
    }

    @Test
    void statsRatiosUseADecimalPointInEveryLocale() {
        PlayerManager players = mock(PlayerManager.class);
        UUID id = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(id);
        when(NewBedwars.plugin.getPlayerManager()).thenReturn(players);
        when(players.getStats(id)).thenReturn(new PlayerStats(7, 3, 7, 3, 5, 0, 10));
        Locale saved = Locale.getDefault();
        Locale.setDefault(Locale.GERMANY);
        try (MockedStatic<ArenaRegistry> registry = mockStatic(ArenaRegistry.class)) {
            registry.when(() -> ArenaRegistry.byWorld(world)).thenReturn(null);
            assertEquals("2.3", expansion.onPlaceholderRequest(player, "stat_kd"));
            assertEquals("2.3", expansion.onPlaceholderRequest(player, "stat_wl"));
            assertEquals("1.7", expansion.onPlaceholderRequest(player, "stat_fkdr"));
        } finally {
            Locale.setDefault(saved);
        }
    }

    @Test
    void statsWorkForOfflinePlayers() {
        PlayerManager players = mock(PlayerManager.class);
        UUID id = UUID.randomUUID();
        PlayerStats stats = new PlayerStats(4, 1, 9, 3, 6, 2, 5);
        HashMap<UUID, PlayerStats> all = new HashMap<>();
        all.put(id, stats);
        when(NewBedwars.plugin.getPlayerManager()).thenReturn(players);
        when(players.getAllStats()).thenReturn(all);
        when(players.getStats(id)).thenReturn(stats);
        OfflinePlayer offline = mock(OfflinePlayer.class);
        when(offline.getUniqueId()).thenReturn(id);
        when(offline.isOnline()).thenReturn(false);
        OfflinePlayer unknown = mock(OfflinePlayer.class);
        when(unknown.getUniqueId()).thenReturn(UUID.randomUUID());

        assertEquals("4", expansion.onRequest(offline, "stat_wins"));
        assertEquals("3.0", expansion.onRequest(offline, "stat_kd"));
        assertEquals("2.0", expansion.onRequest(offline, "stat_fkdr"));
        assertEquals("", expansion.onRequest(unknown, "stat_wins"));
        assertEquals("", expansion.onRequest(offline, "kills"));
        assertEquals("\u00a7aMyNet", expansion.onRequest(offline, "server_name"));
        assertEquals("", expansion.onRequest(null, "stat_wins"));
    }

    @Test
    void streakAndPlaytimeStats() {
        PlayerManager players = mock(PlayerManager.class);
        UUID id = UUID.randomUUID();
        PlayerStats stats = new PlayerStats(4, 1, 9, 3, 6, 2, 5, 3, 7, 4500L, 1L, 2L);
        HashMap<UUID, PlayerStats> all = new HashMap<>();
        all.put(id, stats);
        when(NewBedwars.plugin.getPlayerManager()).thenReturn(players);
        when(players.getAllStats()).thenReturn(all);
        when(players.getStats(id)).thenReturn(stats);
        OfflinePlayer offline = mock(OfflinePlayer.class);
        when(offline.getUniqueId()).thenReturn(id);
        when(offline.isOnline()).thenReturn(false);

        assertEquals("3", expansion.onRequest(offline, "stat_win_streak"));
        assertEquals("7", expansion.onRequest(offline, "stat_best_win_streak"));
        assertEquals("4500", expansion.onRequest(offline, "stat_playtime"));
    }
}
