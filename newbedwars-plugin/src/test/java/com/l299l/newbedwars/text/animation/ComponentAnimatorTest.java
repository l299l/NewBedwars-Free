package com.l299l.newbedwars.text.animation;

import com.l299l.newbedwars.text.TextEffect;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.text.TextParser;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ComponentAnimatorTest {
    private static final TextColor HEX = TextColor.fromHexString("#0ED6AA");

    private static void walk(Component c, Style inherited, List<TextColor> out) {
        Style style = c.style().merge(inherited, Style.Merge.Strategy.IF_ABSENT_ON_TARGET);
        if (c instanceof TextComponent t) t.content().codePoints().forEach(cp -> out.add(style.color()));
        for (Component child : c.children()) walk(child, style, out);
    }

    private static List<TextColor> colors(Component c) {
        List<TextColor> out = new ArrayList<>();
        walk(c, Style.empty(), out);
        return out;
    }

    private static String plain(Component c) {
        return TextOut.plain(c);
    }

    private final Component base = Component.text("abcd", HEX);

    @Test
    void noneReturnsTheSameComponent() {
        assertSame(base, new ComponentAnimator(TextEffect.NONE, base).next(base));
    }

    @Test
    void rainbowRecolorsOneCharacterAtATimeAndKeepsHexOnTheRest() {
        ComponentAnimator animator = new ComponentAnimator(TextEffect.RAINBOW, base, new Random(7));
        List<TextColor> first = colors(animator.next(base));
        assertEquals(List.of(HEX, HEX, HEX), first.subList(1, 4));
        assertNotEquals(HEX, first.get(0));
        List<TextColor> second = colors(animator.next(base));
        assertEquals(HEX, second.get(0));
        assertEquals(HEX, second.get(2));
        assertNotEquals(HEX, second.get(1));
        assertEquals("abcd", plain(animator.next(base)));
    }

    @Test
    void rainbowWrapsAroundTheText() {
        ComponentAnimator animator = new ComponentAnimator(TextEffect.RAINBOW, base, new Random(3));
        for (int i = 0; i < 4; i++) animator.next(base);
        assertNotEquals(HEX, colors(animator.next(base)).get(0));
    }

    @Test
    void goingChangingFillsWithASecondColourFromTheLeft() {
        ComponentAnimator animator = new ComponentAnimator(TextEffect.GOING_CHANGING, base, new Random(5));
        List<TextColor> first = colors(animator.next(base));
        TextColor second = first.get(0);
        assertNotEquals(HEX, second);
        assertEquals(List.of(HEX, HEX, HEX), first.subList(1, 4));
        List<TextColor> next = colors(animator.next(base));
        assertEquals(second, next.get(1));
        assertEquals(HEX, next.get(2));
    }

    @Test
    void pulsingAlternatesBetweenTheSecondColourAndTheOriginal() {
        Component green = Component.text("ok", NamedTextColor.GREEN);
        ComponentAnimator animator = new ComponentAnimator(TextEffect.PULSING, green);
        assertEquals(List.of(NamedTextColor.DARK_GREEN, NamedTextColor.DARK_GREEN), colors(animator.next(green)));
        assertEquals(List.of(NamedTextColor.GREEN, NamedTextColor.GREEN), colors(animator.next(green)));
        assertEquals(List.of(NamedTextColor.DARK_GREEN, NamedTextColor.DARK_GREEN), colors(animator.next(green)));
        assertEquals(15, animator.period(2));
    }

    @Test
    void rainbowPulsingColoursTheWholeTextOneColour() {
        ComponentAnimator animator = new ComponentAnimator(TextEffect.RAINBOW_PULSING, base, new Random(1));
        List<TextColor> colors = colors(animator.next(base));
        assertEquals(4, colors.size());
        assertEquals(1, colors.stream().distinct().count());
        assertEquals(5, animator.period(2));
    }

    @Test
    void gradientInputKeepsItsPerCharacterColoursUnderRainbow() {
        Component gradient = TextParser.parse("<gradient:red:blue>abcdef");
        List<TextColor> original = colors(gradient);
        assertEquals(6, original.stream().distinct().count());
        ComponentAnimator animator = new ComponentAnimator(TextEffect.RAINBOW, gradient, new Random(2));
        List<TextColor> frame = colors(animator.next(gradient));
        assertEquals(original.subList(1, 6), frame.subList(1, 6));
        assertEquals("abcdef", plain(animator.next(gradient)));
    }

    @Test
    void decorationsSurviveTheAnimation() {
        Component bold = Component.text("hi").decorate(TextDecoration.BOLD);
        Component frame = new ComponentAnimator(TextEffect.RAINBOW_PULSING, bold).next(bold);
        assertEquals(TextDecoration.State.TRUE,
                ((TextComponent) frame.children().get(0)).style().decoration(TextDecoration.BOLD));
    }

    @Test
    void emptyTextIsReturnedAsIs() {
        Component empty = Component.empty();
        assertSame(empty, new ComponentAnimator(TextEffect.RAINBOW, empty).next(empty));
    }
}
