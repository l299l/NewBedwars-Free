package com.l299l.newbedwars.scoreboard;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScoreboardFitTest {

    @Test
    void eightTeamsDefaultLayoutFitsFifteenAndKeepsLastLine() {
        List<String> lines = new ArrayList<>(List.of("date", " ", "Phase", "time", "  "));
        for (int i = 0; i < 8; i++) lines.add("team" + i);
        lines.addAll(List.of("   ", "Beds Broken", "    ", "server"));
        assertEquals(17, lines.size());
        List<String> fitted = ScoreboardManager.fitLines(lines);
        assertEquals(15, fitted.size());
        assertEquals("server", fitted.get(14));
        assertTrue(fitted.contains("Beds Broken"));
        assertFalse(fitted.contains("    "));
    }

    @Test
    void nonBlankLinesAreCutFromTheEnd() {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < 20; i++) lines.add("line" + i);
        assertEquals(lines.subList(0, 15), ScoreboardManager.fitLines(lines));
    }

    @Test
    void shortListUnchanged() {
        List<String> lines = List.of("a", " ", "b");
        assertEquals(lines, ScoreboardManager.fitLines(lines));
    }
}
