package com.l299l.newbedwars.config;

import java.util.Locale;

public enum MessageChannel {
    CHAT,
    ACTIONBAR,
    TITLE,
    NONE;

    public record Parsed(MessageChannel channel, String body, String subtitle) {
        public boolean silent() {
            return channel == NONE;
        }
    }

    private static final String SUBTITLE_TAG = "[subtitle]";

    public static Parsed parse(String raw) {
        if (raw == null) return new Parsed(CHAT, "", "");
        int start = 0;
        while (start < raw.length() && Character.isWhitespace(raw.charAt(start))) start++;
        if (start >= raw.length() || raw.charAt(start) != '[') return new Parsed(CHAT, raw, "");
        int end = raw.indexOf(']', start);
        if (end < 0) return new Parsed(CHAT, raw, "");
        String tag = raw.substring(start + 1, end).toLowerCase(Locale.ROOT);
        String rest = raw.substring(end + 1);
        switch (tag) {
            case "actionbar":
                return new Parsed(ACTIONBAR, rest, "");
            case "none":
                return new Parsed(NONE, "", "");
            case "title":
                int split = indexOfIgnoreCase(rest, SUBTITLE_TAG);
                if (split < 0) return new Parsed(TITLE, rest, "");
                return new Parsed(TITLE, rest.substring(0, split), rest.substring(split + SUBTITLE_TAG.length()));
            default:
                return new Parsed(CHAT, raw, "");
        }
    }

    private static int indexOfIgnoreCase(String text, String needle) {
        return text.toLowerCase(Locale.ROOT).indexOf(needle);
    }
}
