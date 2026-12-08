package com.l299l.newbedwars.text;

import java.util.Locale;

public final class Tokens {
    private Tokens() {
    }

    public static String replaceKey(String text, String key, String value) {
        String out = text.replace(key, value);
        if (key.length() > 2 && key.charAt(0) == '/' && key.charAt(key.length() - 1) == '/') {
            out = out.replace("{" + key.substring(1, key.length() - 1) + "}", value);
        }
        return out;
    }

    private static boolean isNameChar(char c) {
        return c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9' || c == '_' || c == '.';
    }

    public static String canonical(String name) {
        return name.replace("_", "").toLowerCase(Locale.ROOT);
    }
}
