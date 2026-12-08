package com.l299l.newbedwars.text;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class HexColors {
    private static final Pattern HEX = Pattern.compile("&#([0-9a-fA-F]{6})");

    private HexColors() {
    }

    public static String translateAmpersand(String text) {
        if (text == null || text.indexOf('&') < 0) return text;
        char[] chars = text.toCharArray();
        for (int i = 0; i < chars.length - 1; i++) {
            if (chars[i] == '&' && "0123456789AaBbCcDdEeFfKkLlMmNnOoRrXx".indexOf(chars[i + 1]) >= 0) {
                chars[i] = LegacyComponentSerializer.SECTION_CHAR;
                chars[i + 1] = Character.toLowerCase(chars[i + 1]);
            }
        }
        return new String(chars);
    }

    public static String translate(String text) {
        if (text == null || !text.contains("&#")) return text;
        Matcher matcher = HEX.matcher(text);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            StringBuilder color = new StringBuilder().append(LegacyComponentSerializer.SECTION_CHAR).append('x');
            for (char digit : matcher.group(1).toCharArray()) {
                color.append(LegacyComponentSerializer.SECTION_CHAR).append(digit);
            }
            matcher.appendReplacement(out, Matcher.quoteReplacement(color.toString()));
        }
        matcher.appendTail(out);
        return out.toString();
    }
}
