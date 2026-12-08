package com.l299l.newbedwars.config.data.json;

import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.config.data.json.arenas.ArenaDataManager;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ArenaUnloadDisplayTest {
    @AfterEach
    void tearDown() {
        ArenaRegistry.clear();
    }

    @Test
    void unloadingAnArenaDiscardsItsDisplayState() {
        World world = mock(World.class);
        when(world.getName()).thenReturn("castle_world");
        when(world.getUID()).thenReturn(UUID.randomUUID());
        when(world.getPlayers()).thenReturn(List.of());
        IArena arena = mock(IArena.class);
        when(arena.getArenaWorld()).thenReturn(world);
        ArenaRegistry.register("Castle", arena);
        ArenaRegistry.bindWorld(world, arena);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getWorld(world.getUID())).thenReturn(world);
            bukkit.when(() -> Bukkit.unloadWorld(world, false)).thenReturn(true);
            assertEquals("castle_world", new ArenaDataManager().unloadArena("Castle"));
        }
        verify(arena).discardDisplay();
        assertNull(ArenaRegistry.byName("Castle"));
    }
}
