package com.l299l.newbedwars.arena.join;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.game.JoinResult;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.gamerules.Gamerules;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.parties.PartyManager;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ArenaJoinRefusalTest {
    private Messages messages;
    private IArena arena;
    private Player player;

    @BeforeEach
    void setUp() {
        NewBedwars plugin = mock(NewBedwars.class);
        messages = mock(Messages.class);
        PartyManager parties = mock(PartyManager.class);
        when(plugin.getMessages()).thenReturn(messages);
        when(plugin.getPartyManager()).thenReturn(parties);
        NewBedwars.plugin = plugin;
        arena = mock(IArena.class);
        when(arena.isEnabled()).thenReturn(true);
        when(arena.status()).thenReturn(GameStatus.waiting);
        when(arena.getGamerules()).thenReturn(new Gamerules());
        player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
    }

    @AfterEach
    void tearDown() {
        NewBedwars.plugin = null;
    }

    @Test
    void theGenericRefusalIsShownWhenNoAddonSaidWhy() {
        when(arena.join(player)).thenReturn(false);

        assertEquals(JoinResult.FULL, ArenaJoinService.joinArena(player, arena));

        verify(messages).send(player, Msg.ARENA_IS_FULL_ERROR);
    }

    @Test
    void anAddonsCancelMessageReplacesTheGenericRefusal() {
        when(arena.join(player)).thenAnswer(inv -> {
            JoinRefusal.shown(player.getUniqueId());
            return false;
        });

        ArenaJoinService.joinArena(player, arena);

        verify(messages, never()).send(any(Player.class), eq(Msg.ARENA_IS_FULL_ERROR));
    }

    private static <T> T eq(T value) {
        return org.mockito.ArgumentMatchers.eq(value);
    }
}
