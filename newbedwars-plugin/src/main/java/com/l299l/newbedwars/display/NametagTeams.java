package com.l299l.newbedwars.display;

import com.l299l.newbedwars.tablist.NametagConfig;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class NametagTeams {
    public static final String PREFIX = "nbw";

    public record Spec(String entry, Component prefix, Component suffix, NamedTextColor color, NametagConfig.Visibility visibility) {
    }

    private final Scoreboard scoreboard;
    private final Map<String, Spec> applied = new HashMap<>();

    public NametagTeams(Scoreboard scoreboard) {
        this.scoreboard = scoreboard;
    }

    public static String teamName(int rank) {
        return PREFIX + String.format("%05d", rank);
    }

    public void sync(List<Spec> ordered) {
        Map<String, Spec> desired = new LinkedHashMap<>();
        for (int rank = 0; rank < ordered.size(); rank++) desired.put(teamName(rank), ordered.get(rank));
        for (Map.Entry<String, Spec> entry : new HashMap<>(applied).entrySet()) {
            Spec want = desired.get(entry.getKey());
            Team team = scoreboard.getTeam(entry.getKey());
            if (want == null) {
                if (team != null) unregister(team);
                applied.remove(entry.getKey());
            } else if (!want.entry().equals(entry.getValue().entry())) {
                if (team != null) {
                    try {
                        team.removeEntry(entry.getValue().entry());
                    } catch (IllegalStateException ignored) {
                    }
                }
                applied.remove(entry.getKey());
            }
        }
        for (Map.Entry<String, Spec> entry : desired.entrySet()) {
            Spec want = entry.getValue();
            Spec have = applied.get(entry.getKey());
            if (want.equals(have)) continue;
            Team team = scoreboard.getTeam(entry.getKey());
            if (team == null) team = scoreboard.registerNewTeam(entry.getKey());
            if (have == null) team.addEntry(want.entry());
            team.prefix(want.prefix());
            team.suffix(want.suffix());
            if (want.color() != null) team.color(want.color());
            else if (have != null && have.color() != null) team.color(null);
            team.setOption(Team.Option.NAME_TAG_VISIBILITY, status(want.visibility()));
            applied.put(entry.getKey(), want);
        }
    }

    public static Team.OptionStatus status(NametagConfig.Visibility visibility) {
        return switch (visibility) {
            case ALWAYS -> Team.OptionStatus.ALWAYS;
            case TEAM -> Team.OptionStatus.FOR_OWN_TEAM;
            case NEVER -> Team.OptionStatus.NEVER;
        };
    }

    public int size() {
        return applied.size();
    }

    public void clear() {
        for (String name : applied.keySet()) {
            Team team = scoreboard.getTeam(name);
            if (team != null) unregister(team);
        }
        applied.clear();
    }

    private static void unregister(Team team) {
        try {
            team.unregister();
        } catch (IllegalStateException ignored) {
        }
    }
}
