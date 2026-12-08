package com.l299l.newbedwars.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.standard.StandardTags;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextParserTest {
    private static final LegacyComponentSerializer AMP = LegacyComponentSerializer.legacyAmpersand();

    @AfterEach
    void tearDown() {
        TextParser.bareHex(false);
    }

    private static String section(Component c) {
        return LegacyComponentSerializer.legacySection().serialize(c);
    }

    private static String plain(Component c) {
        return TextOut.plain(c);
    }

    private static TextColor colorAt(Component c, String text) {
        TextColor[] found = new TextColor[1];
        walk(c, TextColor.color(0xffffff), (node, color) -> {
            if (node instanceof TextComponent t && t.content().contains(text)) found[0] = color;
        });
        return found[0];
    }

    private static boolean decorated(Component c, String text, TextDecoration d) {
        boolean[] found = new boolean[1];
        walkDecor(c, false, d, (node, on) -> {
            if (node instanceof TextComponent t && t.content().contains(text)) found[0] = on;
        });
        return found[0];
    }

    private interface Visit<T> {
        void at(Component node, T state);
    }

    private static void walk(Component c, TextColor inherited, Visit<TextColor> v) {
        TextColor own = c.style().color() != null ? c.style().color() : inherited;
        v.at(c, own);
        for (Component child : c.children()) walk(child, own, v);
    }

    private static void walkDecor(Component c, boolean inherited, TextDecoration d, Visit<Boolean> v) {
        TextDecoration.State s = c.style().decoration(d);
        boolean own = s == TextDecoration.State.NOT_SET ? inherited : s == TextDecoration.State.TRUE;
        v.at(c, own);
        for (Component child : c.children()) walkDecor(child, own, d, v);
    }

    @Test
    void legacyOnlyTextMatchesTheLegacySerializer() {
        for (String s : new String[]{"&cHello", "&c&lBold &rplain &ax", "&l&oboth &9blue", "plain", "&7a &8b &fc",
                "&kobf&r&n under &m strike", "a & b &", "&zNope &c", "&4&l&nstack&r&bcyan"}) {
            assertEquals(section(AMP.deserialize(s)), section(TextParser.parse(s)), s);
        }
    }

    @Test
    void sectionCodesAreAcceptedToo() {
        assertEquals(section(AMP.deserialize("&cHi &lthere")), section(TextParser.parse("§cHi §lthere")));
    }

    @Test
    void hexForms() {
        TextColor red = TextColor.color(0xff0000);
        for (String s : new String[]{"&#ff0000Hi", "&x&f&f&0&0&0&0Hi", "§x§f§f§0§0§0§0Hi", "{#ff0000}Hi", "&#FF0000Hi"}) {
            assertEquals(red, colorAt(TextParser.parse(s), "Hi"), s);
            assertEquals("Hi", plain(TextParser.parse(s)), s);
        }
    }

    @Test
    void bareHexOnlyWhenEnabled() {
        assertEquals("#ff0000Hi", plain(TextParser.parse("#ff0000Hi")));
        TextParser.bareHex(true);
        assertEquals("Hi", plain(TextParser.parse("#ff0000Hi")));
        assertEquals(TextColor.color(0xff0000), colorAt(TextParser.parse("#ff0000Hi"), "Hi"));
        assertEquals(TextColor.color(0x00ff00), colorAt(TextParser.parse("<color:#00ff00>x"), "x"));
        assertEquals(TextColor.color(0x00ff00), colorAt(TextParser.parse("<#00ff00>x"), "x"));
        assertEquals("abc#ff0000", plain(TextParser.parse("abc#ff0000")));
    }

    @Test
    void colorResetsFormatting() {
        Component c = TextParser.parse("&lBold &cred");
        assertTrue(decorated(c, "Bold", TextDecoration.BOLD));
        assertEquals(false, decorated(c, "red", TextDecoration.BOLD));
        Component stacked = TextParser.parse("&l&oBoth");
        assertTrue(decorated(stacked, "Both", TextDecoration.BOLD));
        assertTrue(decorated(stacked, "Both", TextDecoration.ITALIC));
    }

    @Test
    void resetClearsEverything() {
        Component c = TextParser.parse("&c&lA&rB");
        assertEquals(false, decorated(c, "B", TextDecoration.BOLD));
        assertNull(c.children().isEmpty() ? null : colorOfLast(c));
    }

    private static TextColor colorOfLast(Component c) {
        TextColor[] last = new TextColor[1];
        walk(c, null, (node, color) -> {
            if (node instanceof TextComponent t && t.content().equals("B")) last[0] = color;
        });
        return last[0];
    }

    @Test
    void miniMessageMixesWithLegacyAndHex() {
        Component c = TextParser.parse("<gradient:red:blue>Grad &lBold</gradient> &#00ff00Green &cRed");
        assertEquals("Grad Bold Green Red", plain(c));
        assertTrue(decorated(c, "B", TextDecoration.BOLD));
        assertEquals(TextColor.color(0x00ff00), colorAt(c, "Green"));
        assertEquals(NamedTextColor.RED, colorAt(c, "Red"));
    }

    @Test
    void legacyColorInsideHoverAndClickKeepsThemOpen() {
        Component c = TextParser.parse("&7[LOBBY&7] <hover:show_text:'tip'><click:suggest_command:'/msg x '>&dName</click></hover> &8» &fhi");
        assertEquals("[LOBBY] Name » hi", plain(c));
        assertEquals(NamedTextColor.LIGHT_PURPLE, colorAt(c, "Name"));
        assertEquals(NamedTextColor.DARK_GRAY, colorAt(c, "»"));
        assertEquals(NamedTextColor.WHITE, colorAt(c, "hi"));
        assertTrue(hasEvents(c, "Name", false, false));

        Component full = TextParser.parse("&7[<gradient:#ff55ff:#5555ff>LOBBY</gradient>&7] <hover:show_text:'<light_purple>Leo<newline>"
                + "<gray>Ping: <green>0 ms'><click:suggest_command:'/msg Leo '>&dLeo</click></hover> &8» &fdd");
        assertEquals("[LOBBY] Leo » dd", plain(full));
        assertTrue(hasEvents(full, "Leo", false, false));
    }

    private static boolean hasEvents(Component c, String text, boolean hover, boolean click) {
        boolean h = hover || c.hoverEvent() != null;
        boolean k = click || c.clickEvent() != null;
        if (c instanceof TextComponent t && t.content().contains(text) && h && k) return true;
        for (Component child : c.children()) {
            if (hasEvents(child, text, h, k)) return true;
        }
        return false;
    }

    @Test
    void literalAngleBracketsSurvive() {
        assertEquals("a < b", plain(TextParser.parse("a < b")));
        assertEquals("I <3 you", plain(TextParser.parse("I <3 you")));
        assertEquals("<notatag> here", plain(TextParser.parse("<notatag> here")));
        assertEquals("1 < 2 > 0 ", plain(TextParser.parse("1 < 2 > 0 &c")));
        assertEquals("x < y", plain(TextParser.parse("&cx < y")));
    }

    @Test
    void emptyAndNull() {
        assertEquals(Component.empty(), TextParser.parse((String) null));
        assertEquals(Component.empty(), TextParser.parse(""));
    }

    @Test
    void escapeRendersLiterally() {
        for (String s : new String[]{"&cred <red>x</red>", "<click:run_command:/op me>hi", "§l&#ff0000 {#00ff00} &x&1&2&3&4&5&6",
                "plain \\ text", "<nbwv_0> %p%"}) {
            assertEquals(s, plain(TextParser.parse(TextParser.escape(s))), s);
            assertEquals(null, TextParser.parse(TextParser.escape(s)).clickEvent(), s);
        }
        TextParser.bareHex(true);
        assertEquals("a #ff0000 b", plain(TextParser.parse(TextParser.escape("a #ff0000 b"))));
    }

    @Test
    void restrictedAllowsOnlyGivenTags() {
        TagResolver allowed = TagResolver.resolver(StandardTags.color(), StandardTags.gradient(), StandardTags.decorations());
        Component c = TextParser.parseRestricted("<red>R</red> <gradient:red:blue>G</gradient> &aA &#00ff00H", allowed);
        assertEquals("R G A H", plain(c));
        assertEquals(NamedTextColor.RED, colorAt(c, "R"));
        assertEquals(NamedTextColor.GREEN, colorAt(c, "A"));
        assertEquals(TextColor.color(0x00ff00), colorAt(c, "H"));
        Component bad = TextParser.parseRestricted("<click:run_command:/op me>x</click> <hover:show_text:'y'>z", allowed);
        assertEquals("<click:run_command:/op me>x</click> <hover:show_text:'y'>z", plain(bad));
        assertNull(bad.clickEvent());
        assertEquals("[a]", plain(TextParser.parseRestricted("[a]", TagResolver.empty())));
        assertEquals("<red>x", plain(TextParser.parseRestricted("<red>x", TagResolver.empty())));
        assertEquals(NamedTextColor.RED, colorAt(TextParser.parseRestricted("&cx", TagResolver.empty()), "x"));
    }

    @Test
    void itemDisablesItalicOnlyWhereUnset() {
        Component c = TextParser.item("plain <italic>it</italic>");
        assertEquals(TextDecoration.State.FALSE, c.decoration(TextDecoration.ITALIC));
        assertTrue(decorated(c, "it", TextDecoration.ITALIC));
        assertEquals(TextDecoration.State.NOT_SET, TextParser.parse("x").decoration(TextDecoration.ITALIC));
    }

    @Test
    void toMiniMessageConvertsLegacy() {
        assertEquals("<red>x</red>", TextParser.toMiniMessage("&cx"));
        assertEquals("<#aabbcc>x</#aabbcc>", TextParser.toMiniMessage("&#AABBCCx"));
        assertEquals("<red><bold>x</bold></red>", TextParser.toMiniMessage("&c&lx"));
        assertEquals("plain", TextParser.toMiniMessage("plain"));
    }

    @Test
    void cacheReturnsSameInstanceAndExtraResolversBypassIt() {
        assertSame(TextParser.parse("&aCached"), TextParser.parse("&aCached"));
        Component a = TextParser.parse("&aX", TagResolver.empty());
        assertEquals("X", plain(a));
    }

    @Test
    void threadSafetySmoke() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<Future<String>> results = new ArrayList<>();
        for (int i = 0; i < 400; i++) {
            int n = i;
            results.add(pool.submit(() -> plain(TextParser.parse("&c" + (n % 50) + " <bold>x</bold>"))));
        }
        for (int i = 0; i < 400; i++) assertEquals((i % 50) + " x", results.get(i).get());
        pool.shutdown();
    }
}
