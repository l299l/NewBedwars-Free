package com.l299l.newbedwars.commands.bedwars.main;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.player.PlayerManager;
import com.l299l.newbedwars.player.PlayerProfile;
import com.l299l.newbedwars.text.RenderContext;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class LangCommandTest {
    private Messages messages;
    private PlayerManager players;
    private HashMap<UUID, PlayerProfile> profiles;
    private Player player;
    private LangCommand cmd;

    @BeforeEach
    void setUp() {
        messages = mock(Messages.class);
        players = mock(PlayerManager.class);
        profiles = new HashMap<>();
        when(players.getPlayers()).thenReturn(profiles);
        NewBedwars plugin = mock(NewBedwars.class);
        NewBedwars.plugin = plugin;
        when(plugin.getMessages()).thenReturn(messages);
        when(plugin.getPlayerManager()).thenReturn(players);
        player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getName()).thenReturn("Leo");
        when(player.hasPermission("newbedwars.bw.lang")).thenReturn(true);
        cmd = new LangCommand();
    }

    @AfterEach
    void tearDown() {
        NewBedwars.plugin = null;
    }

    @Test
    void unchangedLanguageIsNotSaved() {
        profiles.put(player.getUniqueId(), new PlayerProfile(player.getUniqueId(), "Leo", "pl", new HashMap<>()));
        cmd.perform(player, new String[]{"lang", "pl"}, null);
        verify(players, never()).updatePlayerLanguage(any(), any());
        verify(players, never()).save();
        verify(messages).send(eq(player), eq(Msg.LANGUAGE_CHANGED), any(RenderContext.class));
    }

    @Test
    void changeSavesOnceAndSecondChangeWithinCooldownIsRefused() {
        profiles.put(player.getUniqueId(), new PlayerProfile(player.getUniqueId(), "Leo", "en", new HashMap<>()));
        cmd.perform(player, new String[]{"lang", "pl"}, null);
        verify(players).updatePlayerLanguage("Leo", "pl");
        verify(players).save();

        cmd.perform(player, new String[]{"lang", "de"}, null);
        verify(messages).send(player, Msg.LANGUAGE_COOLDOWN);
        verify(players, times(1)).save();
    }

    @Test
    void cooldownExpiresAfterTwoSeconds() {
        UUID id = UUID.randomUUID();
        assertFalse(LangCommand.onCooldown(id, 1000));
        assertTrue(LangCommand.onCooldown(id, 2999));
        assertFalse(LangCommand.onCooldown(id, 3000));
    }
}
