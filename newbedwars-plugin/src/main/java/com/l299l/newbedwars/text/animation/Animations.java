package com.l299l.newbedwars.text.animation;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.LongSupplier;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Animations {
    private static final Pattern TAG = Pattern.compile("\\{anim:([A-Za-z0-9_.\\-]+)}");
    private static final LongSupplier REAL_CLOCK = () -> System.currentTimeMillis() / 50L;

    private static volatile Map<String, Animation> animations = Map.of();
    private static volatile LongSupplier clock = REAL_CLOCK;

    private Animations() {
    }

    public static void load(ConfigurationSection root, Logger log) {
        Map<String, Animation> loaded = new LinkedHashMap<>();
        ConfigurationSection section = root == null ? null : root.getConfigurationSection("Animations");
        if (section != null) {
            for (String name : section.getKeys(false)) {
                ConfigurationSection entry = section.getConfigurationSection(name);
                if (entry == null) {
                    if (log != null) log.warning("animations.yml: '" + name + "' is not a section and was skipped");
                    continue;
                }
                List<String> frames = new ArrayList<>(entry.getStringList("Frames"));
                if (frames.isEmpty()) {
                    if (log != null) log.warning("animations.yml: animation '" + name + "' has no Frames and was skipped");
                    continue;
                }
                loaded.put(name.toLowerCase(Locale.ROOT), new Animation(name, entry.getInt("Interval", 10), frames));
            }
        }
        animations = loaded;
    }

    public static void use(Map<String, Animation> custom, LongSupplier customClock) {
        Map<String, Animation> map = new LinkedHashMap<>();
        if (custom != null) custom.forEach((k, v) -> map.put(k.toLowerCase(Locale.ROOT), v));
        animations = map;
        clock = customClock == null ? REAL_CLOCK : customClock;
    }

    public static void reset() {
        animations = Map.of();
        clock = REAL_CLOCK;
    }

    public static long tick() {
        return clock.getAsLong();
    }

    public static Animation find(String name) {
        return name == null ? null : animations.get(name.toLowerCase(Locale.ROOT));
    }

    public static boolean contains(String template) {
        return template != null && template.contains("{anim:");
    }

    public static String expand(String template) {
        if (!contains(template)) return template;
        Matcher matcher = TAG.matcher(template);
        StringBuilder out = new StringBuilder(template.length() + 16);
        while (matcher.find()) {
            Animation animation = find(matcher.group(1));
            matcher.appendReplacement(out, Matcher.quoteReplacement(animation == null ? matcher.group() : animation.frameAt(tick())));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    public static int shortestInterval(String template) {
        if (!contains(template)) return 0;
        Matcher matcher = TAG.matcher(template);
        int shortest = 0;
        while (matcher.find()) {
            Animation animation = find(matcher.group(1));
            if (animation != null && (shortest == 0 || animation.interval() < shortest)) shortest = animation.interval();
        }
        return shortest;
    }
}
