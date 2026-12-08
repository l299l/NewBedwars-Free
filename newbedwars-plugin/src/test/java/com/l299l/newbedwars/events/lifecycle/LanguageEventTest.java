package com.l299l.newbedwars.events.lifecycle;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.player.PlayerManager;
import com.l299l.newbedwars.player.PlayerProfile;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LanguageEventTest {
    private PlayerManager manager;
    private LanguageEvent listener;
    private Player player;
    private UUID id;

    @BeforeEach
    void setUp() {
        NewBedwars plugin = mock(NewBedwars.class);
        NewBedwars.plugin = plugin;
        manager = new PlayerManager();
        when(plugin.getPlayerManager()).thenReturn(manager);
        listener = new LanguageEvent(plugin);
        id = UUID.randomUUID();
        player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(id);
        when(player.getName()).thenReturn("Steve");
        when(player.locale()).thenReturn(Locale.ENGLISH);
        when(player.hasPlayedBefore()).thenReturn(false);
    }

    @AfterEach
    void tearDown() {
        NewBedwars.plugin = null;
    }

    private void join() {
        listener.onJoin(new PlayerJoinEvent(player, (Component) null));
    }

    @Test
    void newPlayerGetsProfile() {
        join();
        PlayerProfile profile = manager.getPlayer(id);
        assertNotNull(profile);
        assertNotNull(profile.language());
    }

    @Test
    void existingProfileKeptWhenNotPlayedBefore() {
        Map<String, List<String>> fastBuy = Map.of("Armor", List.of("x"));
        PlayerProfile existing = new PlayerProfile(id, "Steve", "pl", fastBuy);
        manager.addPlayer(existing);
        join();
        assertSame(existing, manager.getPlayer(id));
        assertEquals("pl", manager.getPlayer(id).language());
    }

    @Test
    void nullLanguageFilledOnly() {
        Map<String, List<String>> fastBuy = Map.of("Armor", List.of("x"));
        manager.addPlayer(new PlayerProfile(id, "Steve", null, fastBuy));
        join();
        PlayerProfile profile = manager.getPlayer(id);
        assertNotNull(profile.language());
        assertEquals(fastBuy, profile.fastBuyPerCategory());
    }
}
