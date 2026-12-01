package com.l299l.newbedwars.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.format.NamedTextColor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class TextParser {
    private static final int CACHE_SIZE = 4096;
    private static final String[] COLOR_NAMES = {"black", "dark_blue", "dark_green", "dark_aqua", "dark_red", "dark_purple",
            "gold", "gray", "dark_gray", "blue", "green", "aqua", "red", "light_purple", "yellow", "white"};
    private static final TagResolver ESC = TagResolver.resolver(
            Placeholder.unparsed("nbwamp", "&"),
            Placeholder.unparsed("nbwsec", "§"),
            Placeholder.unparsed("nbwlb", "{"),
            Placeholder.unparsed("nbwhash", "#"));
    private static final TagResolver PRIVATE = TagResolver.resolver(
            TagResolver.resolver("nbwc", (args, ctx) -> {
                String value = args.popOr("color expected").value();
                TextColor color = value.startsWith("#") ? TextColor.fromHexString(value) : NamedTextColor.NAMES.value(value);
                if (color == null) throw ctx.newException("unknown color " + value);
                return Tag.styling(color);
            }),
            TagResolver.resolver("nbwf", (args, ctx) -> {
                TextDecoration decoration = TextDecoration.NAMES.value(args.popOr("decoration expected").value());
                if (decoration == null) throw ctx.newException("unknown decoration");
                return Tag.styling(decoration);
            }));
    private static final MiniMessage FULL = MiniMessage.builder().tags(TagResolver.resolver(TagResolver.standard(), ESC)).build();
    private static final MiniMessage BARE = MiniMessage.builder().tags(TagResolver.empty()).build();
    private static final MiniMessage ESCAPER = MiniMessage.miniMessage();

    private static final Map<String, Component> CACHE = new LinkedHashMap<>(256, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Component> eldest) {
            return size() > CACHE_SIZE;
        }
    };

    private static volatile boolean bareHex;

    private TextParser() {
    }

    public static void bareHex(boolean enabled) {
        bareHex = enabled;
        synchronized (CACHE) {
            CACHE.clear();
        }
    }

    public static boolean bareHex() {
        return bareHex;
    }

    public static Component parse(String raw) {
        if (raw == null || raw.isEmpty()) return Component.empty();
        synchronized (CACHE) {
            Component cached = CACHE.get(raw);
            if (cached != null) return cached;
        }
        Component parsed = FULL.deserialize(convert(raw, false));
        synchronized (CACHE) {
            Component existing = CACHE.putIfAbsent(raw, parsed);
            return existing != null ? existing : parsed;
        }
    }

    public static Component parse(String raw, TagResolver... extra) {
        if (extra == null || extra.length == 0) return parse(raw);
        if (raw == null || raw.isEmpty()) return Component.empty();
        return FULL.deserialize(convert(raw, false), TagResolver.resolver(extra));
    }

    public static Component parseRestricted(String raw, TagResolver allowedTags) {
        if (raw == null || raw.isEmpty()) return Component.empty();
        return BARE.deserialize(convert(raw, true), TagResolver.resolver(allowedTags, PRIVATE, ESC));
    }

    public static Component item(String raw) {
        return parse(raw).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static String toMiniMessage(String raw) {
        return raw == null ? "" : convert(raw, false);
    }

    public static String escape(String untrusted) {
        if (untrusted == null || untrusted.isEmpty()) return "";
        String s = ESCAPER.escapeTags(untrusted);
        int n = s.length();
        StringBuilder out = new StringBuilder(n + 16);
        for (int i = 0; i < n; i++) {
            char c = s.charAt(i);
            if (c == '§') {
                out.append("<nbwsec>");
            } else if (c == '&' && i + 1 < n && isCodeChar(s.charAt(i + 1))) {
                out.append("<nbwamp>");
            } else if (c == '{' && i + 1 < n && s.charAt(i + 1) == '#') {
                out.append("<nbwlb>");
            } else if (c == '#' && isHex(s, i + 1, 6)) {
                out.append("<nbwhash>");
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    private static boolean isCodeChar(char c) {
        return isHexChar(c) || "klmnorKLMNORxX#".indexOf(c) >= 0;
    }

    private static boolean isHex(String s, int from, int count) {
        if (from + count > s.length()) return false;
        for (int i = from; i < from + count; i++) {
            if (!isHexChar(s.charAt(i))) return false;
        }
        return true;
    }

    private static boolean isHexChar(char c) {
        return c >= '0' && c <= '9' || c >= 'a' && c <= 'f' || c >= 'A' && c <= 'F';
    }

    private static boolean isWord(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private static String convert(String s, boolean restricted) {
        if (s.indexOf('&') < 0 && s.indexOf('§') < 0 && s.indexOf('{') < 0 && !(bareHex && s.indexOf('#') >= 0)) return s;
        int n = s.length();
        StringBuilder out = new StringBuilder(n + 32);
        List<String> open = new ArrayList<>();
        boolean bare = bareHex;
        int i = 0;
        while (i < n) {
            char c = s.charAt(i);
            if (c == '<') {
                int end = tagEnd(s, i);
                if (end > 0) {
                    out.append(s, i, end);
                    trackUserTag(s, i, end, open);
                    i = end;
                    continue;
                }
            } else if (c == '&' || c == '§') {
                int used = legacyAt(s, i, c, out, open, restricted);
                if (used > 0) {
                    i += used;
                    continue;
                }
            } else if (c == '{' && i + 9 <= n && s.charAt(i + 1) == '#' && s.charAt(i + 8) == '}' && isHex(s, i + 2, 6)) {
                color(out, open, "#" + s.substring(i + 2, i + 8).toLowerCase(Locale.ROOT), restricted);
                i += 9;
                continue;
            } else if (c == '#' && bare && isHex(s, i + 1, 6) && (i + 7 >= n || !isHexChar(s.charAt(i + 7)))
                    && (i == 0 || !(isWord(s.charAt(i - 1)) || "<:&/#".indexOf(s.charAt(i - 1)) >= 0))) {
                color(out, open, "#" + s.substring(i + 1, i + 7).toLowerCase(Locale.ROOT), restricted);
                i += 7;
                continue;
            }
            out.append(c);
            i++;
        }
        closeAll(out, open, restricted);
        return out.toString();
    }

    private static int tagEnd(String s, int start) {
        int n = s.length();
        if (start + 1 >= n) return -1;
        char first = s.charAt(start + 1);
        if (!(Character.isLetter(first) || first == '/' || first == '#' || first == '!' || first == '?')) return -1;
        char quote = 0;
        for (int j = start + 1; j < n; j++) {
            char ch = s.charAt(j);
            if (quote != 0) {
                if (ch == quote) quote = 0;
            } else if (ch == '\'' || ch == '"') {
                quote = ch;
            } else if (ch == '>') {
                return j + 1;
            } else if (ch == '<') {
                return -1;
            }
        }
        return -1;
    }

    private static int legacyAt(String s, int i, char marker, StringBuilder out, List<String> open, boolean restricted) {
        int n = s.length();
        if (i + 1 >= n) return 0;
        char code = Character.toLowerCase(s.charAt(i + 1));
        if (code == 'x') {
            if (i + 14 > n) return 0;
            StringBuilder hex = new StringBuilder("#");
            for (int k = 0; k < 6; k++) {
                int at = i + 2 + 2 * k;
                char m = s.charAt(at);
                if ((m != '&' && m != '§') || !isHexChar(s.charAt(at + 1))) return 0;
                hex.append(Character.toLowerCase(s.charAt(at + 1)));
            }
            color(out, open, hex.toString(), restricted);
            return 14;
        }
        if (code == '#') {
            if (!isHex(s, i + 2, 6)) return 0;
            color(out, open, "#" + s.substring(i + 2, i + 8).toLowerCase(Locale.ROOT), restricted);
            return 8;
        }
        int digit = isHexChar(code) ? Character.digit(code, 16) : -1;
        if (digit >= 0) {
            color(out, open, COLOR_NAMES[digit], restricted);
            return 2;
        }
        String format = switch (code) {
            case 'k' -> "obfuscated";
            case 'l' -> "bold";
            case 'm' -> "strikethrough";
            case 'n' -> "underlined";
            case 'o' -> "italic";
            default -> null;
        };
        if (format != null) {
            String key = "f:" + format;
            if (!open.contains(key)) {
                open.add(key);
                out.append(restricted ? "<nbwf:" + format + ">" : "<" + format + ">");
            }
            return 2;
        }
        if (code == 'r') {
            closeAll(out, open, restricted);
            return 2;
        }
        return 0;
    }

    private static void color(StringBuilder out, List<String> open, String name, boolean restricted) {
        closeAll(out, open, restricted);
        open.add("c:" + name);
        out.append(restricted ? "<nbwc:" + name + ">" : "<" + name + ">");
    }

    private static final Set<String> VOID_TAGS = Set.of("newline", "br", "lang", "lang_or", "key",
            "selector", "sel", "score", "nbt", "data", "nbwamp", "nbwsec", "nbwlb", "nbwhash");

    private static void trackUserTag(String s, int start, int end, List<String> open) {
        if (s.charAt(end - 2) == '/' && s.charAt(start + 1) != '/') return;
        boolean closing = s.charAt(start + 1) == '/';
        int from = closing ? start + 2 : start + 1;
        int to = from;
        while (to < end - 1 && s.charAt(to) != ':' && !Character.isWhitespace(s.charAt(to))) to++;
        String name = s.substring(from, to).toLowerCase(Locale.ROOT);
        if (name.isEmpty()) return;
        if (closing) {
            for (int k = open.size() - 1; k >= 0; k--) {
                if (open.get(k).substring(2).equals(name)) {
                    while (open.size() > k) open.remove(open.size() - 1);
                    return;
                }
            }
        } else if (name.equals("reset")) {
            open.clear();
        } else if (!VOID_TAGS.contains(name) && !name.startsWith("nbwv_") && !name.startsWith("!") && !name.startsWith("?")) {
            open.add("u:" + name);
        }
    }

    private static void closeAll(StringBuilder out, List<String> open, boolean restricted) {
        int scope = 0;
        for (int k = open.size() - 1; k >= 0; k--) {
            if (open.get(k).charAt(0) == 'u') {
                scope = k + 1;
                break;
            }
        }
        int lowest = -1;
        for (int k = scope; k < open.size(); k++) {
            if (open.get(k).charAt(0) != 'u') {
                lowest = k;
                break;
            }
        }
        if (lowest < 0) return;
        for (int k = open.size() - 1; k >= lowest; k--) {
            String entry = open.get(k);
            if (entry.charAt(0) == 'u') continue;
            if (restricted) out.append(entry.charAt(0) == 'f' ? "</nbwf>" : "</nbwc>");
            else out.append("</").append(entry, 2, entry.length()).append('>');
        }
        while (open.size() > lowest) open.remove(open.size() - 1);
    }
}
