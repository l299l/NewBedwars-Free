package com.l299l.newbedwars.config;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.LinkedHashMap;
import java.util.Map;

public final class RemovedLanguageKeys {
    private static final String HELP = "HelpDesc-";
    private static final String ARENA_USAGE = "ArenaUsageDesc-";

    private RemovedLanguageKeys() {
    }

    public static boolean isRemoved(String path) {
        String top = path.contains(".") ? path.substring(0, path.indexOf('.')) : path;
        return top.startsWith(HELP) || top.startsWith(ARENA_USAGE);
    }

    public static Map<String, String> migrations(FileConfiguration before, FileConfiguration bundled, FileConfiguration after) {
        Map<String, String> moved = new LinkedHashMap<>();
        for (String key : before.getKeys(false)) {
            if (!isRemoved(key) || !before.isString(key)) continue;
            String name = key.startsWith(HELP) ? key.substring(HELP.length()) : key.substring(ARENA_USAGE.length());
            String target = "Cmd-" + name + "-Description";
            String fallback = bundled.getString(target);
            if (fallback == null) continue;
            String value = before.getString(key);
            if (value == null || value.equals(fallback)) continue;
            String current = after.getString(target);
            if (current == null || current.equals(fallback)) moved.put(target, value);
        }
        return moved;
    }
}
