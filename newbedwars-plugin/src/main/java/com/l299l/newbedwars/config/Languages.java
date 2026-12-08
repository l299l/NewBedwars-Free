package com.l299l.newbedwars.config;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.config.properties.LangMessages;
import com.l299l.newbedwars.config.properties.Properties;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public final class Languages {
    public static final String ENGLISH = "en";
    public static final String NAME_KEY = Msg.LANGUAGE_NAME.name();
    public static final List<String> BUNDLED = List.of("en", "pl", "de", "es", "fr", "ru");

    private static final Pattern CODE = Pattern.compile("[a-z0-9_\\-]{1,32}");
    private static final Map<String, List<String>> ALIASES = Map.of(
            "en", List.of("english"),
            "pl", List.of("polish", "pl_pl"),
            "de", List.of("german", "deutsch"),
            "es", List.of("spanish", "español"),
            "fr", List.of("french", "français"),
            "ru", List.of("russian", "русский"));
    private static final Map<String, String> BUNDLED_NAMES = Map.of(
            "en", "English", "pl", "Polski", "de", "Deutsch", "es", "Español", "fr", "Français", "ru", "Русский");
    private static final Map<String, String> LEGACY_ENUM = Map.of(
            "english", "en", "polish", "pl", "german", "de", "spanish", "es", "french", "fr", "russian", "ru");

    private static volatile Set<String> codes = new LinkedHashSet<>(BUNDLED);

    private Languages() {
    }

    public static boolean validCode(String code) {
        return code != null && CODE.matcher(code).matches();
    }

    public static void set(Collection<String> loaded) {
        Set<String> next = new LinkedHashSet<>();
        for (String code : BUNDLED) if (loaded.contains(code)) next.add(code);
        List<String> others = new ArrayList<>();
        for (String code : loaded) if (!next.contains(code)) others.add(code);
        others.sort(String::compareTo);
        next.addAll(others);
        if (!next.contains(ENGLISH)) {
            Set<String> withEnglish = new LinkedHashSet<>();
            withEnglish.add(ENGLISH);
            withEnglish.addAll(next);
            next = withEnglish;
        }
        codes = next;
    }

    public static void reset() {
        codes = new LinkedHashSet<>(BUNDLED);
    }

    public static List<String> codes() {
        return List.copyOf(codes);
    }

    public static boolean exists(String code) {
        return code != null && codes.contains(code.toLowerCase(Locale.ROOT));
    }

    public static boolean isBundled(String code) {
        return code != null && BUNDLED.contains(code);
    }

    public static String defaultCode() {
        String configured = Properties.DefaultLanguage;
        if (configured != null) {
            String code = configured.trim().toLowerCase(Locale.ROOT);
            if (codes.contains(code)) return code;
        }
        return ENGLISH;
    }

    public static String migrate(String stored) {
        if (stored == null) return null;
        String key = stored.trim().toLowerCase(Locale.ROOT);
        if (key.isEmpty()) return null;
        String legacy = LEGACY_ENUM.get(key);
        if (legacy != null) return legacy;
        return validCode(key) ? key : null;
    }

    public static List<String> aliases(String code) {
        List<String> out = new ArrayList<>(ALIASES.getOrDefault(code, List.of()));
        String name = ownName(code);
        if (name != null) {
            String lower = name.toLowerCase(Locale.ROOT);
            if (!lower.equals(code) && !out.contains(lower)) out.add(lower);
        }
        return out;
    }

    public static List<String> completions() {
        List<String> out = new ArrayList<>();
        for (String code : codes) {
            out.add(code);
            for (String alias : aliases(code)) if (!out.contains(alias)) out.add(alias);
        }
        return out;
    }

    public static String resolve(String input) {
        if (input == null) return null;
        String key = input.trim().toLowerCase(Locale.ROOT);
        if (key.isEmpty()) return null;
        if (codes.contains(key)) return key;
        for (String code : codes) {
            if (aliases(code).contains(key)) return code;
        }
        return null;
    }

    public static String forLocale(Locale locale) {
        if (locale == null) return null;
        String language = locale.getLanguage().toLowerCase(Locale.ROOT);
        if (language.isEmpty()) return null;
        String tag = locale.toString().toLowerCase(Locale.ROOT);
        if (codes.contains(tag)) return tag;
        return codes.contains(language) ? language : null;
    }

    public static String initialFor(Locale locale) {
        if (Properties.UseClientLocale) {
            String match = forLocale(locale);
            if (match != null) return match;
        }
        return defaultCode();
    }

    public static String name(String code) {
        if (code == null) return "";
        String own = ownName(code);
        if (own != null) return own;
        String bundled = BUNDLED_NAMES.get(code);
        return bundled != null ? bundled : code.toUpperCase(Locale.ROOT);
    }

    private static String ownName(String code) {
        NewBedwars plugin = NewBedwars.plugin;
        LangMessages lang = plugin == null ? null : plugin.getLangMessages();
        String own = lang == null ? null : lang.getOwn(code, NAME_KEY);
        return own == null || own.isBlank() ? null : own;
    }
}
