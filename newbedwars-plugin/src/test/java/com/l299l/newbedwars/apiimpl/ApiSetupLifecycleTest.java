package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.api.events.ArenaCreatedEvent;
import com.l299l.newbedwars.api.events.ArenaDeletedEvent;
import com.l299l.newbedwars.api.events.ArenaSetupEvent;
import com.l299l.newbedwars.api.events.PlayerLanguageChangeEvent;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.setup.SetupSessions;
import com.l299l.newbedwars.player.PlayerManager;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.when;

class ApiSetupLifecycleTest {
    private MockedStatic<Bukkit> bukkit;
    private PluginManager plugins;
    private IArena arena;
    private Player player;
    private final UUID id = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        bukkit = mockStatic(Bukkit.class);
        plugins = mock(PluginManager.class);
        bukkit.when(Bukkit::getPluginManager).thenReturn(plugins);
        bukkit.when(Bukkit::getServer).thenReturn(mock(Server.class));
        player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(id);
        bukkit.when(() -> Bukkit.getPlayer(id)).thenReturn(player);
        arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn("A1");
        when(arena.getPlayersOnSetup()).thenReturn(new ArrayList<>());
    }

    @AfterEach
    void tearDown() {
        bukkit.close();
    }

    private List<Event> fired() {
        ArgumentCaptor<Event> captor = ArgumentCaptor.forClass(Event.class);
        verify(plugins, atLeast(0)).callEvent(captor.capture());
        return captor.getAllValues();
    }

    @Test
    void enteringAndLeavingSetupFiresOnceEach() {
        SetupSessions.enter(arena, player);
        SetupSessions.enter(arena, player);
        SetupSessions.leave(arena, player);
        SetupSessions.leave(arena, player);
        List<Event> events = fired();
        assertEquals(2, events.size());
        ArenaSetupEvent start = (ArenaSetupEvent) events.get(0);
        assertEquals(ArenaSetupEvent.Stage.START, start.getStage());
        assertSame(player, start.getPlayer());
        assertEquals("A1", start.getArena().getName());
        assertEquals(ArenaSetupEvent.Stage.FINISH, ((ArenaSetupEvent) events.get(1)).getStage());
        assertEquals(0, arena.getPlayersOnSetup().size());
    }

    @Test
    void createdAndDeletedCarryTheArena() {
        ApiEvents.arenaCreated(arena);
        ApiEvents.arenaDeleted(arena);
        List<Event> events = fired();
        assertEquals("A1", ((ArenaCreatedEvent) events.get(0)).getArena().getName());
        assertEquals("A1", ((ArenaDeletedEvent) events.get(1)).getArena().getName());
    }

    @Test
    void languageChangeFiresOnlyWhenAnExistingLanguageChanges() {
        PlayerManager players = new PlayerManager();
        bukkit.when(() -> Bukkit.getPlayer("Steve")).thenReturn(player);
        players.identify(id, "Steve");
        players.updatePlayerLanguage("Steve", "en");
        players.updatePlayerLanguage("Steve", "en");
        players.updatePlayerLanguage("Steve", "pl");
        List<Event> events = fired();
        assertEquals(1, events.size());
        PlayerLanguageChangeEvent change = (PlayerLanguageChangeEvent) events.get(0);
        assertEquals("en", change.getOldLanguage());
        assertEquals("pl", change.getNewLanguage());
        assertSame(player, change.getPlayer());
    }
}
