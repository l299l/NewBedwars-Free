package com.l299l.newbedwars.text.animation;

import com.l299l.newbedwars.text.TextEffect;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class ComponentAnimator {
    private static final NamedTextColor[] COLORS = {
            NamedTextColor.BLACK, NamedTextColor.DARK_BLUE, NamedTextColor.DARK_GREEN, NamedTextColor.DARK_AQUA,
            NamedTextColor.DARK_RED, NamedTextColor.DARK_PURPLE, NamedTextColor.GOLD, NamedTextColor.GRAY,
            NamedTextColor.DARK_GRAY, NamedTextColor.BLUE, NamedTextColor.GREEN, NamedTextColor.AQUA,
            NamedTextColor.RED, NamedTextColor.LIGHT_PURPLE, NamedTextColor.YELLOW, NamedTextColor.WHITE
    };

    private record Glyph(String text, Style style) {
    }

    private final TextEffect effect;
    private final Random random;
    private final NamedTextColor secondColor;
    private final TextColor pulseColor;
    private int position;
    private boolean up = true;

    public ComponentAnimator(TextEffect effect, Component initial) {
        this(effect, initial, new Random());
    }

    public ComponentAnimator(TextEffect effect, Component initial, Random random) {
        this.effect = effect == null ? TextEffect.NONE : effect;
        this.random = random;
        this.secondColor = randomColor();
        TextColor leading = leadingColor(glyphs(initial));
        this.pulseColor = leading != null ? leading : NamedTextColor.WHITE;
    }

    public TextEffect effect() {
        return effect;
    }

    public long period(long scrollTicks) {
        return switch (effect) {
            case RAINBOW, GOING_CHANGING -> scrollTicks;
            case PULSING -> 15;
            case RAINBOW_PULSING -> 5;
            case NONE -> 20;
        };
    }

    public Component next(Component base) {
        if (base == null) return Component.empty();
        if (effect == TextEffect.NONE) return base;
        List<Glyph> glyphs = glyphs(base);
        if (glyphs.isEmpty()) return base;
        return switch (effect) {
            case RAINBOW -> rainbow(glyphs);
            case GOING_CHANGING -> goingChanging(glyphs);
            case PULSING -> pulsing(glyphs);
            case RAINBOW_PULSING -> recolor(glyphs, randomColor());
            case NONE -> base;
        };
    }

    private Component rainbow(List<Glyph> glyphs) {
        List<Glyph> out = new ArrayList<>(glyphs.size());
        for (int i = 0; i < glyphs.size(); i++) {
            Glyph g = glyphs.get(i);
            out.add(i == position ? new Glyph(g.text(), g.style().color(randomColor())) : g);
        }
        advance(glyphs.size());
        return build(out);
    }

    private Component goingChanging(List<Glyph> glyphs) {
        List<Glyph> out = new ArrayList<>(glyphs.size());
        for (int i = 0; i < glyphs.size(); i++) {
            Glyph g = glyphs.get(i);
            out.add(i <= position ? new Glyph(g.text(), g.style().color(secondColor)) : g);
        }
        advance(glyphs.size());
        return build(out);
    }

    private Component pulsing(List<Glyph> glyphs) {
        Component frame = up ? recolor(glyphs, secondColorOf(pulseColor)) : build(glyphs);
        up = !up;
        return frame;
    }

    private static Component recolor(List<Glyph> glyphs, TextColor color) {
        List<Glyph> out = new ArrayList<>(glyphs.size());
        for (Glyph g : glyphs) out.add(new Glyph(g.text(), g.style().color(color)));
        return build(out);
    }

    private void advance(int length) {
        position++;
        if (position >= length) position = 0;
    }

    private NamedTextColor randomColor() {
        return COLORS[random.nextInt(COLORS.length)];
    }

    private static TextColor leadingColor(List<Glyph> glyphs) {
        return glyphs.isEmpty() ? null : glyphs.get(0).style().color();
    }

    static NamedTextColor secondColorOf(TextColor color) {
        if (NamedTextColor.GREEN.equals(color)) return NamedTextColor.DARK_GREEN;
        if (NamedTextColor.DARK_GREEN.equals(color)) return NamedTextColor.GREEN;
        if (NamedTextColor.RED.equals(color)) return NamedTextColor.DARK_RED;
        if (NamedTextColor.DARK_RED.equals(color)) return NamedTextColor.RED;
        if (NamedTextColor.BLUE.equals(color)) return NamedTextColor.DARK_BLUE;
        if (NamedTextColor.DARK_BLUE.equals(color)) return NamedTextColor.BLUE;
        if (NamedTextColor.AQUA.equals(color)) return NamedTextColor.DARK_AQUA;
        if (NamedTextColor.DARK_AQUA.equals(color)) return NamedTextColor.AQUA;
        if (NamedTextColor.YELLOW.equals(color)) return NamedTextColor.GOLD;
        if (NamedTextColor.GOLD.equals(color)) return NamedTextColor.YELLOW;
        if (NamedTextColor.WHITE.equals(color)) return NamedTextColor.GRAY;
        if (NamedTextColor.DARK_GRAY.equals(color)) return NamedTextColor.BLACK;
        if (NamedTextColor.BLACK.equals(color)) return NamedTextColor.DARK_GRAY;
        return NamedTextColor.WHITE;
    }

    private static List<Glyph> glyphs(Component component) {
        List<Glyph> out = new ArrayList<>();
        collect(component, Style.empty(), out);
        return out;
    }

    private static void collect(Component component, Style inherited, List<Glyph> out) {
        Style style = component.style().merge(inherited, Style.Merge.Strategy.IF_ABSENT_ON_TARGET);
        String content = component instanceof TextComponent text ? text.content()
                : PlainTextComponentSerializer.plainText().serialize(component.children(List.of()));
        content.codePoints().forEach(cp -> out.add(new Glyph(new String(Character.toChars(cp)), style)));
        for (Component child : component.children()) collect(child, style, out);
    }

    private static Component build(List<Glyph> glyphs) {
        List<Component> parts = new ArrayList<>();
        StringBuilder run = new StringBuilder();
        Style runStyle = null;
        for (Glyph g : glyphs) {
            if (runStyle != null && !runStyle.equals(g.style())) {
                parts.add(Component.text(run.toString(), runStyle));
                run.setLength(0);
            }
            runStyle = g.style();
            run.append(g.text());
        }
        if (runStyle != null) parts.add(Component.text(run.toString(), runStyle));
        return Component.empty().children(parts);
    }
}
