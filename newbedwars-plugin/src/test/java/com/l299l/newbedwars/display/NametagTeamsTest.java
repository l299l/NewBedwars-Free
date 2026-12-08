package com.l299l.newbedwars.display;

import com.l299l.newbedwars.tablist.NametagConfig;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NametagTeamsTest {
    private Scoreboard board;
    private final Map<String, Team> teams = new HashMap<>();
    private NametagTeams nametags;

    private static NametagTeams.Spec spec(String entry, String prefix, NamedTextColor color) {
        return new NametagTeams.Spec(entry, Component.text(prefix), Component.empty(), color, NametagConfig.Visibility.ALWAYS);
    }

    @BeforeEach
    void setUp() {
        board = mock(Scoreboard.class);
        when(board.getTeam(anyString())).thenAnswer(inv -> teams.get(inv.<String>getArgument(0)));
        when(board.registerNewTeam(anyString())).thenAnswer(inv -> {
            Team team = mock(Team.class);
            teams.put(inv.getArgument(0), team);
            return team;
        });
        nametags = new NametagTeams(board);
    }

    @Test
    void teamNamesFollowTheRankAndFitSixteenCharacters() {
        assertEquals("nbw00000", NametagTeams.teamName(0));
        assertEquals("nbw00042", NametagTeams.teamName(42));
        assertEquals(8, NametagTeams.teamName(99999).length());
        assertEquals(true, NametagTeams.teamName(1).compareTo(NametagTeams.teamName(2)) < 0);
    }

    @Test
    void everyTargetGetsATeamInRankOrder() {
        nametags.sync(List.of(spec("A", "[R] ", NamedTextColor.RED), spec("B", "[B] ", NamedTextColor.BLUE)));
        verify(teams.get("nbw00000")).addEntry("A");
        verify(teams.get("nbw00001")).addEntry("B");
        verify(teams.get("nbw00001")).prefix(Component.text("[B] "));
        verify(teams.get("nbw00001")).color(NamedTextColor.BLUE);
    }

    @Test
    void unchangedSpecsAreNotResent() {
        nametags.sync(List.of(spec("A", "x", null)));
        nametags.sync(List.of(spec("A", "x", null)));
        verify(teams.get("nbw00000"), times(1)).prefix(Component.text("x"));
        verify(board, times(1)).registerNewTeam("nbw00000");
        verify(teams.get("nbw00000"), never()).color(NamedTextColor.RED);
    }

    @Test
    void changedPrefixIsUpdatedInPlace() {
        nametags.sync(List.of(spec("A", "x", null)));
        nametags.sync(List.of(spec("A", "y", null)));
        verify(teams.get("nbw00000")).prefix(Component.text("y"));
        verify(teams.get("nbw00000"), times(1)).addEntry("A");
    }

    @Test
    void reorderingMovesEntriesBetweenTeamsRemovingBeforeAdding() {
        nametags.sync(List.of(spec("A", "", null), spec("B", "", null)));
        Team first = teams.get("nbw00000");
        Team second = teams.get("nbw00001");
        nametags.sync(List.of(spec("B", "", null), spec("A", "", null)));
        var order = inOrder(first, second);
        order.verify(first).removeEntry("A");
        verify(second).removeEntry("B");
        verify(first).addEntry("B");
        verify(second, times(2)).addEntry(anyString());
    }

    @Test
    void shrinkingUnregistersTheLeftOverTeams() {
        nametags.sync(List.of(spec("A", "", null), spec("B", "", null)));
        nametags.sync(List.of(spec("A", "", null)));
        verify(teams.get("nbw00001")).unregister();
        assertEquals(1, nametags.size());
    }

    @Test
    void visibilityMapsToTheVanillaOptions() {
        assertEquals(Team.OptionStatus.ALWAYS, NametagTeams.status(NametagConfig.Visibility.ALWAYS));
        assertEquals(Team.OptionStatus.FOR_OWN_TEAM, NametagTeams.status(NametagConfig.Visibility.TEAM));
        assertEquals(Team.OptionStatus.NEVER, NametagTeams.status(NametagConfig.Visibility.NEVER));
    }

    @Test
    void clearUnregistersEverything() {
        nametags.sync(List.of(spec("A", "", null)));
        nametags.clear();
        verify(teams.get("nbw00000")).unregister();
        assertEquals(0, nametags.size());
    }
}
