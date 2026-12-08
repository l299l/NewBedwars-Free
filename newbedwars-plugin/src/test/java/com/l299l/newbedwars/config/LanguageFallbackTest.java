package com.l299l.newbedwars.config;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.config.properties.LangMessages;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.player.PlayerManager;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LanguageFallbackTest {
    private NewBedwars plugin;
    private PlayerManager players;
    private Player player;

    @BeforeEach
    void setUp() {
        plugin = mock(NewBedwars.class);
        NewBedwars.plugin = plugin;
        players = mock(PlayerManager.class);
        when(plugin.getPlayerManager()).thenReturn(players);
        when(plugin.getLangMessages()).thenReturn(mock(LangMessages.class));
        player = mock(Player.class);
        when(player.getName()).thenReturn("Steve");
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        Properties.DefaultLanguage = "pl";
    }

    @AfterEach
    void tearDown() {
        NewBedwars.plugin = null;
        Languages.reset();
        Properties.DefaultLanguage = "en";
        Properties.UseClientLocale = false;
    }

    @Test
    void playerWithoutAProfileGetsTheConfiguredDefaultLanguage() {
        Messages messages = new Messages(plugin, null);
        assertEquals("pl", messages.languageCode(player));
    }

    @Test
    void fullLocaleTagBeatsTheBareLanguage() {
        Languages.set(List.of("en", "pt", "pt_br"));
        assertEquals("pt_br", Languages.forLocale(Locale.forLanguageTag("pt-BR")));
        assertEquals("pt", Languages.forLocale(Locale.forLanguageTag("pt-PT")));
        assertEquals("pt", Languages.forLocale(Locale.forLanguageTag("pt")));
    }

    @Test
    void localeWithoutAnyMatchGivesNull() {
        assertEquals(null, Languages.forLocale(Locale.forLanguageTag("ja-JP")));
    }
}
