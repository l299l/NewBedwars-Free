package com.l299l.newbedwars.scoreboard;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SidebarLinesTest {
    private Scoreboard board;
    private Objective objective;
    private final Map<String, Score> scores = new HashMap<>();
    private SidebarLines sidebar;

    @BeforeEach
    void setUp() {
        board = mock(Scoreboard.class);
        objective = mock(Objective.class);
        when(objective.getScore(anyString())).thenAnswer(inv -> scores.computeIfAbsent(inv.getArgument(0), k -> mock(Score.class)));
        sidebar = new SidebarLines(board, objective);
    }

    private static SidebarRow row(String text) {
        return new SidebarRow(Component.text(text), null);
    }

    @Test
    void everyRowGetsItsOwnInvisibleEntryAndACustomName() {
        sidebar.apply(List.of(row("a"), row("a"), row("b")));
        assertEquals(3, scores.size());
        verify(scores.get(SidebarLines.entry(0))).customName(Component.text("a"));
        verify(scores.get(SidebarLines.entry(1))).customName(Component.text("a"));
        verify(scores.get(SidebarLines.entry(2))).customName(Component.text("b"));
        verify(scores.get(SidebarLines.entry(0))).setScore(3);
        verify(scores.get(SidebarLines.entry(2))).setScore(1);
        for (int i = 0; i < 3; i++) assertEquals("", SidebarLines.entry(i).replace("​", ""));
    }

    @Test
    void rowWithRightPartUsesAFixedNumberFormat() {
        sidebar.apply(List.of(new SidebarRow(Component.text("Kills"), Component.text("4"))));
        verify(scores.get(SidebarLines.entry(0))).numberFormat(any(NumberFormat.class));
        sidebar.apply(List.of(row("Kills")));
        verify(scores.get(SidebarLines.entry(0))).numberFormat(null);
    }

    @Test
    void unchangedRowsAreNotResent() {
        sidebar.apply(List.of(row("a"), new SidebarRow(Component.text("b"), Component.text("1"))));
        sidebar.apply(List.of(row("a"), new SidebarRow(Component.text("b"), Component.text("1"))));
        for (Score score : scores.values()) {
            verify(score, times(1)).customName(any(Component.class));
            verify(score, times(1)).setScore(anyInt());
        }
        verify(scores.get(SidebarLines.entry(1)), times(1)).numberFormat(any(NumberFormat.class));
    }

    @Test
    void changedTextOnlyTouchesThatRow() {
        sidebar.apply(List.of(row("a"), row("b")));
        sidebar.apply(List.of(row("a"), row("c")));
        verify(scores.get(SidebarLines.entry(0)), times(1)).customName(any(Component.class));
        verify(scores.get(SidebarLines.entry(1))).customName(Component.text("c"));
    }

    @Test
    void shrinkingResetsTheRemovedEntries() {
        sidebar.apply(List.of(row("a"), row("b"), row("c")));
        sidebar.apply(List.of(row("a")));
        verify(board).resetScores(SidebarLines.entry(1));
        verify(board).resetScores(SidebarLines.entry(2));
        verify(board, never()).resetScores(SidebarLines.entry(0));
        assertEquals(1, sidebar.size());
        sidebar.apply(List.of(row("a"), row("z")));
        verify(scores.get(SidebarLines.entry(1)), times(2)).customName(any(Component.class));
    }

    @Test
    void scoresShiftWhenTheRowCountChanges() {
        sidebar.apply(List.of(row("a"), row("b")));
        sidebar.apply(List.of(row("a"), row("b"), row("c")));
        verify(scores.get(SidebarLines.entry(0))).setScore(3);
        verify(scores.get(SidebarLines.entry(0))).setScore(2);
    }

    @Test
    void clearResetsEveryEntry() {
        sidebar.apply(List.of(row("a"), row("b")));
        sidebar.clear();
        verify(board).resetScores(SidebarLines.entry(0));
        verify(board).resetScores(SidebarLines.entry(1));
        assertEquals(0, sidebar.size());
    }

    @Test
    void fifteenRowCapKeepsTheLastNonBlankLine() {
        List<SidebarRow> rows = new ArrayList<>();
        for (int i = 0; i < 17; i++) rows.add(i % 2 == 1 ? SidebarRow.BLANK : row("l" + i));
        List<SidebarRow> fitted = ScoreboardManager.fitRows(rows);
        assertEquals(15, fitted.size());
        assertNotNull(fitted.get(14));
        assertEquals(Component.text("l16"), fitted.get(fitted.size() - 1).left());
    }
}
