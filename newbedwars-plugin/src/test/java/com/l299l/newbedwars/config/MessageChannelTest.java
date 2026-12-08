package com.l299l.newbedwars.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MessageChannelTest {
    @Test
    void plainTextIsChat() {
        MessageChannel.Parsed p = MessageChannel.parse("&aHello");
        assertEquals(MessageChannel.CHAT, p.channel());
        assertEquals("&aHello", p.body());
    }

    @Test
    void actionbarPrefixIsStripped() {
        MessageChannel.Parsed p = MessageChannel.parse("[actionbar]&eHi");
        assertEquals(MessageChannel.ACTIONBAR, p.channel());
        assertEquals("&eHi", p.body());
    }

    @Test
    void titleWithSubtitleIsSplit() {
        MessageChannel.Parsed p = MessageChannel.parse("[title]Big[subtitle]Small");
        assertEquals(MessageChannel.TITLE, p.channel());
        assertEquals("Big", p.body());
        assertEquals("Small", p.subtitle());
    }

    @Test
    void titleWithoutSubtitleHasEmptySubtitle() {
        MessageChannel.Parsed p = MessageChannel.parse("[TITLE]Only");
        assertEquals(MessageChannel.TITLE, p.channel());
        assertEquals("Only", p.body());
        assertEquals("", p.subtitle());
    }

    @Test
    void noneIsSilent() {
        assertTrue(MessageChannel.parse("[none]").silent());
        assertTrue(MessageChannel.parse("[none]ignored").silent());
    }

    @Test
    void unknownBracketIsPlainChat() {
        MessageChannel.Parsed p = MessageChannel.parse("[NewBedwars] hi");
        assertEquals(MessageChannel.CHAT, p.channel());
        assertEquals("[NewBedwars] hi", p.body());
    }

    @Test
    void nullIsEmptyChat() {
        assertEquals("", MessageChannel.parse(null).body());
    }
}
