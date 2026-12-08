package com.l299l.newbedwars.placeholder;

import com.l299l.newbedwars.NewBedwars;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PapiTextErrorTest {
    private final List<LogRecord> records = new ArrayList<>();

    @BeforeEach
    void setUp() {
        NewBedwars plugin = mock(NewBedwars.class);
        Logger logger = Logger.getLogger("PapiTextErrorTest");
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                records.add(record);
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });
        when(plugin.getLogger()).thenReturn(logger);
        NewBedwars.plugin = plugin;
        PapiText.resetReported();
        PapiText.use((p, text) -> {
            throw new IllegalStateException("broken expansion");
        });
    }

    @AfterEach
    void tearDown() {
        PapiText.disable();
        NewBedwars.plugin = null;
    }

    private long warnings() {
        return records.stream().filter(r -> r.getLevel() == Level.WARNING).count();
    }

    @Test
    void aFailingExpansionIsLoggedOncePerIdentifierAndTheTextStaysRaw() {
        Player player = mock(Player.class);
        assertEquals("Hi %foo_bar%", PapiText.apply(player, "Hi %foo_bar%"));
        assertEquals("Hi %foo_bar%", PapiText.applyRaw(player, "Hi %foo_bar%"));
        assertEquals("Hi %foo_bar%", PapiText.applyServerWide("Hi %foo_bar%"));
        assertEquals(1, warnings());
        assertEquals("%other_x%", PapiText.apply(player, "%other_x%"));
        assertEquals(2, warnings());
    }
}
