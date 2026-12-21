package com.l299l.newbedwars.apiimpl;

import com.google.gson.JsonObject;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.edit.ArenaEditor;
import com.l299l.newbedwars.api.mode.PhaseInfo;
import com.l299l.newbedwars.api.registry.PhaseActionContext;
import com.l299l.newbedwars.api.registry.PhaseActionHandler;
import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.ExtraData;
import com.l299l.newbedwars.api.view.GamePlayerView;
import com.l299l.newbedwars.api.view.Gamerule;
import com.l299l.newbedwars.api.view.Region;
import com.l299l.newbedwars.apiimpl.edit.ApiEditor;
import com.l299l.newbedwars.apiimpl.view.ApiArena;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.gamerules.Gamerules;
import com.l299l.newbedwars.arena.phases.Phase;
import com.l299l.newbedwars.arena.phases.PhaseAction;
import com.l299l.newbedwars.arena.phases.PhaseActionRegistry;
import com.l299l.newbedwars.arena.phases.PhaseActionRun;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.events.gameplay.CombatTracker;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import com.l299l.newbedwars.utils.TeamColorId;
import com.l299l.newbedwars.arena.team.TeamBed;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.arena.shops.TeamUpgrades;
import com.l299l.newbedwars.arena.shops.TeamShop;
import com.l299l.newbedwars.apiimpl.view.ApiTeam;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ApiGameViewsTest {
    private IArena arena;
    private ApiArena view;
    private NewBedwars savedPlugin;
    private HashMap<String, Boolean> savedRules;

    @BeforeEach
    void setUp() {
        savedPlugin = NewBedwars.plugin;
        savedRules = new HashMap<>(Properties.DefaultGamerules);
        Properties.DefaultGamerules.clear();
        arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn("A1");
        when(arena.getSpectators()).thenReturn(new ArrayList<>());
        view = new ApiArena(arena);
    }

    @AfterEach
    void tearDown() {
        NewBedwars.plugin = savedPlugin;
        Properties.DefaultGamerules.clear();
        Properties.DefaultGamerules.putAll(savedRules);
        ArenaRegistry.clear();
    }

    private GamePlayer gamePlayer(Player player) {
        GamePlayer gp = mock(GamePlayer.class);
        when(gp.getPlayer()).thenReturn(player);
        when(gp.getExtra()).thenReturn(new JsonObject());
        return gp;
    }

    private Player player(String name) {
        Player player = mock(Player.class);
        when(player.getName()).thenReturn(name);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        return player;
    }

    @Test
    void everyGamerulesFieldHasAnEnumConstantAndEveryConstantWorks() throws Exception {
        int fields = 0;
        for (Field f : Gamerules.class.getDeclaredFields()) {
            if (f.getType() == Boolean.class && Modifier.isPublic(f.getModifiers())) fields++;
        }
        assertEquals(fields, Gamerule.values().length);
        Gamerules rules = new Gamerules();
        for (Gamerule rule : Gamerule.values()) {
            rules.setGamerule(rule.getKey(), true);
            assertEquals(Boolean.TRUE, rules.get(rule.getKey()), rule.name());
            assertEquals(Gamerules.class.getField(rule.getKey()).get(rules), true, rule.name());
            assertEquals(rule, Gamerule.byKey(rule.getKey().toLowerCase()).orElseThrow());
        }
        assertTrue(Gamerule.byKey("Nope").isEmpty());
        assertNull(rules.get("Nope"));
    }

    @Test
    void gamerulesAreReadPerRuleAndAsACopyAndUnsetReadsFalse() {
        Gamerules rules = new Gamerules();
        rules.AllowParties = true;
        rules.AllowTeamDamage = false;
        when(arena.getGamerules()).thenReturn(rules);

        assertTrue(view.getGamerule(Gamerule.ALLOW_PARTIES));
        assertFalse(view.getGamerule(Gamerule.ALLOW_TEAM_DAMAGE));
        assertFalse(view.getGamerule(Gamerule.RANDOM_TEAMS));
        Map<Gamerule, Boolean> all = view.getGamerules();
        assertEquals(Gamerule.values().length, all.size());
        assertTrue(all.get(Gamerule.ALLOW_PARTIES));
        all.put(Gamerule.ALLOW_PARTIES, false);
        assertTrue(view.getGamerule(Gamerule.ALLOW_PARTIES));

        when(arena.getGamerules()).thenReturn(null);
        assertFalse(view.getGamerule(Gamerule.ALLOW_PARTIES));
    }

    @Test
    void theEditorSetsAGameruleOnlyOnAWaitingArena() {
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getScheduler).thenReturn(mock(BukkitScheduler.class));
            NewBedwars.plugin = mock(NewBedwars.class);
            Gamerules rules = new Gamerules();
            when(arena.getGamerules()).thenReturn(rules);
            when(arena.status()).thenReturn(GameStatus.waiting);
            ArenaEditor editor = new ApiEditor(arena);

            editor.setGamerule(Gamerule.MAKE_SWORDS_PERMANENT, true);
            editor.setGamerule(Gamerule.MAKE_SWORDS_PERMANENT, false);
            editor.setGamerule(Gamerule.MAP_VOTE, true);

            assertEquals(Boolean.FALSE, rules.MakeSwordsPermanent);
            assertEquals(Boolean.TRUE, rules.MapVote);
            assertThrows(IllegalArgumentException.class, () -> editor.setGamerule(null, true));
        }
    }

    @Test
    void theEditorRefusesAGameruleOnARunningArena() {
        when(arena.status()).thenReturn(GameStatus.waiting);
        ArenaEditor editor = new ApiEditor(arena);
        when(arena.status()).thenReturn(GameStatus.playing);
        assertThrows(IllegalStateException.class, () -> editor.setGamerule(Gamerule.MAP_VOTE, true));
    }

    @Test
    void countdownIsOnlyThereWhileStarting() {
        when(arena.getPhaseTime()).thenReturn(12);
        for (GameStatus status : GameStatus.values()) {
            when(arena.status()).thenReturn(status);
            assertEquals(status == GameStatus.starting ? 12 : -1, view.getCountdown(), status.name());
        }
    }

    @Test
    void waitingLobbyAndTimingGettersReadTheArena() {
        World world = mock(World.class);
        Location spawn = new Location(world, 1, 2, 3);
        Location first = new Location(world, 5, 9, 5);
        Location second = new Location(world, 1, 2, 1);
        when(arena.getWaitingSpawn()).thenReturn(spawn);
        when(arena.getWaitingPos1()).thenReturn(first);
        when(arena.getWaitingPos2()).thenReturn(second);
        when(arena.getWaitingTime()).thenReturn(30);
        when(arena.getRespawnTime()).thenReturn(5);
        when(arena.getGameStartMillis()).thenReturn(123L);

        Location read = view.getWaitingSpawn().orElseThrow();
        assertEquals(spawn, read);
        assertNotSame(spawn, read);
        Region region = view.getWaitingRegion().orElseThrow();
        assertEquals(1, region.min().getBlockX());
        assertEquals(9, region.max().getBlockY());
        assertEquals(30, view.getWaitingTime());
        assertEquals(5, view.getRespawnTime());
        assertEquals(123L, view.getGameStartMillis());

        when(arena.getWaitingSpawn()).thenReturn(null);
        when(arena.getWaitingPos2()).thenReturn(null);
        assertTrue(view.getWaitingSpawn().isEmpty());
        assertTrue(view.getWaitingRegion().isEmpty());
    }

    @Test
    void scoreboardIdsAreACopy() {
        when(arena.getScoreboardIds()).thenReturn(Map.of("WaitingScoreboard", "custom"));
        assertEquals(Map.of("WaitingScoreboard", "custom"), view.getScoreboardIds());
        assertThrows(UnsupportedOperationException.class, () -> view.getScoreboardIds().clear());
        when(arena.getScoreboardIds()).thenReturn(null);
        assertTrue(view.getScoreboardIds().isEmpty());
    }

    @Test
    void phaseDurationIsMinusOneWithoutAPhase() {
        when(arena.status()).thenReturn(GameStatus.playing);
        when(arena.getCurrentGamePhase()).thenReturn("Diamond II");
        when(arena.getPhaseDuration()).thenReturn(360);
        assertEquals(360, view.getPhaseDuration());
        when(arena.getCurrentGamePhase()).thenReturn("");
        assertEquals(-1, view.getPhaseDuration());
        when(arena.getCurrentGamePhase()).thenReturn("Diamond II");
        when(arena.status()).thenReturn(GameStatus.waiting);
        assertEquals(-1, view.getPhaseDuration());
    }

    @Test
    void upcomingPhasesAreTheOnesAfterTheCurrentOne() {
        List<Phase> phases = List.of(new Phase("One", 60, List.of(new PhaseAction("DIAMOND_GENERATOR:2"))),
                new Phase("Two", 120, List.of()), new Phase("Three", 0, List.of(new PhaseAction("END_GAME:DRAW"))));
        when(arena.getPhaseList()).thenReturn(phases);

        when(arena.status()).thenReturn(GameStatus.waiting);
        assertEquals(List.of("One", "Two", "Three"), view.getUpcomingPhases().stream().map(PhaseInfo::name).toList());

        when(arena.status()).thenReturn(GameStatus.playing);
        when(arena.getCurrentPhaseIndex()).thenReturn(0);
        List<PhaseInfo> upcoming = view.getUpcomingPhases();
        assertEquals(List.of("Two", "Three"), upcoming.stream().map(PhaseInfo::name).toList());
        assertEquals(120, upcoming.get(0).duration());
        assertEquals(List.of("END_GAME:DRAW"), upcoming.get(1).actions());
        assertThrows(UnsupportedOperationException.class, () -> upcoming.get(1).actions().add("X"));

        when(arena.getCurrentPhaseIndex()).thenReturn(2);
        assertTrue(view.getUpcomingPhases().isEmpty());
        when(arena.getPhaseList()).thenReturn(List.of());
        assertTrue(view.getUpcomingPhases().isEmpty());
    }

    @Test
    void rejoinPlayersAreTheSlotOwners() {
        UUID id = UUID.randomUUID();
        when(arena.getRejoinSlots()).thenReturn(new HashMap<>(Map.of(id, 5L)));
        assertEquals(List.of(id), view.getRejoinPlayers());
        when(arena.getRejoinSlots()).thenReturn(null);
        assertTrue(view.getRejoinPlayers().isEmpty());
    }

    @Test
    void gamePlayersIncludeFinishedPlayersOnce() {
        Player alice = player("Alice");
        Player bob = player("Bob");
        GamePlayer aliceGp = gamePlayer(alice);
        GamePlayer bobGp = gamePlayer(bob);
        UUID aliceId = alice.getUniqueId();
        when(arena.getPlayers()).thenReturn(Set.of(aliceId));
        when(arena.getPlayer(aliceId)).thenReturn(aliceGp);
        when(arena.getFinishedPlayers()).thenReturn(List.of(bobGp, aliceGp));

        List<GamePlayerView> all = view.getGamePlayers();
        assertEquals(2, all.size());
        assertEquals(Set.of("Alice", "Bob"), Set.of(all.get(0).getName(), all.get(1).getName()));
        assertEquals(1, view.getGamePlayer(alice.getUniqueId()).stream().count());
        assertTrue(view.getGamePlayer(bob.getUniqueId()).isEmpty());
    }

    @Test
    void gamePlayerStateFollowsTheArena() {
        Player alice = player("Alice");
        UUID id = alice.getUniqueId();
        GamePlayer gp = gamePlayer(alice);
        ArrayList<Player> spectators = new ArrayList<>();
        when(arena.getSpectators()).thenReturn(spectators);
        when(arena.getPlayers()).thenReturn(Set.of(id));
        when(arena.getPlayer(id)).thenReturn(gp);
        GamePlayerView alive = view.getGamePlayer(id).orElseThrow();
        assertEquals("Alice", alive.getName());
        assertEquals(id, alive.getUuid());
        assertSame(alice, alive.getPlayer());
        assertEquals(GamePlayerView.State.ALIVE, alive.getState());

        when(gp.isRespawning()).thenReturn(true);
        when(gp.getRespawnSecondsLeft()).thenReturn(4);
        spectators.add(alice);
        assertEquals(GamePlayerView.State.RESPAWNING, alive.getState());
        assertEquals(4, alive.getRespawnSecondsLeft());

        when(gp.isRespawning()).thenReturn(false);
        assertEquals(GamePlayerView.State.SPECTATOR, alive.getState());

        when(arena.getRejoinSlots()).thenReturn(Map.of(id, 1L));
        assertEquals(GamePlayerView.State.REJOIN_WAITING, alive.getState());

        when(arena.getRejoinSlots()).thenReturn(Map.of());
        when(arena.getPlayer(id)).thenReturn(null);
        assertEquals(GamePlayerView.State.ELIMINATED, alive.getState());
    }

    @Test
    void lastAttackerComesFromTheCombatTracker() {
        Player alice = player("Alice");
        UUID attacker = UUID.randomUUID();
        UUID id = alice.getUniqueId();
        GamePlayer gp = gamePlayer(alice);
        when(arena.getPlayer(id)).thenReturn(gp);
        GamePlayerView gpView = view.getGamePlayer(id).orElseThrow();

        NewBedwars.plugin = null;
        assertTrue(gpView.getLastAttacker().isEmpty());
        NewBedwars.plugin = mock(NewBedwars.class);
        assertTrue(gpView.getLastAttacker().isEmpty());
        CombatTracker tracker = mock(CombatTracker.class);
        when(NewBedwars.plugin.getCombatTracker()).thenReturn(tracker);
        assertTrue(gpView.getLastAttacker().isEmpty());
        when(tracker.lastAttacker(id)).thenReturn(attacker);
        assertEquals(Optional.of(attacker), gpView.getLastAttacker());
    }

    @Test
    void perGameDataIsNamespacedPerAddonAndLivesOnTheGamePlayer() {
        Player alice = player("Alice");
        GamePlayer gp = gamePlayer(alice);
        when(arena.getPlayer(alice.getUniqueId())).thenReturn(gp);
        Plugin one = mock(Plugin.class);
        when(one.getName()).thenReturn("One");
        Plugin two = mock(Plugin.class);
        when(two.getName()).thenReturn("Two");
        GamePlayerView gpView = view.getGamePlayer(alice.getUniqueId()).orElseThrow();

        ExtraData first = gpView.getExtra(one);
        first.set("streak", 3);
        assertEquals(3, view.getGamePlayer(alice.getUniqueId()).orElseThrow().getExtra(one).getInt("streak", 0));
        assertEquals(0, gpView.getExtra(two).getInt("streak", 0));
        assertEquals(Set.of("One"), gp.getExtra().keySet());
        first.remove("streak");
        assertFalse(first.has("streak"));
    }

    @Test
    void isInGameIsTrueOnlyForALivingPlayerOfARunningGame() {
        Player alice = player("Alice");
        UUID id = alice.getUniqueId();
        GamePlayer gp = gamePlayer(alice);
        ArrayList<Player> spectators = new ArrayList<>();
        when(arena.getSpectators()).thenReturn(spectators);
        when(arena.getPlayer(id)).thenReturn(gp);
        when(arena.getPlayers()).thenReturn(Set.of(id));
        when(arena.getArenaName()).thenReturn("A1");
        ArenaRegistry.register("A1", arena);
        World world = mock(World.class);
        when(alice.getWorld()).thenReturn(world);
        when(arena.getArenaWorld()).thenReturn(world);
        ArenaRegistry.bindWorld(world, arena);
        when(arena.isPlayerInArena(alice)).thenReturn(true);
        NewBedwarsApiImpl api = new NewBedwarsApiImpl();

        when(arena.status()).thenReturn(GameStatus.waiting);
        assertFalse(api.isInGame(alice));
        when(arena.status()).thenReturn(GameStatus.playing);
        assertTrue(api.isInGame(alice));
        spectators.add(alice);
        assertFalse(api.isInGame(alice));
        assertFalse(api.isInGame(null));
        assertFalse(api.isInGame(player("Other")));
    }

    @Test
    void phaseActionHandlersGetTheContextWithPhaseArgumentsAndForcedFlag() {
        NewBedwars.plugin = mock(NewBedwars.class);
        Plugin addon = mock(Plugin.class);
        when(addon.getName()).thenReturn("Ctx");
        NewBedwarsApiImpl api = new NewBedwarsApiImpl();
        List<PhaseActionContext> seen = new ArrayList<>();
        api.registerPhaseAction(addon, "CTX_ACTION", new PhaseActionHandler() {
            @Override
            public void execute(ArenaView arenaView, String argument) {
                throw new AssertionError("the context variant must be called");
            }

            @Override
            public void execute(PhaseActionContext context) {
                seen.add(context);
            }
        });
        try {
            Phase phase = new Phase("Beds gone", 30, List.of(new PhaseAction("CTX_ACTION:a:b")));
            PhaseActionRun.within(phase, () -> new PhaseAction("CTX_ACTION:a:b").execute(arena));
            PhaseActionRun.forcing(() -> PhaseActionRun.within(phase, () -> new PhaseAction("CTX_ACTION").execute(arena)));
            new PhaseAction("CTX_ACTION:x").execute(arena);

            assertEquals(3, seen.size());
            assertEquals("a:b", seen.get(0).argument());
            assertEquals(List.of("a", "b"), seen.get(0).args());
            assertEquals("Beds gone", seen.get(0).phase().name());
            assertEquals(30, seen.get(0).phase().duration());
            assertFalse(seen.get(0).forced());
            assertEquals("A1", seen.get(0).arena().getName());
            assertTrue(seen.get(1).forced());
            assertEquals(List.of(), seen.get(1).args());
            assertNull(seen.get(2).phase());
            assertFalse(seen.get(2).forced());
            assertThrows(UnsupportedOperationException.class, () -> seen.get(0).args().add("c"));
        } finally {
            api.unregisterAll(addon);
            assertNull(PhaseActionRegistry.get("CTX_ACTION"));
        }
    }

    @Test
    void aLambdaHandlerOfTheOldMethodStillWorks() {
        List<String> calls = new ArrayList<>();
        PhaseActionHandler legacy = (a, argument) -> calls.add(a.getName() + "/" + argument);
        legacy.execute(new PhaseActionContext(view, "x", List.of("x"), null, false));
        assertEquals(List.of("A1/x"), calls);
    }

    @Test
    void teamAliveAndEliminatedPlayers() {
        Team team = mock(Team.class);
        Player alive = player("alive");
        Player dead = player("dead");
        Player out = player("out");
        when(team.getArena()).thenReturn(arena);
        when(team.getPlayers()).thenReturn(new ArrayList<>(List.of(alive, dead)));
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(dead, out)));
        GamePlayer gone = gamePlayer(out);
        when(gone.getTeam()).thenReturn(team);
        GamePlayer other = gamePlayer(player("other"));
        when(other.getTeam()).thenReturn(mock(Team.class));
        when(arena.getFinishedPlayers()).thenReturn(List.of(gone, other));
        ApiTeam view = new ApiTeam(team);
        assertEquals(List.of(alive), view.getAlivePlayers());
        assertEquals(List.of(out.getUniqueId()), view.getEliminatedPlayers());
    }

    @Test
    void teamUpgradeLevelsAndQueuedTraps() {
        Team team = mock(Team.class);
        ApiTeam view = new ApiTeam(team);
        assertTrue(view.getUpgradeLevels().isEmpty());
        assertTrue(view.getQueuedTraps().isEmpty());
        TeamUpgrades upgrades = mock(TeamUpgrades.class);
        when(team.getTeamUpgrades()).thenReturn(upgrades);
        when(upgrades.levelsSnapshot(false)).thenReturn(Map.of("FORGE", 2));
        when(upgrades.levelsSnapshot(true)).thenReturn(Map.of("ALARM", 2));
        assertEquals(Map.of("FORGE", 2), view.getUpgradeLevels());
        assertEquals(List.of("ALARM", "ALARM"), view.getQueuedTraps());
    }

    @Test
    void teamNpcLocationsAreCopies() {
        Team team = mock(Team.class);
        ApiTeam view = new ApiTeam(team);
        assertTrue(view.getShopLocation().isEmpty());
        assertTrue(view.getUpgradesLocation().isEmpty());
        TeamShop shop = mock(TeamShop.class);
        TeamUpgrades upgrades = mock(TeamUpgrades.class);
        when(shop.getLocation()).thenReturn(new Location(null, 1, 2, 3));
        when(upgrades.getLocation()).thenReturn(new Location(null, 4, 5, 6));
        when(team.getTeamShop()).thenReturn(shop);
        when(team.getTeamUpgrades()).thenReturn(upgrades);
        view.getShopLocation().orElseThrow().setX(99);
        assertEquals(1, view.getShopLocation().orElseThrow().getX());
        assertEquals(4, view.getUpgradesLocation().orElseThrow().getX());
    }

    @Test
    void teamMaterialsAndBedBreakTime() {
        Team team = mock(Team.class);
        when(team.getColor()).thenReturn(TeamColorId.RED);
        ApiTeam view = new ApiTeam(team);
        assertEquals(Material.RED_WOOL, view.getWoolMaterial());
        assertEquals(Material.RED_BED, view.getBedMaterial());
        assertEquals(-1, view.getBedBrokenAt());
        TeamBed bed = new TeamBed(null, team);
        when(team.getTeamBed()).thenReturn(bed);
        assertEquals(-1, view.getBedBrokenAt());
        long before = System.currentTimeMillis();
        bed.destroy();
        assertTrue(view.getBedBrokenAt() >= before);
        long first = view.getBedBrokenAt();
        bed.destroy();
        assertEquals(first, view.getBedBrokenAt());
        bed.respawn();
        assertEquals(-1, view.getBedBrokenAt());
    }
}
