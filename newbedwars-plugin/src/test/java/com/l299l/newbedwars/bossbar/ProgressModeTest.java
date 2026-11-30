package com.l299l.newbedwars.bossbar;

import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProgressModeTest {
    @Test
    void parseIsCaseInsensitiveAndRejectsUnknown() {
        assertEquals(ProgressMode.PHASE, ProgressMode.parse(" phase "));
        assertEquals(ProgressMode.FIXED, ProgressMode.parse(null));
        assertNull(ProgressMode.parse("nope"));
    }

    @Test
    void fixedIsClamped() {
        assertEquals(1f, ProgressMode.FIXED.compute(5, null));
        assertEquals(0f, ProgressMode.FIXED.compute(Double.NaN, null));
        assertEquals(0.4f, ProgressMode.FIXED.compute(0.4, mock(IArena.class)), 0.0001f);
    }

    @Test
    void dynamicModesFollowTheArena() {
        IArena arena = mock(IArena.class);
        when(arena.getPhaseDuration()).thenReturn(200);
        when(arena.getPhaseTime()).thenReturn(50);
        when(arena.getWaitingTime()).thenReturn(10);
        when(arena.status()).thenReturn(GameStatus.starting);
        when(arena.getMinPlayers()).thenReturn(4);
        when(arena.getActivePlayerCount()).thenReturn(6);
        assertEquals(0.25f, ProgressMode.PHASE.compute(1, arena), 0.0001f);
        assertEquals(1f, ProgressMode.WAITING.compute(0, arena), 0.0001f);
        when(arena.getPhaseTime()).thenReturn(5);
        assertEquals(0.5f, ProgressMode.COUNTDOWN.compute(0, arena), 0.0001f);
        when(arena.status()).thenReturn(GameStatus.waiting);
        assertEquals(1f, ProgressMode.COUNTDOWN.compute(0, arena), 0.0001f);
    }
}
