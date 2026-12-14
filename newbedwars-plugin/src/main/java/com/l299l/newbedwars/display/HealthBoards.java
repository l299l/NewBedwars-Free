package com.l299l.newbedwars.display;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.RenderType;
import org.bukkit.scoreboard.Scoreboard;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class HealthBoards {
    public static final String BELOW_NAME = "nbw_bn";
    public static final String TAB = "nbw_th";

    private final Scoreboard scoreboard;
    private final Map<String, Component> belowFormats = new HashMap<>();
    private final Map<String, Integer> belowValues = new HashMap<>();
    private final Map<String, Integer> tabValues = new HashMap<>();
    private RenderType tabType;
    private Component belowTitle = Component.empty();

    public HealthBoards(Scoreboard scoreboard) {
        this.scoreboard = scoreboard;
    }

    public static int health(Player player) {
        return (int) Math.ceil(player.getHealth());
    }

    public void syncBelowName(Map<Player, Component> formats, Component title) {
        if (formats.isEmpty()) {
            clearBelowName();
            return;
        }
        Objective objective = scoreboard.getObjective(BELOW_NAME);
        if (objective == null) {
            objective = scoreboard.registerNewObjective(BELOW_NAME, Criteria.DUMMY, Component.empty());
            objective.setDisplaySlot(DisplaySlot.BELOW_NAME);
            belowFormats.clear();
            belowValues.clear();
            belowTitle = Component.empty();
        }
        if (!title.equals(belowTitle)) {
            objective.displayName(title);
            belowTitle = title;
        }
        Set<String> keep = new HashSet<>();
        for (Map.Entry<Player, Component> entry : formats.entrySet()) {
            String name = entry.getKey().getName();
            keep.add(name);
            int value = health(entry.getKey());
            var score = objective.getScore(name);
            if (!Integer.valueOf(value).equals(belowValues.get(name))) {
                score.setScore(value);
                belowValues.put(name, value);
            }
            if (!entry.getValue().equals(belowFormats.get(name))) {
                score.numberFormat(NumberFormat.fixed(entry.getValue()));
                belowFormats.put(name, entry.getValue());
            }
        }
        for (String name : new HashSet<>(belowValues.keySet())) {
            if (keep.contains(name)) continue;
            scoreboard.resetScores(name);
            belowValues.remove(name);
            belowFormats.remove(name);
        }
    }

    public void syncTab(RenderType type, Iterable<Player> targets) {
        if (type == null) {
            clearTab();
            return;
        }
        Objective objective = scoreboard.getObjective(TAB);
        if (objective != null && type != tabType) {
            objective.unregister();
            objective = null;
            tabValues.clear();
        }
        if (objective == null) {
            objective = scoreboard.registerNewObjective(TAB, Criteria.DUMMY, Component.empty());
            objective.setDisplaySlot(DisplaySlot.PLAYER_LIST);
            objective.setRenderType(type);
            tabType = type;
            tabValues.clear();
        }
        Set<String> keep = new HashSet<>();
        for (Player target : targets) {
            String name = target.getName();
            keep.add(name);
            int value = health(target);
            if (!Integer.valueOf(value).equals(tabValues.get(name))) {
                objective.getScore(name).setScore(value);
                tabValues.put(name, value);
            }
        }
        for (String name : new HashSet<>(tabValues.keySet())) {
            if (keep.contains(name)) continue;
            scoreboard.resetScores(name);
            tabValues.remove(name);
        }
    }

    public void setBelowName(Player target, Component format) {
        Objective objective = scoreboard.getObjective(BELOW_NAME);
        if (objective == null) return;
        String name = target.getName();
        int value = health(target);
        var score = objective.getScore(name);
        if (!Integer.valueOf(value).equals(belowValues.get(name))) {
            score.setScore(value);
            belowValues.put(name, value);
        }
        if (!format.equals(belowFormats.get(name))) {
            score.numberFormat(NumberFormat.fixed(format));
            belowFormats.put(name, format);
        }
    }

    public void setTab(Player target) {
        Objective objective = scoreboard.getObjective(TAB);
        if (objective == null) return;
        int value = health(target);
        if (!Integer.valueOf(value).equals(tabValues.get(target.getName()))) {
            objective.getScore(target.getName()).setScore(value);
            tabValues.put(target.getName(), value);
        }
    }

    public void clearBelowName() {
        Objective objective = scoreboard.getObjective(BELOW_NAME);
        if (objective != null) objective.unregister();
        belowFormats.clear();
        belowValues.clear();
    }

    public void clearTab() {
        Objective objective = scoreboard.getObjective(TAB);
        if (objective != null) objective.unregister();
        tabValues.clear();
        tabType = null;
    }

    public void clear() {
        clearBelowName();
        clearTab();
    }
}
