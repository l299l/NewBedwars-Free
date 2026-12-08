package com.l299l.newbedwars.placeholder;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.text.HexColors;
import org.bukkit.entity.Player;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.logging.Level;

public final class PapiText {
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();
    private static volatile BiFunction<Player, String, String> resolver;

    private PapiText() {
    }

    public static void enable() {
        resolver = PapiBridge::apply;
    }

    public static void disable() {
        resolver = null;
    }

    public static void use(BiFunction<Player, String, String> custom) {
        resolver = custom;
    }

    public static boolean isEnabled() {
        return resolver != null;
    }

    public static String apply(Player player, String raw) {
        if (player == null) return HexColors.translate(raw);
        return resolve(player, raw);
    }

    public static String applyServerWide(String raw) {
        return resolve(null, raw);
    }

    public static String applyRaw(Player player, String raw) {
        BiFunction<Player, String, String> current = resolver;
        if (current == null || raw == null || raw.indexOf('%') < 0) return raw;
        try {
            String out = current.apply(player, raw);
            return out == null ? raw : out;
        } catch (RuntimeException | LinkageError e) {
            report(raw, e);
            return raw;
        }
    }

    private static String resolve(Player player, String raw) {
        String text = HexColors.translate(raw);
        BiFunction<Player, String, String> current = resolver;
        if (current == null || text == null || text.indexOf('%') < 0) return text;
        try {
            String out = current.apply(player, text);
            return out == null ? text : HexColors.translateAmpersand(HexColors.translate(out));
        } catch (RuntimeException | LinkageError e) {
            report(text, e);
            return text;
        }
    }

    private static void report(String text, Throwable error) {
        String key = identifier(text);
        if (!REPORTED.add(key)) return;
        NewBedwars plugin = NewBedwars.plugin;
        if (plugin == null) return;
        plugin.getLogger().log(Level.WARNING, "PlaceholderAPI failed to expand " + key
                + " (further errors for it are not logged)", error);
    }

    static String identifier(String text) {
        int start = text.indexOf('%');
        int end = start < 0 ? -1 : text.indexOf('%', start + 1);
        return end > start ? text.substring(start, end + 1) : text.length() > 40 ? text.substring(0, 40) : text;
    }

    static void resetReported() {
        REPORTED.clear();
    }
}
