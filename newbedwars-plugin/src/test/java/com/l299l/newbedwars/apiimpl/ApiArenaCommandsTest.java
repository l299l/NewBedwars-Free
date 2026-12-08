package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.api.game.ArenaCommandMode;
import com.l299l.newbedwars.config.properties.Properties;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class ApiArenaCommandsTest {

    private ArenaCommandMode savedMode;
    private List<String> savedCommands;

    @BeforeEach
    void setUp() {
        savedMode = Properties.ArenaCommandsMode;
        savedCommands = Properties.ArenaCommands;
    }

    @AfterEach
    void tearDown() {
        Properties.ArenaCommandsMode = savedMode;
        Properties.ArenaCommands = savedCommands;
    }

    @Test
    void exposesModeAndUnmodifiableList() {
        Properties.ArenaCommandsMode = ArenaCommandMode.WHITELIST;
        Properties.ArenaCommands = new ArrayList<>(List.of("spawn"));
        NewBedwarsApiImpl api = new NewBedwarsApiImpl();
        assertEquals(ArenaCommandMode.WHITELIST, api.getArenaCommandMode());
        assertEquals(List.of("spawn"), api.getArenaCommands());
        assertThrows(UnsupportedOperationException.class, () -> api.getArenaCommands().add("x"));
    }

    @Test
    void nullLineIsNotBlockedAndNullPlayerThrows() {
        Properties.ArenaCommandsMode = ArenaCommandMode.BLACKLIST;
        NewBedwarsApiImpl api = new NewBedwarsApiImpl();
        assertFalse(api.isCommandBlocked(mock(Player.class), null));
        assertThrows(NullPointerException.class, () -> api.isCommandBlocked(null, "/spawn"));
    }
}
