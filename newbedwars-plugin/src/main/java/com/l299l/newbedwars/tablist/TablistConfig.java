package com.l299l.newbedwars.tablist;

import com.l299l.newbedwars.text.animation.Animations;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

public final class TablistConfig {
    public static final String DEFAULT_ID = "Default";

    public enum TabHealth {
        NONE,
        HEARTS,
        INTEGER
    }

    private final boolean lobbyEnabled;
    private final TablistSection lobby;
    private final boolean lobbyNametags;
    private final String lobbyScoreboard;
    private final BelowNameConfig belowName;
    private final TabHealth tabHealth;
    private final Map<String, TablistLayout> layouts;

    private TablistConfig(boolean lobbyEnabled, TablistSection lobby, boolean lobbyNametags, String lobbyScoreboard,
                          BelowNameConfig belowName, TabHealth tabHealth, Map<String, TablistLayout> layouts) {
        this.lobbyEnabled = lobbyEnabled;
        this.lobby = lobby;
        this.lobbyNametags = lobbyNametags;
        this.lobbyScoreboard = lobbyScoreboard;
        this.belowName = belowName;
        this.tabHealth = tabHealth;
        this.layouts = layouts;
    }

    public static TablistConfig empty() {
        return new TablistConfig(false, TablistSection.EMPTY, false, null, BelowNameConfig.OFF, TabHealth.NONE, new LinkedHashMap<>());
    }

    public static TablistConfig parse(ConfigurationSection root, Logger log) {
        if (root == null) return empty();
        ConfigurationSection lobbySection = root.getConfigurationSection("Lobby");
        boolean lobbyEnabled = lobbySection != null && lobbySection.getBoolean("Enabled", false);
        boolean lobbyNametags = lobbySection != null && lobbySection.getBoolean("Nametags", false);
        String lobbyScoreboard = lobbySection != null && lobbySection.get("Scoreboard") instanceof String s && !s.isBlank() ? s.trim() : null;
        TablistSection lobby = section(lobbySection, log);
        Map<String, TablistLayout> layouts = new LinkedHashMap<>();
        ConfigurationSection layoutsSection = root.getConfigurationSection("Layouts");
        if (layoutsSection != null) {
            for (String id : layoutsSection.getKeys(false)) {
                ConfigurationSection layout = layoutsSection.getConfigurationSection(id);
                if (layout == null) {
                    if (log != null) log.warning("tablists.yml: layout '" + id + "' is not a section and was skipped");
                    continue;
                }
                layouts.put(id, new TablistLayout(id, section(layout.getConfigurationSection("Waiting"), log),
                        section(layout.getConfigurationSection("Playing"), log),
                        section(layout.getConfigurationSection("Spectator"), log)));
            }
        }
        return new TablistConfig(lobbyEnabled, lobby, lobbyNametags, lobbyScoreboard, belowName(root.getConfigurationSection("BelowName")),
                tabHealth(root.getString("TabHealth"), log), layouts);
    }

    private static BelowNameConfig belowName(ConfigurationSection section) {
        if (section == null) return BelowNameConfig.OFF;
        String format = section.get("Format") instanceof String s && !s.isBlank() ? s : BelowNameConfig.DEFAULT_FORMAT;
        String title = section.get("Title") instanceof String s && !s.isBlank() ? s : "";
        return new BelowNameConfig(section.getBoolean("Enabled", false), format, title);
    }

    private static TabHealth tabHealth(String value, Logger log) {
        if (value == null || value.isBlank()) return TabHealth.NONE;
        try {
            return TabHealth.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            if (log != null) log.warning("tablists.yml: TabHealth '" + value + "' is not NONE, HEARTS or INTEGER; using NONE");
            return TabHealth.NONE;
        }
    }

    private static TablistSection section(ConfigurationSection section, Logger log) {
        if (section == null) return TablistSection.EMPTY;
        TabFrames headerFrames = frames(section, "Header");
        TabFrames footerFrames = frames(section, "Footer");
        List<String> header = headerFrames != null ? firstFrame(headerFrames) : lines(section, "Header");
        List<String> footer = footerFrames != null ? firstFrame(footerFrames) : lines(section, "Footer");
        return new TablistSection(header, footer, section.get("PlayerFormat") instanceof String s ? s : null,
                headerFrames, footerFrames, nametag(section.getConfigurationSection("Nametag"), log), sort(section));
    }

    private static List<String> firstFrame(TabFrames frames) {
        return frames.frames().isEmpty() ? List.of() : frames.frames().get(0);
    }

