package com.l299l.newbedwars.gui;

import com.l299l.newbedwars.text.TextOut;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuiTextTest {
    @Test
    void itemTextIsNotItalic() {
        assertEquals(TextDecoration.State.FALSE, GuiText.noItalic(Component.text("a")).decoration(TextDecoration.ITALIC));
        assertEquals(TextDecoration.State.TRUE,
                GuiText.noItalic(Component.text("a").decorate(TextDecoration.ITALIC)).decoration(TextDecoration.ITALIC));
    }

    @Test
    void identicalInputGivesEqualComponentsSoItemsStack() {
        assertEquals(GuiText.parsedLore("&aHi;|&7there", GuiText.LORE_SPLIT), GuiText.parsedLore("&aHi;|&7there", GuiText.LORE_SPLIT));
    }

    @Test
    void loreSplitProducesOneComponentPerLine() {
        List<Component> lore = GuiText.parsedLore("one;two\nthree", GuiText.LORE_SPLIT);
        assertEquals(3, lore.size());
        assertEquals("two", TextOut.plain(lore.get(1)));
    }

    @Test
    void lineDoesNotLeakColourBetweenParts() {
        Component line = GuiText.line(Component.text("a", NamedTextColor.RED), Component.text("b"));
        assertTrue(line.children().get(1).color() == null);
    }

    @Test
    void boldKeepsAnExplicitDecoration() {
        assertEquals(TextDecoration.State.TRUE, GuiText.bold(Component.text("x")).decoration(TextDecoration.BOLD));
        assertEquals(TextDecoration.State.FALSE,
                GuiText.bold(Component.text("x").decoration(TextDecoration.BOLD, false)).decoration(TextDecoration.BOLD));
    }
}
