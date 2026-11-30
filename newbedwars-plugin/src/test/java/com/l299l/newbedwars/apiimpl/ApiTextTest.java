package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.text.PlaceholderScope;
import com.l299l.newbedwars.apiimpl.adapter.ApiRegistrations;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.placeholder.registry.PlaceholderRegistry;
import com.l299l.newbedwars.placeholder.registry.RegistryDefaults;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextRenderer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ApiTextTest {
    private ApiRegistrations registrations;
    private ApiMessages messages;
    private ApiText text;
    private Plugin owner;
    private Messages pluginMessages;

    @BeforeEach
    void setUp() {
        RegistryDefaults.install();
        registrations = new ApiRegistrations();
        messages = new ApiMessages();
        text = new ApiText(registrations, messages);
        owner = mock(Plugin.class);
        when(owner.getName()).thenReturn("Addon");
        NewBedwars.plugin = mock(NewBedwars.class);
        pluginMessages = mock(Messages.class);
        when(NewBedwars.plugin.getMessages()).thenReturn(pluginMessages);
    }

    @AfterEach
    void tearDown() {
        PlaceholderRegistry.get().unregisterAll(owner);
        NewBedwars.plugin = null;
    }

    @Test
    void parseMixesMiniMessageAndLegacyCodes() {
        assertTrue(text.legacy(text.parse("<red>hi</red>&a!")).startsWith("§chi"));
        assertTrue(text.legacy(text.parse("<red>hi</red>&a!")).endsWith("§a!"));
        assertEquals("hi!", text.plain(text.parse("&chi<green>!")));
        assertEquals(Component.empty(), text.parse(null));
    }

    @Test
    void legacyAndPlainHandleNull() {
        assertEquals("", text.legacy(null));
        assertEquals("", text.plain(null));
        assertEquals("§chi", text.legacy(Component.text("hi", NamedTextColor.RED)));
        assertEquals("hi", text.plain(Component.text("hi", NamedTextColor.RED)));
    }

    @Test
    void registeredPlaceholderRendersInTemplatesAndComponentsAreKept() {
        text.registerPlaceholder(owner, "apitextmine", PlaceholderScope.SERVER, (viewer, arena, team) -> Component.text("X", NamedTextColor.GREEN));
        assertTrue(text.legacy(text.render(null, "/apitextmine/!")).startsWith("§aX"));
        assertEquals("X!", text.plain(text.render(null, "/apitextmine/!")));
        assertEquals("X!", text.plain(text.render(null, "{apitextmine}!")));
    }

    @Test
    void stringAndNumberResultsAreParsedOrPlain() {
        text.registerPlaceholder(owner, "apitextstr", PlaceholderScope.SERVER, (v, a, t) -> "<red>s");
        text.registerPlaceholder(owner, "apitextnum", PlaceholderScope.SERVER, (v, a, t) -> 42);
        text.registerPlaceholder(owner, "apitextnull", PlaceholderScope.SERVER, (v, a, t) -> null);
        assertEquals("§cs", text.legacy(text.render(null, "/apitextstr/")));
        assertEquals("42", text.plain(text.render(null, "/apitextnum/")));
        assertEquals("[]", text.plain(text.render(null, "[/apitextnull/]")));
    }

    @Test
    void resolverGetsTheViewerAndScopesAreHonoured() {
        AtomicReference<Player> seen = new AtomicReference<>();
        text.registerPlaceholder(owner, "apitextplayer", PlaceholderScope.PLAYER, (v, a, t) -> {
            seen.set(v);
            return "ok";
        });
        assertEquals("", text.plain(text.render(null, "/apitextplayer/")));
        assertNull(seen.get());
    }

    @Test
    void registrationIsValidated() {
        assertThrows(IllegalArgumentException.class, () -> text.registerPlaceholder(null, "apitextv", PlaceholderScope.SERVER, (v, a, t) -> ""));
        assertThrows(IllegalArgumentException.class, () -> text.registerPlaceholder(owner, "bad name", PlaceholderScope.SERVER, (v, a, t) -> ""));
        assertThrows(IllegalArgumentException.class, () -> text.registerPlaceholder(owner, "apitextv", null, (v, a, t) -> ""));
        assertThrows(IllegalArgumentException.class, () -> text.registerPlaceholder(owner, "apitextv", PlaceholderScope.SERVER, null));
        assertThrows(IllegalArgumentException.class, () -> text.registerPlaceholder(owner, "player", PlaceholderScope.SERVER, (v, a, t) -> ""));
        text.registerPlaceholder(owner, "apitextdup", PlaceholderScope.SERVER, (v, a, t) -> "");
        assertThrows(IllegalArgumentException.class, () -> text.registerPlaceholder(owner, "APITEXTDUP", PlaceholderScope.SERVER, (v, a, t) -> ""));
    }

    @Test
    void placeholderIsRemovedWhenTheOwnerIsDisabled() {
        text.registerPlaceholder(owner, "apitextgone", PlaceholderScope.SERVER, (v, a, t) -> "here");
        text.registerPlaceholder(owner, "apitextgone2", PlaceholderScope.SERVER, (v, a, t) -> "here");
        assertTrue(PlaceholderRegistry.get().isRegistered("apitextgone"));
        assertEquals("here", text.plain(text.render(null, "/apitextgone/")));
        registrations.releaseAll(owner);
        assertFalse(PlaceholderRegistry.get().isRegistered("apitextgone"));
        assertFalse(PlaceholderRegistry.get().isRegistered("apitextgone2"));
        text.registerPlaceholder(owner, "apitextgone", PlaceholderScope.SERVER, (v, a, t) -> "again");
        assertEquals("again", text.plain(text.render(null, "/apitextgone/")));
    }

    @Test
    void aThrowingResolverRendersEmpty() {
        text.registerPlaceholder(owner, "apitextboom", PlaceholderScope.SERVER, (v, a, t) -> {
            throw new IllegalStateException("boom");
        });
        assertEquals("[]", text.plain(text.render(null, "[/apitextboom/]")));
    }

    @Test
    void addonLanguageTextsAreUsedByMessageWithComponentValues() {
        text.registerLanguage(owner, "en", Map.of("Hello", "Hello &a/player/&r!"));
        Component line = text.message(null, "Hello", Map.of("player", Component.text("<red>Bob")));
        assertEquals("Hello §a<red>Bob§r!", text.legacy(line));
        Component slashed = text.message(null, "Hello", Map.of("/player/", Component.text("Al")));
        assertEquals("Hello Al!", text.plain(slashed));
    }

    @Test
    void registerLanguageMergesAndReleases() {
        text.registerLanguage(owner, "en", Map.of("A", "1"));
        text.registerLanguage(owner, "en", Map.of("B", "2"));
        assertEquals("1", messages.find("en", "A"));
        assertEquals("2", messages.find("en", "B"));
        text.registerLanguage(owner, "en", Map.of("A", "3"));
        assertEquals("3", messages.find("en", "A"));
        assertEquals("2", messages.find("en", "B"));
        assertThrows(IllegalArgumentException.class, () -> text.registerLanguage(owner, "xx", Map.of()));
        registrations.releaseAll(owner);
        assertNull(messages.find("en", "A"));
    }

    @Test
    void unknownAddonKeyFallsThroughToTheLanguageFiles() {
        when(pluginMessages.render(eq(null), eq("FromFile"), any(RenderContext.class))).thenReturn(Component.text("file text"));
        assertEquals("file text", text.plain(text.message(null, "FromFile", null)));
        assertEquals(Component.empty(), text.message(null, null, null));
    }

    @Test
    void renderUsesTheSameEngineAsTheRenderer() {
        assertEquals(TextRenderer.render("<red>x /apitextnone/", RenderContext.server()), text.render(null, "<red>x /apitextnone/"));
    }
}
