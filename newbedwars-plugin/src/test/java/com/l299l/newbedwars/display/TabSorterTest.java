package com.l299l.newbedwars.display;

import com.l299l.newbedwars.apiimpl.ApiEvents;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.placeholder.PapiText;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TabSorterTest {
    private IArena arena;
    private Team red;
    private Team blue;
    private Player alice;
    private Player bob;
    private Player carl;
    private Player dina;
    private final List<Player> spectators = new ArrayList<>();
    private final AtomicLong millis = new AtomicLong();
    private TabSorter sorter;

    private Player player(String name, Team team, int kills, int finals) {
        Player p = mock(Player.class);
        UUID id = UUID.randomUUID();
        when(p.getName()).thenReturn(name);
        when(p.getUniqueId()).thenReturn(id);
        when(arena.getTeam(p)).thenReturn(team);
        GamePlayer gp = mock(GamePlayer.class);
        when(gp.getKills()).thenReturn(kills);
        when(gp.getFinalKills()).thenReturn(finals);
        when(arena.getPlayer(id)).thenReturn(gp);
        return p;
    }

    @BeforeEach
    void setUp() {
        arena = mock(IArena.class);
        red = mock(Team.class);
        blue = mock(Team.class);
        Map<String, Team> teams = new LinkedHashMap<>();
        teams.put("red", red);
        teams.put("blue", blue);
        when(arena.getTeams()).thenReturn(teams);
        when(arena.getSpectators()).thenAnswer(inv -> new ArrayList<>(spectators));
        alice = player("Alice", blue, 5, 1);
        bob = player("bob", red, 2, 0);
        carl = player("Carl", blue, 9, 3);
        dina = player("Dina", null, 0, 0);
        Set<UUID> ids = Set.of(alice.getUniqueId(), bob.getUniqueId(), carl.getUniqueId());
        when(arena.getPlayers()).thenReturn(ids);
        sorter = new TabSorter(millis::get);
    }

    @AfterEach
    void tearDown() {
        PapiText.disable();
    }

    private List<String> names(Player viewer, List<String> rules) {
        List<String> out = new ArrayList<>();
        for (Player p : sorter.order(viewer, arena, List.of(dina, carl, bob, alice), rules)) out.add(p.getName());
        return out;
    }

    @Test
    void defaultRulesSortByTeamOrderThenNameAndPlayersWithoutATeamLast() {
        assertEquals(List.of("bob", "Alice", "Carl", "Dina"), names(alice, List.of("team", "name")));
    }

    @Test
    void ownTeamComesFirstPerViewer() {
        assertEquals(List.of("Alice", "Carl", "bob", "Dina"), names(alice, List.of("own_team", "name")));
        assertEquals(List.of("bob", "Alice", "Carl", "Dina"), names(bob, List.of("own_team", "name")));
    }

    @Test
    void minusReversesARule() {
        assertEquals(List.of("Carl", "Alice", "bob", "Dina"), names(alice, List.of("-kills")));
        assertEquals(List.of("Dina", "Carl", "bob", "Alice"), names(alice, List.of("-name")));
    }

    @Test
    void killsAndFinalKillsUseTheGamePlayer() {
        assertEquals(List.of("Dina", "bob", "Alice", "Carl"), names(alice, List.of("kills")));
        assertEquals(List.of("Carl", "Alice", "bob", "Dina"), names(alice, List.of("-final_kills")));
    }

    @Test
    void aliveRuleSeparatesLivingPlayersFromSpectators() {
        spectators.add(bob);
        Set<UUID> living = Set.of(alice.getUniqueId(), carl.getUniqueId());
        when(arena.getPlayers()).thenReturn(living);
        List<String> first = names(alice, List.of("-alive", "name"));
        assertEquals(List.of("Alice", "Carl"), first.subList(0, 2));
        assertEquals(List.of("bob", "Dina"), first.subList(2, 4));
        List<String> last = names(alice, List.of("alive", "name"));
        assertEquals(List.of("bob", "Dina"), last.subList(0, 2));
    }

    @Test
    void placeholderRulesSortNumbersNumericallyAndTextAlphabetically() {
        Map<String, String> values = Map.of("Alice", "10", "bob", "9", "Carl", "100", "Dina", "n/a");
        PapiText.use((p, text) -> text.replace("%money%", values.get(p.getName())));
        assertEquals(List.of("bob", "Alice", "Carl", "Dina"), names(alice, List.of("%money%")));
        assertEquals(List.of("Dina", "Carl", "Alice", "bob"), names(alice, List.of("-%money%")));
    }

    @Test
    void placeholderRulesAreResolvedAtMostOncePerSecond() {
        AtomicInteger calls = new AtomicInteger();
        PapiText.use((p, text) -> {
            calls.incrementAndGet();
            return "1";
        });
        names(alice, List.of("%x%"));
        int first = calls.get();
        names(alice, List.of("%x%"));
        names(bob, List.of("%x%"));
        assertEquals(first, calls.get());
        millis.set(1001);
        names(alice, List.of("%x%"));
        assertEquals(first * 2, calls.get());
    }

    @Test
    void unresolvedPlaceholderSortsAsEmptyText() {
        PapiText.use((p, text) -> text);
        assertEquals(List.of("Alice", "bob", "Carl", "Dina"), names(alice, List.of("%x_y%")));
    }

    @Test
    void ranksAreUniqueEvenForEqualKeys() {
        assertEquals(4, sorter.order(alice, arena, List.of(dina, carl, bob, alice), List.of("own_team")).size());
    }

    private static final class SortEvents implements AutoCloseable {
        final MockedStatic<ApiEvents> events = Mockito.mockStatic(ApiEvents.class);
        final List<String> targets = new ArrayList<>();
        Map<String, String> overrides = Map.of();

        SortEvents() {
            events.when(() -> ApiEvents.tablistSort(ArgumentMatchers.any(), ArgumentMatchers.any(),
                    ArgumentMatchers.any(), ArgumentMatchers.anyString())).thenAnswer(inv -> {
                Player target = inv.getArgument(1);
                targets.add(target.getName());
                String key = inv.getArgument(3);
                return overrides.getOrDefault(target.getName(), key);
            });
        }

        @Override
        public void close() {
            events.close();
        }
    }

    @Test
    void sortEventIsFiredOncePerTargetAndOnlyWhenTheDefaultKeyChanges() {
        try (SortEvents sort = new SortEvents()) {
            names(alice, List.of("kills"));
            assertEquals(4, sort.targets.size());
            names(alice, List.of("kills"));
            assertEquals(4, sort.targets.size());
            when(arena.getPlayer(bob.getUniqueId())).thenReturn(null);
            names(alice, List.of("kills"));
            assertEquals(5, sort.targets.size());
            assertEquals("bob", sort.targets.get(4));
        }
    }

    @Test
    void sortEventKeyReplacesTheRankAndStaysCached() {
        try (SortEvents sort = new SortEvents()) {
            sort.overrides = Map.of("Dina", "");
            assertEquals(List.of("Dina", "bob", "Alice", "Carl"), names(alice, List.of("kills")));
            sort.overrides = Map.of();
            assertEquals(List.of("Dina", "bob", "Alice", "Carl"), names(alice, List.of("kills")));
        }
    }

    @Test
    void noSortEventWithoutRules() {
        try (SortEvents sort = new SortEvents()) {
            names(alice, List.of());
            assertEquals(0, sort.targets.size());
        }
    }

    @Test
    void forgetDropsTheRememberedKeys() {
        try (SortEvents sort = new SortEvents()) {
            names(alice, List.of("kills"));
            sorter.forget(bob);
            names(alice, List.of("kills"));
            assertEquals(5, sort.targets.size());
            assertEquals("bob", sort.targets.get(4));
        }
    }

    @Test
    void rankKeyOrdersLikeTheRules() {
        assertTrue(TabSorter.rankKey(List.of("kills"), List.of(1d)).compareTo(TabSorter.rankKey(List.of("kills"), List.of(2d))) < 0);
        assertTrue(TabSorter.rankKey(List.of("-kills"), List.of(1d)).compareTo(TabSorter.rankKey(List.of("-kills"), List.of(2d))) > 0);
        assertTrue(TabSorter.rankKey(List.of("name"), List.of("ab")).compareTo(TabSorter.rankKey(List.of("name"), List.of("abc"))) < 0);
        assertTrue(TabSorter.rankKey(List.of("-name"), List.of("ab")).compareTo(TabSorter.rankKey(List.of("-name"), List.of("abc"))) > 0);
        assertTrue(TabSorter.rankKey(List.of("x"), List.of(5d)).compareTo(TabSorter.rankKey(List.of("x"), List.of("a"))) < 0);
        assertTrue(TabSorter.rankKey(List.of("-x"), List.of(5d)).compareTo(TabSorter.rankKey(List.of("-x"), List.of("a"))) > 0);
    }
}
