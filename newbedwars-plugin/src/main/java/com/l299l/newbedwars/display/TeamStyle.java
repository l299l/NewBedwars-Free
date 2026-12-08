package com.l299l.newbedwars.display;

import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.text.TextParser;
import com.l299l.newbedwars.utils.TeamColor;
import com.l299l.newbedwars.utils.TeamColorId;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.DyeColor;
import org.bukkit.inventory.meta.trim.ArmorTrim;

import java.util.Locale;

public record TeamStyle(TeamColorId id, TextColor text, String gradient, NamedTextColor nameColor, String shortName, String nameTemplate, ArmorTrim trim) {
    public static TeamStyle vanilla(TeamColorId id) {
        return new TeamStyle(id, id.vanilla(), null, id.vanilla(), null, defaultNameTemplate(id), null);
    }

    public static String defaultNameTemplate(TeamColorId id) {
        return "{lang:TeamName-" + id.name() + "}";
    }

    public DyeColor dye() {
        return TeamColor.dye(id);
    }

    public boolean hasGradient() {
        return gradient != null && !gradient.isBlank();
    }

    public Component name(String name) {
        if (name == null || name.isEmpty()) return Component.empty();
        if (hasGradient()) return TextParser.parse(gradient + TextParser.escape(name));
        return Component.text(name, text);
    }

    public Component tint(Component component) {
        return hasGradient() ? component : component.colorIfAbsent(text);
    }

    public String shortOf(String displayName) {
        if (shortName != null && !shortName.isEmpty()) return shortName;
        if (displayName == null || displayName.isEmpty()) return "";
        return displayName.substring(0, 1).toUpperCase(Locale.ROOT);
    }

    public String hex() {
        return text.asHexString().toUpperCase(Locale.ROOT);
    }

    public String legacyPrefix() {
        String probe = TextOut.legacy(Component.text("x", text));
        return probe.substring(0, probe.length() - 1);
    }

    public String miniTag() {
        return text instanceof NamedTextColor named ? "<" + NamedTextColor.NAMES.key(named) + ">" : "<" + text.asHexString() + ">";
    }
}
