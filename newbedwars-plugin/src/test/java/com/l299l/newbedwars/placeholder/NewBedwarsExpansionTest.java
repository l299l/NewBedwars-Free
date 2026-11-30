package com.l299l.newbedwars.placeholder;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.placeholder.registry.PlaceholderRegistry;
import com.l299l.newbedwars.placeholder.registry.PlaceholderScope;
import com.l299l.newbedwars.placeholder.registry.RegistryDefaults;
import net.kyori.adventure.text.Component;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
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
}
