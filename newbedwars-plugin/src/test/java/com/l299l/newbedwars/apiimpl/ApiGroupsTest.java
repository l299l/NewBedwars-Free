package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.events.MapVoteEvent;
import com.l299l.newbedwars.api.group.GroupResult;
import com.l299l.newbedwars.apiimpl.view.ApiArenaGroup;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.group.ArenaGroup;
import com.l299l.newbedwars.arena.group.ArenaGroupManager;
import com.l299l.newbedwars.arena.group.MapVote;
import com.l299l.newbedwars.arena.team.Team;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class ApiGroupsTest {
    private MockedStatic<Bukkit> bukkit;
    private PluginManager plugins;
    private ArenaGroupManager groups;

    @BeforeEach
    void setUp() {
        bukkit = mockStatic(Bukkit.class);
        plugins = mock(PluginManager.class);
        bukkit.when(Bukkit::getPluginManager).thenReturn(plugins);
        NewBedwars.plugin = mock(NewBedwars.class);
        when(NewBedwars.plugin.getDataFolder()).thenReturn(new File("target/api-groups-test"));
        when(NewBedwars.plugin.getLogger()).thenReturn(Logger.getLogger("test"));
        groups = new ArenaGroupManager();
    }

    @AfterEach
    void tearDown() {
        new ArenaGroupManager();
        ArenaRegistry.clear();
        NewBedwars.plugin = null;
        bukkit.close();
    }

    private IArena arena(String name, int teams, int size) {
        IArena arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn(name);
        when(arena.getMaxInTeam()).thenReturn(size);
        Map<String, Team> map = teams == 2 ? Map.of("a", mock(Team.class), "b", mock(Team.class)) : Map.of("a", mock(Team.class));
        when(arena.getTeams()).thenAnswer(inv -> map);
        ArenaRegistry.register(name, arena);
        return arena;
    }

    @Test
    void groupsAreCreatedFilledAndDeleted() {
        arena("One", 2, 1);
        arena("Two", 2, 1);
        arena("Odd", 1, 1);
        assertEquals(GroupResult.INVALID_NAME, ApiGroups.create("a b", null));
        assertEquals(GroupResult.NAME_IS_ARENA, ApiGroups.create("One", null));
        assertEquals(GroupResult.SUCCESS, ApiGroups.create("solo", null));
        assertEquals(GroupResult.EXISTS, ApiGroups.create("SOLO", null));
        assertEquals(GroupResult.NOT_FOUND, ApiGroups.addArena("none", "One"));
        assertEquals(GroupResult.ARENA_NOT_FOUND, ApiGroups.addArena("solo", "Nope"));
        assertEquals(GroupResult.SUCCESS, ApiGroups.addArena("solo", "one"));
        assertEquals(GroupResult.ALREADY_IN_GROUP, ApiGroups.addArena("solo", "One"));
        assertEquals(GroupResult.INCOMPATIBLE, ApiGroups.addArena("solo", "Odd"));
        ApiGroups.create("duo", null);
        assertEquals(GroupResult.IN_OTHER_GROUP, ApiGroups.addArena("duo", "One"));
        assertEquals(List.of("One"), groups.group("solo").getArenas());
        assertEquals(GroupResult.SUCCESS, ApiGroups.removeArena("solo", "ONE"));
        assertEquals(GroupResult.NOT_IN_GROUP, ApiGroups.removeArena("solo", "One"));
        assertEquals(GroupResult.SUCCESS, ApiGroups.delete("solo"));
        assertEquals(GroupResult.NOT_FOUND, ApiGroups.delete("solo"));
    }

    @Test
    void networkManagedGroupsCanNotBeChanged() {
        groups.useNetwork(List.of(new ArenaGroup("net", "PAPER")));
        assertEquals(GroupResult.UNAVAILABLE, ApiGroups.create("x", null));
        assertEquals(GroupResult.UNAVAILABLE, ApiGroups.delete("net"));
    }

    @Test
    void aGroupWithoutAVoteHasNone() {
        ApiGroups.create("solo", null);
        ApiArenaGroup view = new ApiArenaGroup(groups.group("solo"));
        assertTrue(view.getVotes().isEmpty());
        assertTrue(view.getVote().isEmpty());
    }

    @Test
    void weightsAreCountedAndAReplacedVoteCountsOnce() {
        MapVote vote = new MapVote();
        UUID voter = UUID.randomUUID();
        vote.vote(voter, "One", 5);
        vote.vote(UUID.randomUUID(), "two");
        assertEquals(Map.of("one", 5, "two", 1).get("one"), vote.votes("ONE"));
        vote.vote(voter, "two", 3);
        assertEquals(0, vote.votes("one"));
        assertEquals(4, vote.votes("two"));
        vote.removeVoter(voter);
        assertEquals(1, vote.votes("two"));
    }

    @Test
    void listenersSetTheWeightWhichIsClamped() {
        doAnswer(inv -> {
            MapVoteEvent event = inv.getArgument(0);
            assertEquals(1, event.getWeight());
            event.setWeight(500);
            assertEquals(100, event.getWeight());
            event.setWeight(-3);
            assertEquals(1, event.getWeight());
            event.setWeight(2);
            return null;
        }).when(plugins).callEvent(any(MapVoteEvent.class));
        IArena host = arena("One", 2, 1);
        assertEquals(2, ApiEvents.mapVote(host, mock(Player.class), host));
    }
}
