package com.l299l.newbedwars.text;

import com.l299l.newbedwars.config.properties.Properties;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.standard.StandardTags;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ChatTags {
    public static final List<String> DEFAULT_NAMES = List.of("color", "gradient", "rainbow", "decorations", "reset");

    private ChatTags() {
    }

    public static Component parseBody(String message) {
        return TextParser.parseRestricted(message, resolver(Properties.ChatAllowedTags));
    }

    public static TagResolver resolver(List<String> names) {
        List<TagResolver> parts = new ArrayList<>();
        for (String name : names) {
            TagResolver part = switch (name.trim().toLowerCase(Locale.ROOT)) {
                case "color" -> StandardTags.color();
                case "gradient" -> StandardTags.gradient();
                case "rainbow" -> StandardTags.rainbow();
                case "transition" -> StandardTags.transition();
                case "decorations" -> StandardTags.decorations();
                case "bold" -> StandardTags.decorations(TextDecoration.BOLD);
                case "italic" -> StandardTags.decorations(TextDecoration.ITALIC);
                case "underlined" -> StandardTags.decorations(TextDecoration.UNDERLINED);
                case "strikethrough" -> StandardTags.decorations(TextDecoration.STRIKETHROUGH);
                case "obfuscated" -> StandardTags.decorations(TextDecoration.OBFUSCATED);
                case "reset" -> StandardTags.reset();
                default -> null;
            };
            if (part != null) parts.add(part);
        }
        return parts.isEmpty() ? TagResolver.empty() : TagResolver.resolver(parts);
    }
}
