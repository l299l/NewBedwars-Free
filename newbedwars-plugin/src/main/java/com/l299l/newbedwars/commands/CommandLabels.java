package com.l299l.newbedwars.commands;

import java.util.Locale;

public final class CommandLabels {
    private CommandLabels() {
    }

    public static String name(String label) {
        String name = label.toLowerCase(Locale.ROOT);
        int colon = name.indexOf(':');
        return colon >= 0 ? name.substring(colon + 1) : name;
    }

    public static String[] parts(String line) {
        return line.trim().split("\\s+");
    }

    public static String root(String line) {
        String[] parts = parts(line);
        if (parts.length == 0 || parts[0].length() < 2) return null;
        return name(parts[0].substring(1));
    }

    public static String fullLabel(String line) {
        String[] parts = parts(line);
        if (parts.length == 0 || parts[0].length() < 2) return null;
        return parts[0].substring(1).toLowerCase(Locale.ROOT);
    }
}
