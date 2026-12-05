package com.l299l.newbedwars.gui;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextParser;
import com.l299l.newbedwars.text.TextRenderer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public final class GuiText {
    public static final String LORE_SPLIT = ";|\n";
    public static final String LORE_SPLIT_NEWLINE = "\n";

    private GuiText() {
    }

    public static Component noItalic(Component component) {
        return component.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static Component key(Player viewer, MessageKey key) {
        return key(viewer, key, RenderContext.of(viewer));
    }

    public static Component key(Player viewer, MessageKey key, RenderContext ctx) {
        return noItalic(TextRenderer.render(key, ctx));
    }

    public static Component key(Player viewer, String key) {
        return key(viewer, new MessageKey(key));
    }

    public static Component keyIn(Player viewer, String key, NamedTextColor color) {
        return keyIn(viewer, new MessageKey(key), color);
    }

    public static Component keyIn(Player viewer, MessageKey key, NamedTextColor color) {
        return color(key(viewer, key), color);
    }

    public static Component template(String template, RenderContext ctx) {
        return noItalic(TextRenderer.render(template, ctx));
    }

    public static Component text(String plain, TextColor color) {
        return noItalic(Component.text(plain == null ? "" : plain, color));
    }

    public static Component text(String plain) {
        return noItalic(Component.text(plain == null ? "" : plain));
    }

    public static Component color(Component component, TextColor color) {
        return component.colorIfAbsent(color);
    }

    public static Component line(Component... parts) {
        Component out = Component.empty();
        for (Component part : parts) out = out.append(part);
        return noItalic(out);
    }

    public static Component bold(Component component) {
        return component.decorationIfAbsent(TextDecoration.BOLD, TextDecoration.State.TRUE);
    }

    public static List<Component> loreFromKey(Player viewer, MessageKey key) {
        return loreFromKey(viewer, key, RenderContext.of(viewer));
    }

    public static List<Component> loreFromKey(Player viewer, MessageKey key, RenderContext ctx) {
        return lore(rawKey(viewer, key), LORE_SPLIT_NEWLINE, ctx);
    }

    public static List<Component> loreFromKey(Player viewer, String key) {
        return loreFromKey(viewer, new MessageKey(key));
    }

    public static String rawKey(Player viewer, MessageKey key) {
        Messages messages = NewBedwars.plugin.getMessages();
        String raw = messages.rawText(viewer, null, key.name());
        return raw == null ? "" : raw;
    }

    public static List<Component> lore(String raw, String splitRegex, RenderContext ctx) {
        List<Component> out = new ArrayList<>();
        if (raw == null || raw.isEmpty()) return out;
        for (String line : raw.split(splitRegex)) out.add(template(line, ctx));
        return out;
    }

    public static List<Component> parsedLore(String raw, String splitRegex) {
        List<Component> out = new ArrayList<>();
        if (raw == null || raw.isEmpty()) return out;
        for (String line : raw.split(splitRegex)) out.add(TextParser.item(line));
        return out;
    }

    public static Component field(Player viewer, MessageKey labelKey, Component value) {
        return line(keyIn(viewer, labelKey, NamedTextColor.GRAY), text(": ", NamedTextColor.GRAY), value);
    }

    public static Component countOf(Player viewer, int count, int max) {
        RenderContext ctx = RenderContext.of(viewer).with("count", count).with("max", max);
        return color(key(viewer, Msg.GUI_COUNT_OF, ctx), NamedTextColor.WHITE);
    }

    public static Component title(Player viewer, MessageKey key, NamedTextColor color) {
        return bold(color(TextRenderer.render(key, RenderContext.of(viewer)), color));
    }

    public static Component yes(Player viewer, boolean value) {
        return NewBedwars.plugin.getMessages().yes(viewer, value).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static List<Component> loreFromKey(Player viewer, MessageKey key, String splitRegex, RenderContext ctx) {
        return lore(rawKey(viewer, key), splitRegex, ctx);
    }

    public static Component titleKey(Player viewer, MessageKey key) {
        return TextRenderer.render(key, RenderContext.of(viewer));
    }
}
