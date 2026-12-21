package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.apiimpl.view.ApiArena;
import com.l299l.newbedwars.apiimpl.view.ApiTeam;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.team.Team;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ApiViewLifetimeTest {
    @AfterEach
    void tearDown() {
        ArenaRegistry.clear();
    }

    private static IArena arena(String name) {
        IArena arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn(name);
        return arena;
    }

    private static Team team(IArena arena, String name) {
        Team team = mock(Team.class);
        when(team.getName()).thenReturn(name);
        when(team.getArena()).thenReturn(arena);
        when(arena.getTeam(name)).thenReturn(team);
        return team;
    }

    @Test
    void anArenaViewIsValidWhileItsArenaIsTheRegisteredOne() {
        IArena arena = arena("A1");
        ArenaRegistry.register("A1", arena);
        assertTrue(new ApiArena(arena).isValid());
    }

    @Test
    void anArenaViewIsStaleAfterTheArenaWasUnregisteredOrReplacedByAReload() {
        IArena old = arena("A1");
        ArenaRegistry.register("A1", old);
        ApiArena view = new ApiArena(old);

        IArena replacement = arena("A1");
        ArenaRegistry.clear();
        assertFalse(view.isValid());
        ArenaRegistry.register("A1", replacement);

        assertFalse(view.isValid());
        assertTrue(new ApiArena(replacement).isValid());
        assertEquals(view, new ApiArena(replacement));
    }

    @Test
    void anArenaViewOfAnArenaThatWasNeverRegisteredIsInvalid() {
        assertFalse(new ApiArena(arena("Ghost")).isValid());
    }

    @Test
    void arenaViewsAreEqualByNameAndNotByIdentity() {
        IArena arena = arena("A1");
        assertEquals(new ApiArena(arena), new ApiArena(arena));
        assertEquals(new ApiArena(arena).hashCode(), new ApiArena(arena("A1")).hashCode());
        assertEquals(new ApiArena(arena), new ApiArena(arena("A1")));
        assertNotEquals(new ApiArena(arena), new ApiArena(arena("A2")));
    }

    @Test
    void teamViewsAreEqualByArenaNameAndTeamName() {
        IArena a1 = arena("A1");
        IArena a1Again = arena("A1");
        IArena a2 = arena("A2");
        ApiTeam red = new ApiTeam(team(a1, "Red"));
        assertEquals(red, new ApiTeam(team(a1Again, "Red")));
        assertEquals(red.hashCode(), new ApiTeam(team(a1Again, "Red")).hashCode());
        assertNotEquals(red, new ApiTeam(team(a1, "Blue")));
        assertNotEquals(red, new ApiTeam(team(a2, "Red")));
    }

    @Test
    void aTeamViewIsValidOnlyWhileItsArenaAndTheTeamAreLoaded() {
        IArena arena = arena("A1");
        Team team = team(arena, "Red");
        ApiTeam view = new ApiTeam(team);
        assertFalse(view.isValid());

        ArenaRegistry.register("A1", arena);
        assertTrue(view.isValid());

        when(arena.getTeam("Red")).thenReturn(null);
        assertFalse(view.isValid());

        when(arena.getTeam("Red")).thenReturn(team);
        ArenaRegistry.clear();
        assertFalse(view.isValid());
    }
}
