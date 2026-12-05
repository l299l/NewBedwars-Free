package com.l299l.newbedwars.display;

import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.utils.TeamColor;
import com.l299l.newbedwars.utils.TeamColorId;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.DyeColor;
import org.bukkit.configuration.ConfigurationSection;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

public final class TeamStyles {
    private static volatile Map<TeamColorId, TeamStyle> styles = defaults();

    private TeamStyles() {
    }

    private static Map<TeamColorId, TeamStyle> defaults() {
        Map<TeamColorId, TeamStyle> map = new EnumMap<>(TeamColorId.class);
        for (TeamColorId id : TeamColorId.values()) map.put(id, TeamStyle.vanilla(id));
        return map;
    }

    public static TeamStyle of(TeamColorId id) {
        TeamColorId key = id == null ? TeamColorId.WHITE : id;
        return styles.get(key);
    }

    public static TeamStyle of(Team team) {
        return of(team == null ? null : team.getColor());
    }

    public static void reset() {
        styles = defaults();
    }

    private static Map<String, DyeColor> woolColours() {
        Map<String, DyeColor> map = new LinkedHashMap<>();
        for (TeamColorId id : TeamColorId.values()) {
            DyeColor dye = TeamColor.dye(id);
            map.putIfAbsent(dye.name(), dye);
        }
        return map;
    }

    public static void load(ConfigurationSection root, Logger log) {
        Map<DyeColor, ConfigurationSection> entries = new EnumMap<>(DyeColor.class);
        ConfigurationSection section = root == null ? null : root.getConfigurationSection("Teams");
        if (section != null) {
            Map<String, DyeColor> wool = woolColours();
            for (String key : section.getKeys(false)) {
                DyeColor dye = wool.get(key.trim().toUpperCase(Locale.ROOT));
                ConfigurationSection entry = section.getConfigurationSection(key);
                if (dye == null || entry == null) {
                    if (log != null) log.warning("teams.yml: '" + key + "' is not a wool colour and was skipped");
                    continue;
                }
                entries.put(dye, entry);
            }
        }
        Map<TeamColorId, TeamStyle> loaded = defaults();
        for (TeamColorId id : TeamColorId.values()) {
            ConfigurationSection entry = entries.get(TeamColor.dye(id));
            if (entry != null) loaded.put(id, read(id, entry, log));
        }
        styles = loaded;
    }

    private static TeamStyle read(TeamColorId id, ConfigurationSection entry, Logger log) {
        TeamStyle base = TeamStyle.vanilla(id);
        TextColor text = color(entry.getString("Color"), log, id, "Color");
        if (text == null) text = base.text();
        NamedTextColor nameColor = named(entry.getString("NameColor"), log, id);
        if (nameColor == null) nameColor = base.nameColor();
        String gradient = entry.getString("Gradient");
        if (gradient != null && gradient.isBlank()) gradient = null;
        String shortName = entry.getString("Short");
        if (shortName != null && shortName.isBlank()) shortName = null;
        String name = entry.getString("Name");
        return new TeamStyle(id, text, gradient, nameColor, shortName, name == null || name.isBlank() ? base.nameTemplate() : name);
    }

    static TextColor color(String value, Logger log, TeamColorId id, String field) {
        if (value == null || value.isBlank()) return null;
        String trimmed = value.trim();
        TextColor parsed = trimmed.startsWith("#") ? TextColor.fromCSSHexString(trimmed) : NamedTextColor.NAMES.value(trimmed.toLowerCase(Locale.ROOT));
        if (parsed == null && log != null) log.warning("teams.yml: " + id + "." + field + " '" + value + "' is not a colour, using the default");
        return parsed;
    }

    static NamedTextColor named(String value, Logger log, TeamColorId id) {
        if (value == null || value.isBlank()) return null;
        NamedTextColor parsed = NamedTextColor.NAMES.value(value.trim().toLowerCase(Locale.ROOT));
        if (parsed == null && log != null) log.warning("teams.yml: " + id + ".NameColor '" + value + "' is not a named colour, using the default");
        return parsed;
    }
}
