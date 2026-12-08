package com.l299l.newbedwars.scoreboard;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class SidebarLines {
    private final Scoreboard scoreboard;
    private final Objective objective;
    private final List<Component> lefts = new ArrayList<>();
    private final List<Component> rights = new ArrayList<>();
    private final List<Integer> scores = new ArrayList<>();

    public SidebarLines(Scoreboard scoreboard, Objective objective) {
        this.scoreboard = scoreboard;
        this.objective = objective;
    }

    public static String entry(int row) {
        return "​".repeat(row + 1);
    }

    public void apply(List<SidebarRow> rows) {
        int size = rows.size();
        for (int i = size; i < lefts.size(); i++) scoreboard.resetScores(entry(i));
        while (lefts.size() > size) {
            int last = lefts.size() - 1;
            lefts.remove(last);
            rights.remove(last);
            scores.remove(last);
        }
        for (int i = 0; i < size; i++) {
            SidebarRow row = rows.get(i);
            Score score = objective.getScore(entry(i));
            boolean fresh = i >= lefts.size();
            int value = size - i;
            if (fresh || scores.get(i) != value) score.setScore(value);
            if (fresh || !row.left().equals(lefts.get(i))) score.customName(row.left());
            if (fresh ? row.right() != null : !Objects.equals(row.right(), rights.get(i))) {
                score.numberFormat(row.right() == null ? null : NumberFormat.fixed(row.right()));
            }
            if (fresh) {
                lefts.add(row.left());
                rights.add(row.right());
                scores.add(value);
            } else {
                lefts.set(i, row.left());
                rights.set(i, row.right());
                scores.set(i, value);
            }
        }
    }

    public int size() {
        return lefts.size();
    }

    public void clear() {
        for (int i = 0; i < lefts.size(); i++) scoreboard.resetScores(entry(i));
        lefts.clear();
        rights.clear();
        scores.clear();
    }
}
