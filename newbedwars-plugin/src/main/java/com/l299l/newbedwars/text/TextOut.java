package com.l299l.newbedwars.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

public final class TextOut {
    private static final LegacyComponentSerializer SECTION = LegacyComponentSerializer.builder()
            .character('§').hexColors().useUnusualXRepeatedCharacterHexFormat().build();
    private static final LegacyComponentSerializer AMP = LegacyComponentSerializer.builder()
            .character('&').hexColors().build();

    public static final String RESET = LegacyComponentSerializer.SECTION_CHAR + "r";

    private TextOut() {
    }

    public static String legacy(Component component) {
        return SECTION.serialize(component);
    }

    public static String legacyAmp(Component component) {
        return AMP.serialize(component);
    }

    public static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    public static String mini(Component component) {
        return MiniMessage.miniMessage().serialize(component);
    }
}
