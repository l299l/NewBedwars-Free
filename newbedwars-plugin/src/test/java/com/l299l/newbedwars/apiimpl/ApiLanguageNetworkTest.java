package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.config.Languages;
import com.l299l.newbedwars.player.PlayerManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ApiLanguageNetworkTest {
    private MockedStatic<Bukkit> bukkit;
    private PlayerManager players;

    @BeforeEach
    void setUp() {
        bukkit = mockStatic(Bukkit.class);
        bukkit.when(Bukkit::isPrimaryThread).thenReturn(true);
        NewBedwars.plugin = mock(NewBedwars.class);
        players = mock(PlayerManager.class);
        when(NewBedwars.plugin.getPlayerManager()).thenReturn(players);
    }

    @AfterEach
    void tearDown() {
        NewBedwars.plugin = null;
        bukkit.close();
    }

    @Test
    void setLanguageSavesKnownCodesOnly() {
        NewBedwarsApiImpl api = new NewBedwarsApiImpl();
        Player player = mock(Player.class);
        when(player.getName()).thenReturn("Steve");
        assertFalse(api.setLanguage(player, "xx"));
        assertTrue(api.setLanguage(player, "PL"));
        verify(players).updatePlayerLanguage("Steve", "pl");
        verify(players).save();
        assertEquals(Languages.codes(), api.getLanguages());
    }

    @Test
    void networkArenaLookupIsEmptyWithoutANetwork() {
        assertTrue(new NewBedwarsApiImpl().getNetworkArena("game-1", "A1").isEmpty());
    }
}
