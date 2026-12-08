package com.l299l.newbedwars.placeholder.registry;

import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextOut;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class PlaceholderRegistryTest {
    private PlaceholderRegistry registry;
    private RenderContext ctx;
    private Plugin owner;

    @BeforeEach
    void setUp() {
        registry = new PlaceholderRegistry();
        registry.register("maxPlayers", PlaceholderScope.SERVER, c -> 8);
        ctx = RenderContext.of(mock(Player.class));
        owner = mock(Plugin.class);
    }

    private String value(String name, RenderContext c) {
        return registry.resolve(name, c).map(TextOut::plain).orElse(null);
    }

    @Test
    void namesAreCanonical() {
        assertEquals("8", value("max_players", ctx));
        assertEquals("8", value("MAXPLAYERS", ctx));
        assertTrue(registry.names().contains("maxplayers"));
        assertEquals(Optional.empty(), registry.resolve("nope", ctx));
    }

    @Test
    void aliasesResolveToTheTarget() {
        registry.alias("cap", "maxPlayers");
        assertEquals("8", value("cap", ctx));
        assertTrue(registry.isBuiltIn("cap"));
        assertThrows(IllegalArgumentException.class, () -> registry.alias("x", "missing"));
        assertThrows(IllegalArgumentException.class, () -> registry.alias("cap", "maxPlayers"));
    }

    @Test
    void addonsRegisterAndUnregister() {
        registry.register(owner, "mine", PlaceholderScope.SERVER, c -> "&aok");
        assertEquals("ok", value("mine", ctx));
        assertFalse(registry.isBuiltIn("mine"));
        assertThrows(IllegalArgumentException.class, () -> registry.register(owner, "Mine", PlaceholderScope.SERVER, c -> "x"));
        registry.unregisterAll(owner);
        assertEquals(Optional.empty(), registry.resolve("mine", ctx));
        assertEquals("8", value("maxplayers", ctx));
    }

    @Test
    void addonsCannotShadowBuiltInsOrReservedNames() {
        registry.reserve("teams");
        assertThrows(IllegalArgumentException.class, () -> registry.register(owner, "max_players", PlaceholderScope.SERVER, c -> "x"));
        assertThrows(IllegalArgumentException.class, () -> registry.register(owner, "teams", PlaceholderScope.SERVER, c -> "x"));
        assertThrows(IllegalArgumentException.class, () -> registry.register(owner, "bad name", PlaceholderScope.SERVER, c -> "x"));
        assertThrows(IllegalArgumentException.class, () -> registry.register("maxplayers", PlaceholderScope.SERVER, c -> "x"));
    }

    @Test
    void exceptionsAreLoggedOnceAndRenderEmpty() {
        List<LogRecord> records = new ArrayList<>();
        Logger log = Logger.getLogger("NewBedwars");
        Handler handler = new Handler() {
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
        };
        log.addHandler(handler);
        try {
            registry.register(owner, "boom", PlaceholderScope.SERVER, c -> {
                throw new IllegalStateException("x");
            });
            assertEquals("", value("boom", ctx));
            assertEquals("", value("boom", ctx));
            assertEquals(1, records.size());
        } finally {
            log.removeHandler(handler);
        }
    }

    @Test
    void missingScopeRequirementYieldsEmpty() {
        registry.register("p", PlaceholderScope.PLAYER, c -> "player");
        registry.register("a", PlaceholderScope.ARENA, c -> "arena");
        registry.register("t", PlaceholderScope.TEAM, c -> "team");
        RenderContext none = RenderContext.server();
        assertEquals("", value("p", none));
        assertEquals("", value("a", ctx));
        assertEquals("", value("t", ctx));
        assertEquals("player", value("p", ctx));
        assertEquals("arena", value("a", ctx.arena(mock(IArena.class))));
        assertEquals("team", value("t", ctx.team(mock(Team.class))));
    }

    @Test
    void resolverResultTypesAreNormalized() {
        registry.register("comp", PlaceholderScope.SERVER, c -> Component.text("c"));
        registry.register("nul", PlaceholderScope.SERVER, c -> null);
        registry.register("num", PlaceholderScope.SERVER, c -> 2.5);
        assertEquals("c", value("comp", ctx));
        assertEquals("", value("nul", ctx));
        assertEquals("2.5", value("num", ctx));
    }
}
