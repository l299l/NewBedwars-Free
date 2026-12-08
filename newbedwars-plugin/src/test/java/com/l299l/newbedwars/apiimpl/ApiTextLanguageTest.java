package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.config.Languages;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.player.PlayerManager;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ApiTextLanguageTest {
    @AfterEach
    void tearDown() {
        NewBedwars.plugin = null;
        Languages.reset();
        Properties.DefaultLanguage = "en";
    }

    @Test
    void playerWithoutAProfileGetsTheConfiguredDefaultLanguage() {
        NewBedwars plugin = mock(NewBedwars.class);
        NewBedwars.plugin = plugin;
        when(plugin.getPlayerManager()).thenReturn(mock(PlayerManager.class));
        Properties.DefaultLanguage = "pl";
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        assertEquals("pl", ApiText.languageOf(player));
    }
}
