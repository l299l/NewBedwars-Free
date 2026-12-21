package com.l299l.newbedwars.config.data.json.arenas;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.Arena;
import com.l299l.newbedwars.arena.ArenaRegistry;
import org.bukkit.Server;
import org.bukkit.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;

import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ArenaDataJsonLoadFailureTest {
    private Server server;
    private World world;

    @BeforeEach
    void setUp() {
        NewBedwars.plugin = mock(NewBedwars.class);
        server = mock(Server.class);
        world = mock(World.class);
        when(NewBedwars.plugin.getServer()).thenReturn(server);
        when(NewBedwars.plugin.getLogger()).thenReturn(Logger.getAnonymousLogger());
        when(server.getWorld("Alpha_world")).thenReturn(world);
    }

    @AfterEach
    void tearDown() {
        NewBedwars.plugin = null;
    }

    @Test
    void displayIsDiscardedWhenLoadingFailsAfterTheArenaWasCreated() {
        try (MockedConstruction<Arena> built = mockConstruction(Arena.class,
                (arena, ctx) -> doThrow(new IllegalStateException("boom")).when(arena).enable());
             MockedStatic<ArenaRegistry> registry = mockStatic(ArenaRegistry.class)) {
            ArenaDataJson json = new ArenaDataJson(
                    "{\"arenaName\":\"Alpha\",\"worldName\":\"Alpha_world\",\"enabled\":true}");
            assertNull(json.arena);
            verify(built.constructed().get(0)).discardDisplay();
            registry.verify(() -> ArenaRegistry.unregister(any(String.class), any()));
        }
    }
}
