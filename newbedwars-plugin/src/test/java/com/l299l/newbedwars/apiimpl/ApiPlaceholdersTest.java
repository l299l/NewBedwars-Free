package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.api.text.PlaceholderScope;
import com.l299l.newbedwars.apiimpl.adapter.ApiRegistrations;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.placeholder.registry.PlaceholderRegistry;
import com.l299l.newbedwars.placeholder.registry.RegistryDefaults;
import com.l299l.newbedwars.testsupport.TabText;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.text.TextRenderer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ApiPlaceholdersTest {
    private ApiRegistrations registrations;
    private ApiText text;
    private final List<Plugin> owners = new ArrayList<>();
    private Player player;

    @BeforeEach
    void setUp() {
        RegistryDefaults.install();
        registrations = new ApiRegistrations();
        text = new ApiText(registrations, new ApiMessages());
        player = mock(Player.class);
        when(player.getName()).thenReturn("Steve");
    }

    @AfterEach
    void tearDown() {
        for (Plugin o : owners) PlaceholderRegistry.get().unregisterAll(o);
    }

    private Plugin owner(String name) {
        Plugin owner = mock(Plugin.class);
        when(owner.getName()).thenReturn(name);
        owners.add(owner);
        return owner;
    }

    private String render(String template, Player viewer) {
        return TextOut.plain(TextRenderer.render(template, RenderContext.of(viewer)));
    }

    private void server(Plugin o, String name, Object value) {
        text.registerPlaceholder(o, name, PlaceholderScope.SERVER, (v, a, t) -> value);
    }

    @Test
    void namesAreValidated() {
        Plugin o = owner("Addon");
        for (String bad : new String[]{null, "", "a b", "x".repeat(49), "a-b", "{tag}", "/tag/", "ä"}) {
            assertThrows(IllegalArgumentException.class, () -> server(o, bad, "x"), String.valueOf(bad));
        }
        assertThrows(IllegalArgumentException.class, () -> text.registerPlaceholder(o, "okname", PlaceholderScope.SERVER, null));
        assertThrows(IllegalArgumentException.class, () -> server(null, "okname", "x"));
        server(o, "pholdertag", "x");
        assertThrows(IllegalArgumentException.class, () -> server(o, "pholdertag", "y"));
    }

    @Test
    void builtInsOfTheTabListScoreboardsAndBossBarsCannotBeShadowed() {
        Plugin o = owner("Addon");
        String[] tablist = {"player", "arena", "TeamColor", "bedsBroken", "server", "online"};
        String[] scoreboard = {"datetime", "date", "servername", "map", "status", "teams", "bed", "yourteam", "time", "gameTime", "PHASETIME"};
        String[] bossBar = {"server_name", "arena_name", "max_players", "players", "phase"};
        for (String[] group : new String[][]{tablist, scoreboard, bossBar}) {
            for (String name : group) {
                assertThrows(IllegalArgumentException.class, () -> server(o, name, "x"), name);
            }
        }
    }

    @Test
    void oneRegistrationWorksWithBothDelimiters() {
        server(owner("Addon"), "pholderboth", "[T]");
        assertEquals("a [T] [T]", render("a /pholderboth/ {pholderboth}", player));
        assertEquals("[T]", TabText.render("{pholderboth}", player, null, player));
    }

    @Test
    void resolverGetsViewerAndArenaAndNullViewer() {
        List<Object> seen = new ArrayList<>();
        text.registerPlaceholder(owner("Addon"), "pholderseen", PlaceholderScope.SERVER, (v, a, t) -> {
            seen.add(v);
            seen.add(a == null ? null : a.getName());
            return null;
        });
        IArena arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn("castle");
        assertEquals("", TabText.render("{pholderseen}", player, arena, player));
        assertEquals(player, seen.get(0));
        assertEquals("castle", seen.get(1));
        assertEquals("", render("/pholderseen/", null));
        assertNull(seen.get(2));
    }

    @Test
    void thrownPlaceholderRendersEmptyAndLogsOnce() {
        Logger log = Logger.getLogger("NewBedwars");
        List<LogRecord> records = new ArrayList<>();
        Handler handler = new Handler() {
            @Override
            public void publish(LogRecord r) {
                records.add(r);
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        log.addHandler(handler);
        try {
            text.registerPlaceholder(owner("Addon"), "pholderboom", PlaceholderScope.SERVER, (v, a, t) -> {
                throw new IllegalStateException("bad");
            });
            server(owner("Addon"), "pholderfine", "ok");
            assertEquals("a--ok", render("a-/pholderboom/-/pholderfine/", player));
            assertEquals("", render("/pholderboom/", player));
        } finally {
            log.removeHandler(handler);
        }
        assertEquals(1, records.size());
    }

    @Test
    void releasingAnOwnerRemovesOnlyItsPlaceholders() {
        Plugin a = owner("A");
        Plugin b = owner("B");
        server(a, "pholderone", "1");
        server(b, "pholdertwo", "2");
        assertEquals("1 2", render("/pholderone/ /pholdertwo/", player));
        registrations.releaseAll(a);
        assertFalse(PlaceholderRegistry.get().isRegistered("pholderone"));
        assertTrue(PlaceholderRegistry.get().isRegistered("pholdertwo"));
        server(a, "pholderone", "again");
        assertEquals("again", render("/pholderone/", player));
    }

    @Test
    void registeredPlaceholdersAreReachableThroughPlaceholderApiNames() {
        server(owner("Addon"), "pholderpapi", "v");
        assertTrue(PlaceholderRegistry.get().names().contains("pholderpapi"));
    }
}
