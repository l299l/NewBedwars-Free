package com.l299l.newbedwars.display;

import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.utils.TeamColor;
import com.l299l.newbedwars.utils.TeamColorId;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.DyeColor;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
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
        Map<DyeColor, ArmorTrim> trims = new EnumMap<>(DyeColor.class);
        for (Map.Entry<DyeColor, ConfigurationSection> e : entries.entrySet()) {
            ArmorTrim trim = trim(e.getValue().getConfigurationSection("Trim"), log, e.getKey().name());
            if (trim != null) trims.put(e.getKey(), trim);
        }
        Map<TeamColorId, TeamStyle> loaded = defaults();
        for (TeamColorId id : TeamColorId.values()) {
            ConfigurationSection entry = entries.get(TeamColor.dye(id));
            if (entry != null) loaded.put(id, read(id, entry, log, trims.get(TeamColor.dye(id))));
        }
        styles = loaded;
    }

    private static TeamStyle read(TeamColorId id, ConfigurationSection entry, Logger log, ArmorTrim trim) {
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
        return new TeamStyle(id, text, gradient, nameColor, shortName, name == null || name.isBlank() ? base.nameTemplate() : name, trim);
    }

    static ArmorTrim trim(ConfigurationSection section, Logger log, String id) {
        if (section == null) return null;
        String patternValue = blankToNull(section.getString("Pattern"));
        String materialValue = blankToNull(section.getString("Material"));
        if (patternValue == null && materialValue == null) return null;
        TrimPattern pattern = null;
        TrimMaterial material = null;
        boolean ok = true;
        if (patternValue != null) {
            NamespacedKey key = key(patternValue);
            pattern = key == null ? null : RegistryAccess.registryAccess().getRegistry(RegistryKey.TRIM_PATTERN).get(key);
            if (pattern == null) {
                ok = false;
                if (log != null) log.warning("teams.yml: " + id + ".Trim.Pattern '" + patternValue + "' is not a trim pattern, no trim is applied");
            }
        }
        if (materialValue != null) {
            NamespacedKey key = key(materialValue);
            material = key == null ? null : RegistryAccess.registryAccess().getRegistry(RegistryKey.TRIM_MATERIAL).get(key);
            if (material == null) {
                ok = false;
                if (log != null) log.warning("teams.yml: " + id + ".Trim.Material '" + materialValue + "' is not a trim material, no trim is applied");
            }
        }
        if (patternValue == null || materialValue == null) {
            if (ok && log != null) log.warning("teams.yml: " + id + ".Trim needs both Pattern and Material, no trim is applied");
            return null;
        }
        return ok ? new ArmorTrim(material, pattern) : null;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static NamespacedKey key(String value) {
        String lower = value.toLowerCase(Locale.ROOT);
        return NamespacedKey.fromString(lower.contains(":") ? lower : "minecraft:" + lower);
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
