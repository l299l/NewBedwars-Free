package com.l299l.newbedwars.arena.join;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JoinRefusalTest {
    private Player player() {
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        return player;
    }

    @Test
    void aShownRefusalIsTakenOnce() {
        Player alice = player();
        assertFalse(JoinRefusal.take(alice));
        JoinRefusal.shown(alice.getUniqueId());
        assertTrue(JoinRefusal.take(alice));
        assertFalse(JoinRefusal.take(alice));
    }

    @Test
    void aPartyTakesTheRefusalOfAnyMemberAndClearsThemAll() {
        Player leader = player();
        Player first = player();
        Player second = player();
        JoinRefusal.shown(first.getUniqueId());
        JoinRefusal.shown(second.getUniqueId());

        assertTrue(JoinRefusal.takeAny(List.of(leader, first, second)));

        assertFalse(JoinRefusal.take(first));
        assertFalse(JoinRefusal.take(second));
        assertFalse(JoinRefusal.takeAny(List.of(leader)));
    }
}