    private static List<String> sort(ConfigurationSection section) {
        if (!section.contains("Sort")) return null;
        List<String> rules = new ArrayList<>();
        if (section.isList("Sort")) {
            for (String rule : section.getStringList("Sort")) {
                if (rule != null && !rule.isBlank()) rules.add(rule.trim());
            }
        } else if (section.get("Sort") instanceof String single && !single.isBlank()) {
            rules.add(single.trim());
        }
        return rules;
    }

    private static NametagConfig nametag(ConfigurationSection section, Logger log) {
        if (section == null) return NametagConfig.EMPTY;
        NametagConfig.Visibility visibility = null;
        if (section.get("Visibility") instanceof String value && !value.isBlank()) {
            try {
                visibility = NametagConfig.Visibility.valueOf(value.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                if (log != null) log.warning("tablists.yml: Nametag Visibility '" + value + "' is not ALWAYS, TEAM or NEVER; using ALWAYS");
            }
        }
        return new NametagConfig(section.get("Enabled") instanceof Boolean b ? b : null,
                section.get("Prefix") instanceof String p ? p : null,
                section.get("Suffix") instanceof String s ? s : null, visibility);
    }

    private static TabFrames frames(ConfigurationSection section, String key) {
        ConfigurationSection animated = section.getConfigurationSection(key);
        if (animated == null || !animated.isList("Frames")) return null;
        List<List<String>> frames = new ArrayList<>();
        for (Object frame : animated.getList("Frames", List.of())) {
            if (frame instanceof List<?> list) {
                List<String> lines = new ArrayList<>();
                for (Object line : list) lines.add(String.valueOf(line));
                frames.add(lines);
            } else if (frame != null) {
                String text = String.valueOf(frame);
                frames.add(text.isEmpty() ? List.of() : List.of(text.split("\n", -1)));
            }
        }
        if (frames.isEmpty()) return null;
        return new TabFrames(frames, animated.getInt("Interval", 20));
    }

    private static List<String> lines(ConfigurationSection section, String key) {
        if (!section.contains(key)) return null;
        if (section.isList(key)) return section.getStringList(key);
        String single = section.getString(key);
        return single == null || single.isEmpty() ? List.of() : List.of(single);
    }

    public boolean isLobbyEnabled() {
        return lobbyEnabled;
    }

    public TablistSection lobby() {
        return lobby;
    }

    public boolean isLobbyNametags() {
        return lobbyNametags;
    }

    public String lobbyScoreboard() {
        return lobbyScoreboard;
    }

    public BelowNameConfig belowName() {
        return belowName;
    }

    public TabHealth tabHealth() {
        return tabHealth;
    }

    public Map<String, TablistLayout> layouts() {
        return layouts;
    }

    public TablistLayout find(String id) {
        if (id == null) return null;
        TablistLayout exact = layouts.get(id);
        if (exact != null) return exact;
        for (Map.Entry<String, TablistLayout> e : layouts.entrySet()) {
            if (e.getKey().equalsIgnoreCase(id)) return e.getValue();
        }
        return null;
    }

    public int fastestAnimation() {
        int shortest = 0;
        List<TablistSection> all = new ArrayList<>();
        all.add(lobby);
        for (TablistLayout layout : layouts.values()) {
            all.add(layout.waiting());
            all.add(layout.playing());
            all.add(layout.spectator());
        }
        for (TablistSection section : all) {
            shortest = shorter(shortest, section.headerFrames() == null ? 0 : section.headerFrames().interval());
            shortest = shorter(shortest, section.footerFrames() == null ? 0 : section.footerFrames().interval());
            shortest = shorter(shortest, templates(section));
        }
        return shortest;
    }

    private static int templates(TablistSection section) {
        int shortest = 0;
        List<String> texts = new ArrayList<>();
        if (section.header() != null) texts.addAll(section.header());
        if (section.footer() != null) texts.addAll(section.footer());
        if (section.headerFrames() != null) section.headerFrames().frames().forEach(texts::addAll);
        if (section.footerFrames() != null) section.footerFrames().frames().forEach(texts::addAll);
        if (section.playerFormat() != null) texts.add(section.playerFormat());
        for (String text : texts) shortest = shorter(shortest, Animations.shortestInterval(text));
        return shortest;
    }

    private static int shorter(int current, int candidate) {
        if (candidate <= 0) return current;
        return current == 0 ? candidate : Math.min(current, candidate);
    }
}
