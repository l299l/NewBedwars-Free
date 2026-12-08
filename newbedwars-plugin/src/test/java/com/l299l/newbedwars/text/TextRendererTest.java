package com.l299l.newbedwars.text;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.placeholder.PapiText;
import com.l299l.newbedwars.placeholder.registry.RegistryDefaults;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TextRendererTest {
    private Player viewer;
    private Messages messages;

    @BeforeEach
    void setUp() {
        RegistryDefaults.install();
        viewer = mock(Player.class);
        when(viewer.getName()).thenReturn("Viewer");
        NewBedwars plugin = mock(NewBedwars.class);
        messages = mock(Messages.class);
        when(plugin.getMessages()).thenReturn(messages);
        NewBedwars.plugin = plugin;
    }

    @AfterEach
    void tearDown() {
        NewBedwars.plugin = null;
        PapiText.disable();
        TextRenderer.miniMessageInPlaceholders(true);
    }

    private static String plain(Component c) {
        return TextOut.plain(c);
    }

    private static TextColor colorOf(Component c, String text) {
        if (c instanceof TextComponent t && t.content().contains(text) && c.color() != null) return c.color();
        for (Component child : c.children()) {
            TextColor found = colorOf(child, text);
            if (found != null) return found;
        }
        return null;
    }

    @Test
    void fastPathReturnsPlainText() {
        assertEquals(Component.text("Hello world 1.5"), TextRenderer.render("Hello world 1.5", RenderContext.of(viewer)));
        assertEquals(Component.empty(), TextRenderer.render("", RenderContext.of(viewer)));
        assertEquals(Component.empty(), TextRenderer.render((String) null, RenderContext.of(viewer)));
    }

    @Test
    void ownTokensUseBothDelimitersAndKeepUnknownOnes() {
        RenderContext ctx = RenderContext.of(viewer).with("Max_Players", 8).with("title", "&aHi");
        assertEquals("8 8 /foo/ {bar} Hi", plain(TextRenderer.render("/maxplayers/ {max_players} /foo/ {bar} /title/", ctx)));
        assertEquals(NamedTextColor.GREEN, colorOf(TextRenderer.render("/title/", ctx), "Hi"));
    }

    @Test
    void valuesCannotInjectTagsCodesOrPlaceholders() {
        PapiText.use((p, text) -> text.replace("%player_name%", "HACKED"));
        RenderContext ctx = RenderContext.of(viewer).withText("name", "<red>&c%player_name%</red>");
        Component out = TextRenderer.render("[/name/]", ctx);
        assertEquals("[<red>&c%player_name%</red>]", plain(out));
        assertEquals(null, colorOf(out, "red"));
        assertEquals("[<red>&c%player_name%</red>]", TextOut.plain(TextRenderer.render("[{name}]", ctx)));
    }

    @Test
    void valuesColorFollowsTheSurroundingStyle() {
        Component out = TextRenderer.render("&c[/n/]", RenderContext.of(viewer).withText("n", "x"));
        assertEquals(NamedTextColor.RED, colorOf(out, "x"));
    }

    @Test
    void langTokensExpandRawTextThenPlaceholders() {
        when(messages.rawText(any(), any(), eq("Greeting"))).thenReturn("&aHello /name/!");
        RenderContext ctx = RenderContext.of(viewer).withText("name", "Bob");
        Component out = TextRenderer.render("{lang:Greeting} and /lang:Greeting/", ctx);
        assertEquals("Hello Bob! and Hello Bob!", plain(out));
        assertEquals(NamedTextColor.GREEN, colorOf(out, "Hello"));
        assertEquals("", plain(TextRenderer.render("{lang:Missing}", ctx)));
    }

    @Test
    void renderByKeyUsesTheRawText() {
        when(messages.rawText(any(), any(), eq("Key"))).thenReturn("&bKey /v/");
        assertEquals("Key 3", plain(TextRenderer.render(new MessageKey("Key"), RenderContext.of(viewer).with("v", 3))));
        assertEquals("§bKey 3", TextRenderer.renderLegacy("&bKey /v/", RenderContext.of(viewer).with("v", 3)));
    }

    @Test
    void papiResolvesPerViewerKillerAndVictim() {
        Player killer = mock(Player.class);
        Player victim = mock(Player.class);
        when(killer.getName()).thenReturn("Killer");
        when(victim.getName()).thenReturn("Victim");
        PapiText.use((p, text) -> text.replace("%player_name%", p.getName()));
        RenderContext ctx = RenderContext.kill(viewer, victim, killer);
        assertEquals("Victim Killer Victim Viewer", plain(TextRenderer.render(
                "%player_name% %killer:player_name% %victim:player_name% %viewer:player_name%", ctx)));
        assertEquals("Viewer", plain(TextRenderer.render("%player_name%", RenderContext.of(viewer))));
        assertEquals("%killer:player_name%", plain(TextRenderer.render("%killer:player_name%", RenderContext.of(viewer))));
    }

    @Test
    void papiWithoutSubjectIsStrippedAndServerWideUsesNull() {
        PapiText.use((p, text) -> text.replace("%server_name%", p == null ? "Server" : "Player"));
        assertEquals("a  b", plain(TextRenderer.render("a %server_name% b", RenderContext.about(viewer, null))));
        assertEquals("a Server b", plain(TextRenderer.render("a %server_name% b", RenderContext.server())));
    }

    @Test
    void papiOutputIsRawTextFromOtherPlugins() {
        PapiText.use((p, text) -> text.replace("%x_y%", "<red>hi &ax"));
        Component on = TextRenderer.render("%x_y%", RenderContext.of(viewer));
        assertEquals("hi x", plain(on));
        assertEquals(NamedTextColor.GREEN, colorOf(on, "x"));
        TextRenderer.miniMessageInPlaceholders(false);
        Component off = TextRenderer.render("%x_y%", RenderContext.of(viewer));
        assertEquals("<red>hi x", plain(off));
        assertEquals(NamedTextColor.GREEN, colorOf(off, "x"));
    }

    @Test
    void papiColorOnlyOutputColorsTheFollowingText() {
        PapiText.use((p, text) -> text.replace("%c_hex%", "&x&f&f&0&0&0&0").replace("%c_sec%", "§x§0§0§f§f§0§0")
                .replace("%c_amp%", "&#0000ff").replace("%c_old%", "&e"));
        Component hex = TextRenderer.render("%c_hex%Nick", RenderContext.of(viewer));
        assertEquals(TextColor.color(0xff0000), colorOf(hex, "Nick"));
        Component sec = TextRenderer.render("%c_sec%Nick", RenderContext.of(viewer));
        assertEquals(TextColor.color(0x00ff00), colorOf(sec, "Nick"));
        Component amp = TextRenderer.render("%c_amp%Nick", RenderContext.of(viewer));
        assertEquals(TextColor.color(0x0000ff), colorOf(amp, "Nick"));
        Component old = TextRenderer.render("A: %c_old%Nick", RenderContext.of(viewer));
        assertEquals(NamedTextColor.YELLOW, colorOf(old, "Nick"));
    }

    @Test
    void papiIsNotCalledWhenDisabled() {
        assertEquals("%player_name%", plain(TextRenderer.render("%player_name%", RenderContext.of(viewer))));
    }

    @Test
    void contextValuesOverrideRegistry() {
        RenderContext ctx = RenderContext.of(viewer).withText("player", "Override");
        assertEquals("Override", plain(TextRenderer.render("{player}", ctx)));
        assertEquals("Viewer", plain(TextRenderer.render("{player}", RenderContext.of(viewer))));
        assertTrue(TextRenderer.miniMessageInPlaceholders());
    }
}
