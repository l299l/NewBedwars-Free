package com.l299l.newbedwars.display;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.RenderType;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HealthBoardsTest {
    private MockedStatic<Bukkit> bukkit;
    private Scoreboard board;
    private Objective below;
    private Objective tab;
    private Score belowScore;
    private Score tabScore;
    private HealthBoards health;
    private Player target;

    @BeforeEach
    void setUp() {
        bukkit = Mockito.mockStatic(Bukkit.class);
        board = mock(Scoreboard.class);
        below = mock(Objective.class);
        tab = mock(Objective.class);
        belowScore = mock(Score.class);
        tabScore = mock(Score.class);
        when(below.getScore(anyString())).thenReturn(belowScore);
        when(tab.getScore(anyString())).thenReturn(tabScore);
        when(board.registerNewObjective(ArgumentMatchers.eq(HealthBoards.BELOW_NAME), nullable(Criteria.class), any(Component.class))).thenReturn(below);
        when(board.registerNewObjective(ArgumentMatchers.eq(HealthBoards.TAB), nullable(Criteria.class), any(Component.class))).thenReturn(tab);
        when(board.getObjective(HealthBoards.BELOW_NAME)).thenReturn(null, below);
        when(board.getObjective(HealthBoards.TAB)).thenReturn(null, tab);
        target = mock(Player.class);
        when(target.getName()).thenReturn("Steve");
        when(target.getHealth()).thenReturn(13.2);
        health = new HealthBoards(board);
    }

    @AfterEach
    void tearDown() {
        bukkit.close();
    }

    @Test
    void belowNameShowsTheRenderedFormatInsteadOfTheNumber() {
        Map<Player, Component> formats = new LinkedHashMap<>();
        formats.put(target, Component.text("13 hearts"));
        health.syncBelowName(formats, Component.empty());
        verify(below).setDisplaySlot(DisplaySlot.BELOW_NAME);
        verify(belowScore).setScore(14);
        verify(belowScore).numberFormat(any(NumberFormat.class));
    }

    @Test
    void belowNameResendsOnlyWhatChanged() {
        Map<Player, Component> formats = new LinkedHashMap<>();
        formats.put(target, Component.text("a"));
        health.syncBelowName(formats, Component.empty());
        health.syncBelowName(formats, Component.empty());
        verify(belowScore, times(1)).setScore(14);
        verify(belowScore, times(1)).numberFormat(any(NumberFormat.class));
        when(target.getHealth()).thenReturn(6.0);
        health.setBelowName(target, Component.text("a"));
        verify(belowScore).setScore(6);
        verify(belowScore, times(1)).numberFormat(any(NumberFormat.class));
    }

    @Test
    void belowNameTitleIsSentOnlyWhenItChanges() {
        Map<Player, Component> formats = Map.of(target, Component.text("20"));
        health.syncBelowName(formats, Component.text("hp"));
        health.syncBelowName(formats, Component.text("hp"));
        verify(below, times(1)).displayName(Component.text("hp"));
        health.syncBelowName(formats, Component.empty());
        verify(below).displayName(Component.empty());
    }

    @Test
    void belowNameDropsPlayersThatAreNoLongerTargets() {
        Map<Player, Component> formats = new LinkedHashMap<>();
        formats.put(target, Component.text("a"));
        health.syncBelowName(formats, Component.empty());
        Player other = mock(Player.class);
        when(other.getName()).thenReturn("Alex");
        when(other.getHealth()).thenReturn(20.0);
        when(below.getScore("Alex")).thenReturn(mock(Score.class));
        formats.clear();
        formats.put(other, Component.text("b"));
        health.syncBelowName(formats, Component.empty());
        verify(board).resetScores("Steve");
        health.syncBelowName(Map.of(), Component.empty());
        verify(below).unregister();
    }

    @Test
    void tabHealthUsesTheRequestedRenderType() {
        health.syncTab(RenderType.HEARTS, List.of(target));
        verify(tab).setDisplaySlot(DisplaySlot.PLAYER_LIST);
        verify(tab).setRenderType(RenderType.HEARTS);
        verify(tabScore).setScore(14);
        health.syncTab(RenderType.HEARTS, List.of(target));
        verify(tabScore, times(1)).setScore(14);
    }

    @Test
    void switchingTheRenderTypeRebuildsTheObjective() {
        health.syncTab(RenderType.HEARTS, List.of(target));
        health.syncTab(RenderType.INTEGER, List.of(target));
        verify(tab).unregister();
        verify(tab).setRenderType(RenderType.INTEGER);
    }

    @Test
    void noRenderTypeRemovesTheTabObjective() {
        health.syncTab(RenderType.HEARTS, List.of(target));
        health.syncTab(null, List.of(target));
        verify(tab).unregister();
        health.clear();
        verify(below, never()).unregister();
    }

    @Test
    void tabObjectiveUsesWritableDummyCriteria() {
        health.syncTab(RenderType.HEARTS, List.of(target));
        ArgumentCaptor<Criteria> criteria = ArgumentCaptor.forClass(Criteria.class);
        verify(board).registerNewObjective(ArgumentMatchers.eq(HealthBoards.TAB), criteria.capture(), any(Component.class));
        Assertions.assertEquals(Criteria.DUMMY, criteria.getValue());
        verify(tab).setRenderType(RenderType.HEARTS);
        verify(tabScore).setScore(14);
    }
}
