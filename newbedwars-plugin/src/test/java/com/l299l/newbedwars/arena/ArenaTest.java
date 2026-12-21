package com.l299l.newbedwars.arena;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.events.LeaveReason;
import com.l299l.newbedwars.apiimpl.ApiEvents;
import com.l299l.newbedwars.arena.generators.Generator;
import com.l299l.newbedwars.arena.generators.leveling.GeneratorLeveling;
import com.l299l.newbedwars.arena.group.MapVoteManager;
import com.l299l.newbedwars.arena.phases.GamePhases;
import com.l299l.newbedwars.arena.phases.Phase;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.arena.player.PlayerStateResetter;
import com.l299l.newbedwars.arena.shops.customitems.customitemlogic.logics.IronGolemLogic;
import com.l299l.newbedwars.arena.shops.customitems.customitemlogic.logics.SilverfishLogic;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.bossbar.BossBarManager;
import com.l299l.newbedwars.bossbar.ManagedBossBar;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.config.data.DataManager;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.gui.GUIManager;
import com.l299l.newbedwars.player.LobbyService;
import com.l299l.newbedwars.player.PlayerManager;
import com.l299l.newbedwars.scoreboard.NScoreboard;
import com.l299l.newbedwars.scoreboard.ScoreboardManager;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.GameRule;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.bukkit.plugin.Plugin;
import com.l299l.newbedwars.api.events.GameEndEvent;
import com.l299l.newbedwars.api.events.GameStartingEvent;
import com.l299l.newbedwars.api.events.PlayerSpectateEvent;
import com.l299l.newbedwars.arena.phases.PhaseAction;
import com.l299l.newbedwars.arena.phases.PhaseActionRegistry;
import com.l299l.newbedwars.arena.phases.PhaseActionRun;
import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.config.lang.Msg;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.MockedStatic;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ArenaTest {

    private NewBedwars plugin;
    private PlayerManager playerManager;
    private DataManager dataManager;
    private GUIManager guiManager;
    private BukkitScheduler scheduler;
    private World world;
    private Arena arena;

    private MockedStatic<Bukkit> bukkit;
    private MockedStatic<ApiEvents> apiEvents;
    private MockedStatic<MapVoteManager> voteManager;
    private MockedStatic<LobbyService> lobby;
    private MockedStatic<PlayerStateResetter> resetter;
    private MockedStatic<IronGolemLogic> golems;
    private MockedStatic<SilverfishLogic> silverfish;

    private Integer oldMin, oldMaxInTeam, oldWaiting, oldRespawn, oldRejoinTime;
    private Boolean oldTablist, oldRejoinEnabled;

    @BeforeEach
    void setUp() {
        oldMin = Properties.DefaultMinPlayers;
        oldMaxInTeam = Properties.DefaultMaxInTeam;
        oldWaiting = Properties.DefaultWaitingTime;
        oldRespawn = Properties.DefaultRespawnTime;
        oldRejoinTime = Properties.RejoinTime;
        oldTablist = Properties.TablistIsolationEnabled;
        oldRejoinEnabled = Properties.RejoinTimeEnabled;
        Properties.DefaultMinPlayers = 2;
        Properties.DefaultMaxInTeam = 1;
        Properties.DefaultWaitingTime = 10;
        Properties.DefaultRespawnTime = 5;
        Properties.RejoinTime = 1;
        Properties.TablistIsolationEnabled = false;
        Properties.RejoinTimeEnabled = false;

        plugin = mock(NewBedwars.class);
        playerManager = mock(PlayerManager.class);
        dataManager = mock(DataManager.class);
        guiManager = mock(GUIManager.class);
        Messages messages = mock(Messages.class);
        when(plugin.getName()).thenReturn("NewBedwars");
        when(plugin.getGeneratorLeveling()).thenReturn(new HashMap<>());
        when(plugin.getScoreboardManager()).thenReturn(mock(ScoreboardManager.class));
        when(plugin.getPlayerManager()).thenReturn(playerManager);
        when(plugin.getDataManager()).thenReturn(dataManager);
        when(plugin.getGuiManager()).thenReturn(guiManager);
        when(plugin.getMessages()).thenReturn(messages);
        when(plugin.getLogger()).thenReturn(Logger.getAnonymousLogger());
        NewBedwars.plugin = plugin;

        scheduler = mock(BukkitScheduler.class);
        bukkit = mockStatic(Bukkit.class);
        bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
        bukkit.when(Bukkit::getServer).thenReturn(mock(Server.class));
        apiEvents = mockStatic(ApiEvents.class);
        apiEvents.when(() -> ApiEvents.playerJoin(any(), any(), anyBoolean())).thenReturn(true);
        apiEvents.when(() -> ApiEvents.spectate(any(), any(), any())).thenReturn(true);
        voteManager = mockStatic(MapVoteManager.class);
        lobby = mockStatic(LobbyService.class);
        resetter = mockStatic(PlayerStateResetter.class);
        golems = mockStatic(IronGolemLogic.class);
        silverfish = mockStatic(SilverfishLogic.class);

        world = mock(World.class);
        when(world.getName()).thenReturn("castle_world");
        arena = spy(new Arena("Castle", world));
        ArenaRegistry.register("Castle", arena);
        ArenaRegistry.bindWorld(world, arena);
    }

    @AfterEach
    void tearDown() {
        silverfish.close();
        golems.close();
        resetter.close();
        lobby.close();
        voteManager.close();
        apiEvents.close();
        bukkit.close();
        ArenaRegistry.clear();
        NewBedwars.plugin = null;
        Properties.DefaultMinPlayers = oldMin;
        Properties.DefaultMaxInTeam = oldMaxInTeam;
        Properties.DefaultWaitingTime = oldWaiting;
        Properties.DefaultRespawnTime = oldRespawn;
        Properties.RejoinTime = oldRejoinTime;
        Properties.TablistIsolationEnabled = oldTablist;
        Properties.RejoinTimeEnabled = oldRejoinEnabled;
    }

    @SuppressWarnings("unchecked")
    private <K, V> Map<K, V> map(String field) throws Exception {
        Field f = Arena.class.getDeclaredField(field);
        f.setAccessible(true);
        return (Map<K, V>) f.get(arena);
    }

    private Player player(String name, World in) {
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getName()).thenReturn(name);
        when(player.getWorld()).thenReturn(in);
        when(player.isOnline()).thenReturn(true);
        return player;
    }

    private GamePlayer gamePlayer(Player player, Team team) {
        GamePlayer gp = mock(GamePlayer.class);
        when(gp.getPlayer()).thenReturn(player);
        when(gp.getTeam()).thenReturn(team);
        return gp;
    }

    private Team team(String name, boolean alive, Player... members) {
        Team team = mock(Team.class);
        when(team.getName()).thenReturn(name);
        when(team.getDisplayName()).thenReturn(name);
        when(team.isAlive()).thenReturn(alive);
        when(team.getPlayers()).thenReturn(new ArrayList<>(List.of(members)));
        when(team.colored(anyString())).thenAnswer(inv -> inv.getArgument(0));
        when(team.coloredName(anyString())).thenAnswer(inv -> Component.text((String) inv.getArgument(0), NamedTextColor.GREEN));
        when(team.coloredName()).thenReturn(Component.text(name, NamedTextColor.GREEN));
        return team;
    }

    private GamePlayer join(Player player, Team team) throws Exception {
        GamePlayer gp = gamePlayer(player, team);
        map("players").put(player.getUniqueId(), gp);
        return gp;
    }

    @Test
    void persistStatsIncludesPlayersRemovedDuringTheGame() throws Exception {
        Player alice = player("Alice", world);
        Player bob = player("Bob", world);
        Team winner = team("Red", true, alice);
        Team loser = team("Blue", false);
        GamePlayer aliceGp = join(alice, winner);
        GamePlayer bobGp = join(bob, loser);

        arena.retire(bob.getUniqueId());
        arena.persistStats(winner);

        assertFalse(arena.isPlayerInArena(bob));
        verify(playerManager).addGameResult(any(), eq("Alice"), argThat(d -> d.wins() == (true ? 1 : 0)));
        verify(playerManager).addGameResult(any(), eq("Bob"), argThat(d -> d.wins() == (false ? 1 : 0)));
        verify(dataManager, times(2)).recordGameResult(any(), anyString(), any());
        verify(dataManager).savePlayerStats();
    }

    @Test
    void finalKilledMembersOfTheWinningTeamAlsoWin() throws Exception {
        Player alice = player("Alice", world);
        Player bob = player("Bob", world);
        Team winner = team("Red", true, alice);
        GamePlayer aliceGp = join(alice, winner);
        GamePlayer bobGp = join(bob, winner);

        arena.retire(bob.getUniqueId());
        arena.persistStats(winner);

        verify(playerManager).addGameResult(any(), eq("Alice"), argThat(d -> d.wins() == (true ? 1 : 0)));
        verify(playerManager).addGameResult(any(), eq("Bob"), argThat(d -> d.wins() == (true ? 1 : 0)));
    }

    @Test
    void coloredNameIsLiteralTextWithTheTeamColorAndNoLegacyCodes() throws Exception {
        Player evil = player("<red>x", world);
        Team red = team("Red", true, evil);
        map("teams").put("Red", red);
        join(evil, red);

        Component name = arena.coloredName(evil);

        assertEquals("<red>x", PlainTextComponentSerializer.plainText().serialize(name));
        assertEquals(NamedTextColor.GREEN, name.color());
        assertFalse(PlainTextComponentSerializer.plainText().serialize(name).contains("\u00a7"));
    }

    @Test
    void membersOfTheWinningTeamWhoQuitGetALoss() throws Exception {
        arena.setStatus(GameStatus.playing);
        Player alice = player("Alice", world);
        Player bob = player("Bob", world);
        Team red = team("Red", true, alice);
        Team blue = team("Blue", true);
        map("teams").put("Red", red);
        map("teams").put("Blue", blue);
        GamePlayer aliceGp = join(alice, red);
        GamePlayer bobGp = join(bob, red);

        arena.leave(bob, LeaveReason.DISCONNECT);
        arena.persistStats(red);

        verify(playerManager).addGameResult(any(), eq("Alice"), argThat(d -> d.wins() == (true ? 1 : 0)));
        verify(playerManager).addGameResult(any(), eq("Bob"), argThat(d -> d.wins() == (false ? 1 : 0)));
    }

    @Test
    void leavingAfterTheWorldWasLeftDoesNotTeleportToTheLobby() throws Exception {
        arena.setStatus(GameStatus.waiting);
        Player alice = player("Alice", mock(World.class));
        join(alice, null);

        arena.leave(alice, LeaveReason.OTHER);

        assertFalse(arena.isPlayerInArena(alice));
        lobby.verify(() -> LobbyService.sendToLobby(any(), any()), never());
    }

    @Test
    void leavingFromInsideTheArenaStillGoesToTheLobbyOnce() throws Exception {
        arena.setStatus(GameStatus.waiting);
        Player alice = player("Alice", world);
        join(alice, null);
        lobby.when(() -> LobbyService.sendToLobby(any(), any())).thenAnswer(inv -> {
            arena.leave(alice, LeaveReason.OTHER);
            return true;
        });

        arena.leave(alice, LeaveReason.COMMAND);

        lobby.verify(() -> LobbyService.sendToLobby(any(), any()), times(1));
        apiEvents.verify(() -> ApiEvents.playerLeave(any(), eq(alice), any()), times(1));
    }

    @Test
    void joinPartyFailsWhenNobodyWasAdmitted() {
        arena.setStatus(GameStatus.waiting);
        Player alice = player("Alice", world);
        doReturn(8).when(arena).getMaxPlayers();
        apiEvents.when(() -> ApiEvents.playerJoin(any(), any(), anyBoolean())).thenReturn(false);

        assertFalse(arena.joinParty(List.of(alice)));
        assertFalse(arena.isPlayerInArena(alice));
    }

    @Test
    void gameTimeKeepsTheFinalLengthWhileEnding() throws Exception {
        Field start = Arena.class.getDeclaredField("gameStartMillis");
        start.setAccessible(true);
        Field end = Arena.class.getDeclaredField("gameEndMillis");
        end.setAccessible(true);
        long now = System.currentTimeMillis();
        start.setLong(arena, now - 500_000L);
        end.setLong(arena, now - 200_000L);

        arena.setStatus(GameStatus.ending);
        assertEquals(300, arena.getGameTime());

        arena.setStatus(GameStatus.waiting);
        assertEquals(0, arena.getGameTime());

        end.setLong(arena, 0);
        arena.setStatus(GameStatus.playing);
        assertTrue(arena.getGameTime() >= 500);
    }

    @Test
    void cancellingTheStartClearsTheCountdown() {
        arena.setStatus(GameStatus.starting);
        arena.setPhaseTime(25);

        arena.cancelStart();

        assertEquals(GameStatus.waiting, arena.status());
        assertEquals(0, arena.getPhaseTime());
    }

    @Test
    void endGameIsIgnoredWhenTheGameIsNotRunning() {
        arena.setStatus(GameStatus.ending);

        arena.endGame("DRAW");

        verify(arena, never()).startEnding(any());
        verify(dataManager, never()).savePlayerStats();
    }

    @Test
    void endingAnAlreadyEndedGameDoesNotCountStatsTwice() {
        arena.setStatus(GameStatus.ending);

        arena.startEnding(null);

        verify(dataManager, never()).savePlayerStats();
        verify(playerManager, never()).addGameResult(any(), anyString(), any());
    }

    @Test
    void playersCannotJoinARunningGame() {
        arena.setStatus(GameStatus.playing);
        doReturn(8).when(arena).getMaxPlayers();
        Player alice = player("Alice", world);

        assertFalse(arena.join(alice));
        assertFalse(arena.joinParty(List.of(alice)));
        assertFalse(arena.isPlayerInArena(alice));
    }

    @Test
    void startingARespawnCountdownCancelsThePreviousOne() throws Exception {
        arena.setStatus(GameStatus.playing);
        Player alice = player("Alice", world);
        Team red = team("Red", true, alice);
        map("teams").put("Red", red);
        GamePlayer gp = join(alice, red);
        arena.getSpectators().add(alice);

        assertTrue(arena.ensureRespawning(alice));

        InOrder order = inOrder(gp);
        order.verify(gp).cancelRespawnTask();
        order.verify(gp).setRespawnTask(any());
    }

    @Test
    void persistStatsCountsAPlayerOnlyOnce() throws Exception {
        Player alice = player("Alice", world);
        Team team = team("Red", true);
        GamePlayer gp = join(alice, team);

        arena.retire(alice.getUniqueId());
        map("players").put(alice.getUniqueId(), gp);
        arena.retire(alice.getUniqueId());
        map("players").put(alice.getUniqueId(), gp);
        arena.persistStats(null);

        verify(playerManager, times(1)).addGameResult(any(), eq("Alice"), argThat(d -> d.wins() == 0));
    }

    @Test
    void lobbyPlayersWithoutATeamAreNotRecorded() throws Exception {
        Player alice = player("Alice", world);
        join(alice, null);

        arena.retire(alice.getUniqueId());
        arena.persistStats(null);

        verify(playerManager, never()).addGameResult(any(), anyString(), any());
    }

    @Test
    void leavingARunningGameKeepsTheStats() throws Exception {
        arena.setStatus(GameStatus.playing);
        Player alice = player("Alice", world);
        Team red = team("Red", true, alice);
        Team blue = team("Blue", true);
        map("teams").put("Red", red);
        map("teams").put("Blue", blue);
        GamePlayer gp = join(alice, red);

        arena.leave(alice, LeaveReason.DISCONNECT);

        assertFalse(arena.isPlayerInArena(alice));
        verify(red).removePlayer(alice);
        arena.persistStats(blue);
        verify(playerManager).addGameResult(any(), eq("Alice"), argThat(d -> d.wins() == (false ? 1 : 0)));
    }

    @Test
    void rejoinTimeoutKeepsTheStats() throws Exception {
        Properties.RejoinTimeEnabled = true;
        arena.setStatus(GameStatus.playing);
        Player alice = player("Alice", world);
        Team red = team("Red", true, alice);
        Team blue = team("Blue", true);
        map("teams").put("Red", red);
        map("teams").put("Blue", blue);
        GamePlayer gp = join(alice, red);

        arena.leave(alice, LeaveReason.DISCONNECT);

        assertTrue(arena.isPlayerInArena(alice));
        ArgumentCaptor<Runnable> expire = ArgumentCaptor.forClass(Runnable.class);
        verify(scheduler).runTaskLater(eq(plugin), expire.capture(), eq(1200L));
        expire.getValue().run();

        assertFalse(arena.isPlayerInArena(alice));
        arena.persistStats(blue);
        verify(playerManager).addGameResult(any(), eq("Alice"), argThat(d -> d.wins() == (false ? 1 : 0)));
    }

    @Test
    void leavingThatLeavesOneTeamEndsTheGame() throws Exception {
        arena.setStatus(GameStatus.playing);
        doNothing().when(arena).startEnding(any());
        Player alice = player("Alice", world);
        Team red = team("Red", false, alice);
        Team blue = team("Blue", true);
        map("teams").put("Red", red);
        map("teams").put("Blue", blue);
        join(alice, red);

        arena.leave(alice, LeaveReason.DISCONNECT);

        verify(arena).startEnding(blue);
        assertFalse(arena.isPlayerInArena(alice));
        assertEquals(1, arena.getFinishedPlayers().size());
    }

    @Test
    void leavingTheWaitingLobbyRemovesThePlayer() throws Exception {
        arena.setStatus(GameStatus.waiting);
        Player alice = player("Alice", world);
        join(alice, null);

        arena.leave(alice, LeaveReason.DISCONNECT);

        assertFalse(arena.isPlayerInArena(alice));
        apiEvents.verify(() -> ApiEvents.playerLeave(any(), eq(alice), eq(LeaveReason.DISCONNECT)));
    }

    @Test
    void drawEndsWithoutAWinner() {
        arena.setStatus(GameStatus.playing);
        doNothing().when(arena).startEnding(any());

        arena.endGame("draw");

        verify(arena).startEnding(null);
    }

    @Test
    void mostKillsPicksTheTeamWithTheMostKills() throws Exception {
        arena.setStatus(GameStatus.playing);
        doNothing().when(arena).startEnding(any());
        Player a = player("A", world);
        Player b = player("B", world);
        Player c = player("C", world);
        Team red = team("Red", true, a);
        Team blue = team("Blue", true, b, c);
        map("teams").put("Red", red);
        map("teams").put("Blue", blue);
        GamePlayer gpA = join(a, red);
        GamePlayer gpB = join(b, blue);
        GamePlayer gpC = join(c, blue);
        when(gpA.getKills()).thenReturn(2);
        when(gpB.getKills()).thenReturn(1);
        when(gpC.getKills()).thenReturn(3);

        arena.endGame("MOST_KILLS");

        verify(arena).startEnding(blue);
    }

    @Test
    void unknownCriteriaEndsAsADraw() {
        arena.setStatus(GameStatus.playing);
        doNothing().when(arena).startEnding(any());

        arena.endGame("whatever");

        verify(arena).startEnding(null);
        verify(arena, never()).stop();
    }

    @Test
    void mostKillsTieIsADraw() throws Exception {
        arena.setStatus(GameStatus.playing);
        doNothing().when(arena).startEnding(any());
        Player a = player("A", world);
        Player b = player("B", world);
        Team red = team("Red", true, a);
        Team blue = team("Blue", true, b);
        map("teams").put("Red", red);
        map("teams").put("Blue", blue);
        when(join(a, red).getKills()).thenReturn(2);
        when(join(b, blue).getKills()).thenReturn(2);

        arena.endGame("MOST_KILLS");

        verify(arena).startEnding(null);
    }

    @Test
    void shutdownOnlyLeavesPlayersStillInTheArena() throws Exception {
        doNothing().when(arena).leave(any(), any());
        World lobbyWorld = mock(World.class);
        Player inside = player("Inside", world);
        Player away = player("Away", lobbyWorld);
        Player offline = player("Offline", world);
        join(inside, null);
        join(away, null);
        join(offline, null);
        bukkit.when(() -> Bukkit.getPlayer(inside.getUniqueId())).thenReturn(inside);
        bukkit.when(() -> Bukkit.getPlayer(away.getUniqueId())).thenReturn(away);
        bukkit.when(() -> Bukkit.getPlayer(offline.getUniqueId())).thenReturn(null);

        arena.forceShutdown();

        verify(arena).leave(inside, LeaveReason.KICKED);
        verify(arena, never()).leave(eq(away), any());
        verify(arena, never()).leave(eq(offline), any());
        assertTrue(arena.getPlayers().isEmpty());
    }

    @Test
    void watchEndingGivesTheLeaveItemToARespawnedSpectator() throws Exception {
        arena.setStatus(GameStatus.ending);
        Player watcher = player("Watcher", world);
        Player gone = player("Gone", world);
        Player away = player("Away", mock(World.class));
        PlayerInventory inventory = mock(PlayerInventory.class);
        when(watcher.getInventory()).thenReturn(inventory);
        ItemStack leaveItem = mock(ItemStack.class);
        when(guiManager.getLeaveItem(watcher)).thenReturn(leaveItem);
        join(watcher, null);
        join(gone, null);
        join(away, null);
        arena.getSpectators().add(watcher);
        bukkit.when(() -> Bukkit.getPlayer(watcher.getUniqueId())).thenReturn(watcher);
        bukkit.when(() -> Bukkit.getPlayer(gone.getUniqueId())).thenReturn(null);
        bukkit.when(() -> Bukkit.getPlayer(away.getUniqueId())).thenReturn(away);

        arena.watchEnding();

        verify(inventory).setItem(8, leaveItem);
        assertFalse(arena.isPlayerInArena(gone));
        assertTrue(arena.isPlayerInArena(away));
        assertFalse(arena.getSpectators().contains(away));
    }

    @Test
    void joinAsSpectatorIsRefusedWhilePlayingInAnotherArena() {
        arena.setStatus(GameStatus.playing);
        arena.getGamerules().AllowSpectators = true;
        World otherWorld = mock(World.class);
        Player viewer = player("Viewer", otherWorld);
        IArena other = mock(IArena.class);
        when(other.isPlayerInArena(viewer)).thenReturn(true);
        when(other.getArenaWorld()).thenReturn(otherWorld);
        ArenaRegistry.register("Other", other);

        assertFalse(arena.joinAsSpectator(viewer));

        verify(other, never()).forfeitRejoin(any());
    }

    @Test
    void joinAsSpectatorForfeitsRejoinSlotsInOtherArenas() {
        arena.setStatus(GameStatus.playing);
        arena.getGamerules().AllowSpectators = true;
        Player viewer = player("Viewer", world);
        when(viewer.getInventory()).thenReturn(mock(PlayerInventory.class));
        IArena other = mock(IArena.class);
        ArenaRegistry.register("Other", other);

        assertTrue(arena.joinAsSpectator(viewer));

        verify(other).forfeitRejoin(viewer);
    }

    @Test
    void phaseChangesFireOnceWithTheForcedFlag() {
        arena.setGamePhases(new GamePhases("t", List.of(
                new Phase("One", 0, List.of()),
                new Phase("Two", 0, List.of()),
                new Phase("Three", 0, List.of()))));
        arena.setStatus(GameStatus.playing);
        arena.nextPhase();
        apiEvents.verify(() -> ApiEvents.phaseChange(arena, "One", "Two", false));
        arena.advancePhase();
        apiEvents.verify(() -> ApiEvents.phaseChange(arena, "Two", "Three", true));
        arena.advancePhase();
        arena.nextPhase();
        apiEvents.verify(() -> ApiEvents.phaseChange(any(), any(), any(), anyBoolean()), times(2));
    }

    @Test
    void shutdownOnlyLeavesSpectatorsStillInTheArenaWorld() throws Exception {
        doNothing().when(arena).leave(any(), any());
        World lobbyWorld = mock(World.class);
        Player watching = player("Watching", world);
        Player moved = player("Moved", lobbyWorld);
        Player movedPlayer = player("MovedPlayer", lobbyWorld);
        join(movedPlayer, null);
        bukkit.when(() -> Bukkit.getPlayer(movedPlayer.getUniqueId())).thenReturn(movedPlayer);
        arena.getSpectators().add(watching);
        arena.getSpectators().add(moved);
        arena.getSpectators().add(movedPlayer);

        arena.forceShutdown();

        verify(arena).leave(watching, LeaveReason.KICKED);
        verify(arena, never()).leave(eq(moved), any());
        verify(arena, never()).leave(eq(movedPlayer), any());
        assertTrue(arena.getSpectators().isEmpty());
    }

    @Test
    void joiningRemovesAStaleSpectatorEntryOfAnEndedArena() {
        arena.setStatus(GameStatus.playing);
        arena.getGamerules().AllowSpectators = true;
        Player viewer = player("Viewer", world);
        when(viewer.getInventory()).thenReturn(mock(PlayerInventory.class));
        IArena other = mock(IArena.class);
        when(other.getSpectators()).thenReturn(new ArrayList<>(List.of(viewer)));
        when(other.isPlayerInArena(viewer)).thenReturn(true);
        when(other.getArenaWorld()).thenReturn(mock(World.class));
        ArenaRegistry.register("Other", other);

        assertTrue(arena.joinAsSpectator(viewer));

        verify(other).leave(viewer, LeaveReason.COMMAND);
    }

    @Test
    void respawningHidesCurrentSpectatorsFromThePlayer() throws Exception {
        arena.setStatus(GameStatus.playing);
        Player alice = player("Alice", world);
        Player watcher = player("Watcher", world);
        Team red = team("Red", true, alice);
        doReturn(red).when(arena).getTeam(alice);
        join(alice, red);
        arena.getSpectators().add(alice);
        arena.getSpectators().add(watcher);

        Method respawn = Arena.class.getDeclaredMethod("respawnPlayer", Player.class);
        respawn.setAccessible(true);
        respawn.invoke(arena, alice);

        assertFalse(arena.getSpectators().contains(alice));
        verify(alice).hidePlayer(plugin, watcher);
        verify(alice, never()).hidePlayer(plugin, alice);
    }

    @Test
    void changingTheGeneratorConfigResetsIdleGenerators() {
        Generator generator = mock(Generator.class);
        arena.addGenerator(generator);

        arena.setGeneratorsLeveling(mock(GeneratorLeveling.class));

        verify(generator).stop();
    }

    @Test
    void changingTheGeneratorConfigDuringAGameKeepsTheRunningGenerators() {
        Generator generator = mock(Generator.class);
        arena.addGenerator(generator);
        arena.setStatus(GameStatus.playing);

        arena.setGeneratorsLeveling(mock(GeneratorLeveling.class));

        verify(generator, never()).stop();
    }

    @Test
    void statusChangesFireOneStateChangeEvent() {
        arena.setStatus(GameStatus.waiting);
        arena.setStatus(GameStatus.waiting);
        arena.setStatus(GameStatus.starting);

        apiEvents.verify(() -> ApiEvents.stateChange(any(), eq(GameStatus.waiting), eq(GameStatus.starting)));
        apiEvents.verify(() -> ApiEvents.stateChange(any(), eq(GameStatus.waiting), eq(GameStatus.waiting)), never());
    }

    @Test
    void eliminatingATeamTakesItsPlayersOutAndRunsTheWinCheck() throws Exception {
        arena.setStatus(GameStatus.playing);
        doNothing().when(arena).startEnding(any());
        Player alice = player("Alice", world);
        when(alice.isOnline()).thenReturn(false);
        Team red = team("Red", true, alice);
        Team blue = team("Blue", true);
        map("teams").put("Red", red);
        map("teams").put("Blue", blue);
        join(alice, red);
        doAnswer(inv -> {
            when(red.isAlive()).thenReturn(false);
            return null;
        }).when(red).eliminate();

        assertTrue(arena.eliminateTeam(red));

        verify(red).removePlayer(alice);
        verify(red).eliminate();
        verify(arena).startEnding(blue);
        assertFalse(arena.eliminateTeam(red));
    }

    @Test
    void teamsCanOnlyBeEliminatedInARunningGame() {
        Team red = team("Red", true);
        arena.setStatus(GameStatus.waiting);

        assertFalse(arena.eliminateTeam(red));
        assertFalse(arena.destroyBed(red));
        verify(red, never()).eliminate();
    }

    @Test
    void unresolvedIdsAreReportedWhenNothingIsResolved() {
        assertNull(arena.getGamePhasesId());
        assertNull(arena.getGeneratorsLevelingId());
        arena.setUnresolvedIds("quick", "fast");
        assertEquals("quick", arena.getGamePhasesId());
        assertEquals("fast", arena.getGeneratorsLevelingId());
    }

    @Test
    void resolvedObjectsWinOverUnresolvedIds() {
        arena.setUnresolvedIds("old", "oldGen");
        arena.setGamePhases(new GamePhases("quick", List.of()));
        GeneratorLeveling leveling =
                mock(GeneratorLeveling.class);
        when(leveling.getId()).thenReturn("fast");
        arena.setGeneratorsLeveling(leveling);
        assertEquals("quick", arena.getGamePhasesId());
        assertEquals("fast", arena.getGeneratorsLevelingId());
    }

    @Test
    void discardDisplayRemovesTheWaitingBossBarAndScoreboards() throws Exception {
        BossBarManager bars = mock(BossBarManager.class);
        ManagedBossBar bar = mock(ManagedBossBar.class);
        when(plugin.getBossBarManager()).thenReturn(bars);
        Field f = Arena.class.getDeclaredField("arenaBossBar");
        f.setAccessible(true);
        f.set(arena, bar);
        NScoreboard board = mock(NScoreboard.class);
        Map<UUID, NScoreboard> boards = map("scoreboards");
        boards.put(UUID.randomUUID(), board);

        arena.discardDisplay();

        verify(bars).removeBossBar(bar);
        verify(board).kill();
        assertTrue(boards.isEmpty());
        assertNull(f.get(arena));
        arena.discardDisplay();
        verify(bars, times(1)).removeBossBar(bar);
    }

    private void skipEndingShow() {
        doNothing().when(arena).runEnding(any());
    }

    private List<UUID> endedWinners(GameEndEvent.Reason expectedReason, Team expectedWinner) {
        ArgumentCaptor<List<UUID>> winners = ArgumentCaptor.forClass(List.class);
        apiEvents.verify(() -> ApiEvents.gameEnd(eq(arena), eq(expectedWinner), eq(expectedReason), winners.capture()));
        return winners.getValue();
    }

    @Test
    void gameEndReportsAWinWithEveryWinnerWhoDidNotLeave() throws Exception {
        arena.setStatus(GameStatus.playing);
        skipEndingShow();
        Player alice = player("Alice", world);
        Player carl = player("Carl", world);
        Player dan = player("Dan", world);
        Team red = team("Red", true, alice);
        Team blue = team("Blue", false, dan);
        join(alice, red);
        join(carl, red);
        join(dan, blue);
        arena.retire(carl.getUniqueId());

        arena.startEnding(red);

        List<UUID> winners = endedWinners(GameEndEvent.Reason.WIN, red);
        assertEquals(2, winners.size());
        assertTrue(winners.contains(alice.getUniqueId()));
        assertTrue(winners.contains(carl.getUniqueId()));
    }

    @Test
    void gameEndOfADrawHasNoWinners() {
        arena.setStatus(GameStatus.playing);
        skipEndingShow();

        arena.startEnding(null);

        assertTrue(endedWinners(GameEndEvent.Reason.DRAW, null).isEmpty());
    }

    @Test
    void adminStopEndsAsAForcedDraw() {
        arena.setStatus(GameStatus.playing);
        skipEndingShow();

        arena.endGameByAdmin();

        assertTrue(endedWinners(GameEndEvent.Reason.FORCE_STOP, null).isEmpty());
    }

    @Test
    void adminStopOutsideAGameDoesNothing() {
        arena.setStatus(GameStatus.waiting);

        arena.endGameByAdmin();

        apiEvents.verify(() -> ApiEvents.gameEnd(any(), any(), any(), any()), never());
    }

    @Test
    void abortingARunningGameFiresOneEndWithoutWinnerOrStats() throws Exception {
        arena.setStatus(GameStatus.playing);
        Player alice = player("Alice", world);
        Team red = team("Red", true, alice);
        join(alice, red);

        arena.abortGame(GameEndEvent.Reason.ARENA_DISABLED);
        arena.abortGame(GameEndEvent.Reason.OTHER);

        assertTrue(endedWinners(GameEndEvent.Reason.ARENA_DISABLED, null).isEmpty());
        apiEvents.verify(() -> ApiEvents.gameEnd(any(), any(), any(), any()), times(1));
        verify(playerManager, never()).addGameResult(any(), anyString(), any());
    }

    @Test
    void forceShutdownOfARunningGameFiresOneEndWithReasonOther() {
        arena.setStatus(GameStatus.playing);

        arena.forceShutdown();
        arena.forceShutdown();

        assertTrue(endedWinners(GameEndEvent.Reason.OTHER, null).isEmpty());
        apiEvents.verify(() -> ApiEvents.gameEnd(any(), any(), any(), any()), times(1));
        verify(playerManager, never()).addGameResult(any(), anyString(), any());
    }

    @Test
    void shutdownOfAWaitingOrEndingArenaFiresNoEnd() {
        arena.setStatus(GameStatus.waiting);
        arena.forceShutdown();
        arena.setStatus(GameStatus.ending);
        arena.forceShutdown();

        apiEvents.verify(() -> ApiEvents.gameEnd(any(), any(), any(), any()), never());
    }

    @Test
    void shutdownAfterAnAbortDoesNotFireASecondEnd() {
        arena.setStatus(GameStatus.playing);

        arena.abortGame(GameEndEvent.Reason.ARENA_DISABLED);
        arena.forceShutdown();

        apiEvents.verify(() -> ApiEvents.gameEnd(any(), any(), any(), any()), times(1));
        endedWinners(GameEndEvent.Reason.ARENA_DISABLED, null);
    }

    @Test
    void theNextGameAfterAShutdownIsAnnouncedAgain() {
        arena.setStatus(GameStatus.playing);
        arena.forceShutdown();
        arena.setStatus(GameStatus.playing);
        arena.forceShutdown();

        apiEvents.verify(() -> ApiEvents.gameEnd(any(), any(), any(), any()), times(2));
    }

    @Test
    void abortingOutsideAPlayingGameFiresNothing() {
        arena.setStatus(GameStatus.waiting);
        arena.abortGame(GameEndEvent.Reason.OTHER);
        arena.setStatus(GameStatus.ending);
        arena.abortGame(GameEndEvent.Reason.OTHER);

        apiEvents.verify(() -> ApiEvents.gameEnd(any(), any(), any(), any()), never());
    }

    @Test
    void aNormalEndIsNotAnnouncedAgainByAnAbort() {
        arena.setStatus(GameStatus.playing);
        skipEndingShow();

        arena.startEnding(null);
        arena.setStatus(GameStatus.playing);
        arena.abortGame(GameEndEvent.Reason.OTHER);

        apiEvents.verify(() -> ApiEvents.gameEnd(any(), any(), any(), any()), times(1));
    }

    @Test
    void anAbortedGameIsNotAnnouncedAgainWhenItEndsAfterwards() {
        arena.setStatus(GameStatus.playing);
        skipEndingShow();

        arena.abortGame(GameEndEvent.Reason.ARENA_DISABLED);
        arena.startEnding(null);

        apiEvents.verify(() -> ApiEvents.gameEnd(any(), any(), any(), any()), times(1));
    }

    @Test
    void mostKillsWinnerEndsWithTheMostKillsReason() throws Exception {
        arena.setStatus(GameStatus.playing);
        skipEndingShow();
        Player a = player("A", world);
        Player b = player("B", world);
        Team red = team("Red", true, a);
        Team blue = team("Blue", true, b);
        map("teams").put("Red", red);
        map("teams").put("Blue", blue);
        when(join(a, red).getKills()).thenReturn(1);
        when(join(b, blue).getKills()).thenReturn(4);

        arena.endGame("MOST_KILLS");

        assertEquals(List.of(b.getUniqueId()), endedWinners(GameEndEvent.Reason.MOST_KILLS, blue));
    }

    @Test
    void statsOptOutSkipsSavingAndOnlyItsOwnerCanReleaseIt() throws Exception {
        Plugin addon = mock(Plugin.class);
        Plugin other = mock(Plugin.class);
        Player alice = player("Alice", world);
        Team red = team("Red", true, alice);
        join(alice, red);
        assertTrue(arena.isStatsRecorded());

        arena.setStatsRecorded(addon, false);
        assertFalse(arena.isStatsRecorded());
        arena.persistStats(red);
        verify(playerManager, never()).addGameResult(any(), anyString(), any());
        verify(dataManager, never()).savePlayerStats();

        arena.releaseStatsOptOut(other);
        assertFalse(arena.isStatsRecorded());
        arena.releaseStatsOptOut(addon);
        assertTrue(arena.isStatsRecorded());
        arena.persistStats(red);
        verify(playerManager).addGameResult(any(), eq("Alice"), argThat(d -> d.wins() == (true ? 1 : 0)));
    }

    @Test
    void statsRecordingComesBackAfterTheArenaShutsDown() {
        arena.setStatsRecorded(mock(Plugin.class), false);
        doReturn(true).when(arena).rollback();
        doNothing().when(arena).leave(any(), any());

        arena.stop();

        assertTrue(arena.isStatsRecorded());
    }

    private PlayerInventory inventoryOf(Player player) {
        PlayerInventory inventory = mock(PlayerInventory.class);
        when(player.getInventory()).thenReturn(inventory);
        return inventory;
    }

    @Test
    void joiningAsASpectatorFiresTheEventWithThatReason() {
        arena.setStatus(GameStatus.playing);
        arena.getGamerules().AllowSpectators = true;
        Player viewer = player("Viewer", world);
        inventoryOf(viewer);

        assertTrue(arena.joinAsSpectator(viewer));

        apiEvents.verify(() -> ApiEvents.spectate(arena, viewer, PlayerSpectateEvent.Reason.JOIN_AS_SPECTATOR));
    }

    @Test
    void aDeathWithABedAnnouncesDeathAndWithoutABedFinalDeath() throws Exception {
        arena.setStatus(GameStatus.playing);
        doNothing().when(arena).startEnding(any());
        Player alice = player("Alice", world);
        Player bob = player("Bob", world);
        inventoryOf(alice);
        inventoryOf(bob);
        Team red = team("Red", true, alice);
        Team blue = team("Blue", true, bob);
        when(blue.isBedDestroyed()).thenReturn(true);
        doReturn(red).when(arena).getTeam(alice);
        doReturn(blue).when(arena).getTeam(bob);
        map("teams").put("Red", red);
        map("teams").put("Blue", blue);
        join(alice, red);
        join(bob, blue);

        arena.killPlayer(alice);
        arena.killPlayer(bob);

        apiEvents.verify(() -> ApiEvents.spectate(arena, alice, PlayerSpectateEvent.Reason.DEATH));
        apiEvents.verify(() -> ApiEvents.spectate(arena, bob, PlayerSpectateEvent.Reason.FINAL_DEATH));
        assertTrue(arena.getSpectators().contains(alice));
        assertTrue(arena.getSpectators().contains(bob));
    }

    @Test
    void eliminatingATeamAnnouncesEliminatedForItsOnlinePlayers() throws Exception {
        arena.setStatus(GameStatus.playing);
        doNothing().when(arena).startEnding(any());
        Player alice = player("Alice", world);
        inventoryOf(alice);
        Team red = team("Red", true, alice);
        Team blue = team("Blue", true);
        map("teams").put("Red", red);
        map("teams").put("Blue", blue);
        join(alice, red);

        assertTrue(arena.eliminateTeam(red));

        apiEvents.verify(() -> ApiEvents.spectate(arena, alice, PlayerSpectateEvent.Reason.ELIMINATED));
    }

    @Test
    void theEndOfAGameAnnouncesGameEndForPlayersWhoStillPlay() throws Exception {
        arena.setStatus(GameStatus.ending);
        Player alice = player("Alice", world);
        inventoryOf(alice);
        Team red = team("Red", true, alice);
        join(alice, red);
        bukkit.when(() -> Bukkit.getPlayer(alice.getUniqueId())).thenReturn(alice);

        arena.watchEnding();

        apiEvents.verify(() -> ApiEvents.spectate(arena, alice, PlayerSpectateEvent.Reason.GAME_END));
    }

    @Test
    void anAddonCanVetoTheCountdownAndTheStart() {
        apiEvents.when(() -> ApiEvents.gameStarting(any(), anyBoolean(), any())).thenReturn(true);
        arena.setStatus(GameStatus.starting);
        arena.setPhaseTime(8);

        assertTrue(arena.vetoStart(true, GameStartingEvent.Stage.START));
        assertEquals(GameStatus.starting, arena.status());

        assertTrue(arena.vetoStart(false, GameStartingEvent.Stage.COUNTDOWN));
        assertEquals(GameStatus.starting, arena.status());

        assertTrue(arena.vetoStart(false, GameStartingEvent.Stage.START));
        assertEquals(GameStatus.waiting, arena.status());
        assertEquals(0, arena.getPhaseTime());
        verify(arena).broadcast(Msg.START_CANCELED);
        verify(arena, never()).cancelStart();
    }

    @Test
    void withoutAVetoNothingHappens() {
        arena.setStatus(GameStatus.starting);
        assertFalse(arena.vetoStart(false, GameStartingEvent.Stage.START));
        assertEquals(GameStatus.starting, arena.status());
        apiEvents.verify(() -> ApiEvents.gameStarting(arena, false, GameStartingEvent.Stage.START));
    }

    @Test
    void aVetoedCountdownKeepsTheArenaWaiting() throws Exception {
        arena.setStatus(GameStatus.waiting);
        arena.setMinPlayers(2);
        arena.setMaxInTeam(1);
        arena.getGamerules().AllowParties = false;
        arena.getGamerules().RandomTeams = false;
        Team red = team("Red", true);
        Team blue = team("Blue", true);
        map("teams").put("Red", red);
        map("teams").put("Blue", blue);
        Player alice = player("Alice", world);
        Player bob = player("Bob", world);
        join(alice, null);
        join(bob, null);
        bukkit.when(() -> Bukkit.getPlayer(alice.getUniqueId())).thenReturn(alice);
        bukkit.when(() -> Bukkit.getPlayer(bob.getUniqueId())).thenReturn(bob);
        Method check = Arena.class.getDeclaredMethod("checkIfCanStart");
        check.setAccessible(true);

        apiEvents.when(() -> ApiEvents.gameStarting(any(), anyBoolean(), any())).thenReturn(true);
        check.invoke(arena);
        assertEquals(GameStatus.waiting, arena.status());
        apiEvents.verify(() -> ApiEvents.gameStarting(arena, false, GameStartingEvent.Stage.COUNTDOWN));

        apiEvents.when(() -> ApiEvents.gameStarting(any(), anyBoolean(), any())).thenReturn(false);
        when(scheduler.runTaskTimer(any(Plugin.class), any(Runnable.class), anyLong(), anyLong())).thenReturn(mock(BukkitTask.class));
        check.invoke(arena);
        assertEquals(GameStatus.starting, arena.status());
    }

    @Test
    void theCountdownCanBeSetOnlyWhileStarting() throws Exception {
        assertFalse(arena.setCountdown(10));
        arena.setStatus(GameStatus.starting);
        assertFalse(arena.setCountdown(10));

        CountdownTimer timer = new CountdownTimer(new HashSet<>(), 30, arena);
        Field field = Arena.class.getDeclaredField("countdownTimer");
        field.setAccessible(true);
        field.set(arena, timer);

        assertTrue(arena.setCountdown(10));
        assertEquals(10, timer.getLeft());
        assertEquals(10, arena.getPhaseTime());
    }

    @Test
    void endingWithAWinnerUsesTheNormalEnd() {
        Team red = team("Red", true);
        doNothing().when(arena).startEnding(any());
        arena.endGameWithWinner(red);
        verify(arena, never()).startEnding(any());

        arena.setStatus(GameStatus.playing);
        arena.endGameWithWinner(null);
        verify(arena, never()).startEnding(any());
        arena.endGameWithWinner(red);
        verify(arena).startEnding(red);
    }

    @Test
    void anOnlinePlayerCanBeEliminatedAndTheirTeamKeepsPlaying() throws Exception {
        arena.setStatus(GameStatus.playing);
        doNothing().when(arena).startEnding(any());
        Player alice = player("Alice", world);
        Player carol = player("Carol", world);
        inventoryOf(alice);
        Team red = team("Red", true, alice, carol);
        Team blue = team("Blue", true);
        map("teams").put("Red", red);
        map("teams").put("Blue", blue);
        GamePlayer gp = join(alice, red);
        join(carol, red);
        bukkit.when(() -> Bukkit.getPlayer(alice.getUniqueId())).thenReturn(alice);

        assertTrue(arena.eliminatePlayer(alice.getUniqueId()));

        verify(gp).cancelRespawnTask();
        verify(red).removePlayer(alice);
        assertFalse(arena.isPlayerInArena(alice));
        assertTrue(arena.getFinishedPlayers().contains(gp));
        assertTrue(arena.getSpectators().contains(alice));
        apiEvents.verify(() -> ApiEvents.spectate(arena, alice, PlayerSpectateEvent.Reason.ELIMINATED));
        assertFalse(arena.eliminatePlayer(alice.getUniqueId()));
        verify(arena, never()).startEnding(any());
    }

    @Test
    void eliminatingTheLastPlayerOfATeamRunsTheWinCheck() throws Exception {
        arena.setStatus(GameStatus.playing);
        doNothing().when(arena).startEnding(any());
        Player alice = player("Alice", world);
        Player bob = player("Bob", world);
        inventoryOf(alice);
        Team red = team("Red", true, alice);
        Team blue = team("Blue", true, bob);
        map("teams").put("Red", red);
        map("teams").put("Blue", blue);
        join(alice, red);
        join(bob, blue);
        bukkit.when(() -> Bukkit.getPlayer(alice.getUniqueId())).thenReturn(alice);
        doAnswer(inv -> {
            when(red.isAlive()).thenReturn(false);
            return null;
        }).when(red).removePlayer(alice);

        assertTrue(arena.eliminatePlayer(alice.getUniqueId()));

        verify(arena).startEnding(blue);
    }

    @Test
    void eliminatingNeedsARunningGameAndAPlayer() {
        assertFalse(arena.eliminatePlayer(UUID.randomUUID()));
        arena.setStatus(GameStatus.playing);
        assertFalse(arena.eliminatePlayer(UUID.randomUUID()));
    }

    @Test
    void aWaitingPlayerCanBeRespawnedAtOnce() throws Exception {
        arena.setStatus(GameStatus.playing);
        Player alice = player("Alice", world);
        Team red = team("Red", true, alice);
        doReturn(red).when(arena).getTeam(alice);
        GamePlayer gp = join(alice, red);
        when(gp.isRespawning()).thenReturn(true);
        when(plugin.getMessages().render(any(), any(MessageKey.class), any())).thenReturn(Component.empty());
        arena.getSpectators().add(alice);

        assertTrue(arena.respawnNow(alice));

        verify(gp).cancelRespawnTask();
        assertFalse(arena.getSpectators().contains(alice));
        apiEvents.verify(() -> ApiEvents.respawn(arena, alice, red));
    }

    @Test
    void respawningNeedsAPlayerWhoWaitsToRespawn() throws Exception {
        arena.setStatus(GameStatus.playing);
        Player alice = player("Alice", world);
        Team red = team("Red", true, alice);
        GamePlayer gp = join(alice, red);
        assertFalse(arena.respawnNow(alice));
        arena.getSpectators().add(alice);
        assertFalse(arena.respawnNow(alice));
        when(gp.isRespawning()).thenReturn(true);
        arena.setStatus(GameStatus.waiting);
        assertFalse(arena.respawnNow(alice));
        verify(gp, never()).cancelRespawnTask();
    }

    @Test
    void aLivingPlayerMovesToAnotherTeamWithAFreshKit() throws Exception {
        arena.setStatus(GameStatus.playing);
        doNothing().when(arena).startEnding(any());
        Player alice = player("Alice", world);
        Team red = team("Red", true, alice);
        Team blue = team("Blue", true);
        map("teams").put("Red", red);
        map("teams").put("Blue", blue);
        GamePlayer gp = join(alice, red);

        assertTrue(arena.movePlayerToTeam(alice, blue));

        verify(red).removePlayer(alice);
        verify(blue).addPlayer(alice);
        verify(gp).setTeam(blue);
        verify(blue).equip(alice);
        verify(blue, never()).registerArmor(any());
    }

    @Test
    void aRespawningPlayerKeepsTheirStateWhenMoved() throws Exception {
        arena.setStatus(GameStatus.playing);
        doNothing().when(arena).startEnding(any());
        Player alice = player("Alice", world);
        Team red = team("Red", true, alice);
        Team blue = team("Blue", true);
        map("teams").put("Red", red);
        map("teams").put("Blue", blue);
        join(alice, red);
        arena.getSpectators().add(alice);

        assertTrue(arena.movePlayerToTeam(alice, blue));

        verify(blue).registerArmor(alice);
        verify(blue, never()).equip(any());
    }

    @Test
    void movingIsRefusedForDeadTeamsSameTeamAndOtherStates() throws Exception {
        Player alice = player("Alice", world);
        Team red = team("Red", true, alice);
        Team blue = team("Blue", false);
        join(alice, red);

        assertFalse(arena.movePlayerToTeam(alice, blue));
        arena.setStatus(GameStatus.playing);
        assertFalse(arena.movePlayerToTeam(alice, blue));
        assertFalse(arena.movePlayerToTeam(alice, red));
        assertFalse(arena.movePlayerToTeam(alice, null));
        assertFalse(arena.movePlayerToTeam(player("Nobody", world), red));
        verify(red, never()).removePlayer(any());
    }

    @Test
    void aRejoinSlotCanBeForfeited() throws Exception {
        arena.setStatus(GameStatus.playing);
        Player alice = player("Alice", world);
        Team red = team("Red", true);
        GamePlayer gp = join(alice, red);
        Field field = Arena.class.getDeclaredField("rejoin");
        field.setAccessible(true);
        RejoinManager rejoin = (RejoinManager) field.get(arena);
        rejoin.schedule(alice.getUniqueId(), 100, () -> { });
        bukkit.when(() -> Bukkit.getPlayer(alice.getUniqueId())).thenReturn(alice);
        Messages messages = plugin.getMessages();

        assertTrue(arena.getRejoinSlots().containsKey(alice.getUniqueId()));
        assertTrue(arena.forfeitRejoinSlot(alice.getUniqueId()));

        assertFalse(arena.getRejoinSlots().containsKey(alice.getUniqueId()));
        assertFalse(arena.isPlayerInArena(alice));
        assertTrue(arena.getFinishedPlayers().contains(gp));
        verify(messages).send(alice, Msg.REJOIN_TIME_OVER);
        assertFalse(arena.forfeitRejoinSlot(alice.getUniqueId()));
    }

    @Test
    void thePhaseTimerCanBeShortenedWhilePlaying() {
        when(scheduler.runTaskTimer(any(Plugin.class), any(Runnable.class), anyLong(), anyLong())).thenReturn(mock(BukkitTask.class));
        arena.setGamePhases(new GamePhases("t", List.of(new Phase("One", 600, List.of()), new Phase("Two", 0, List.of()))));
        assertFalse(arena.hasPhaseTimer());
        assertFalse(arena.setPhaseTimeLeft(5));

        arena.setStatus(GameStatus.playing);
        arena.getGamePhases().start(arena);
        assertTrue(arena.hasPhaseTimer());
        assertTrue(arena.setPhaseTimeLeft(5));
        assertEquals(5, arena.getPhaseTime());
        assertEquals(5, arena.getGamePhases().getCurrentPhase().getDuration());
        assertEquals(600, arena.getPhaseDuration());
        assertEquals(2, arena.getPhaseList().size());
        assertEquals(0, arena.getCurrentPhaseIndex());
    }

    @Test
    void aShutdownResetsTheGameStart() throws Exception {
        Field start = Arena.class.getDeclaredField("gameStartMillis");
        start.setAccessible(true);
        start.setLong(arena, 12345L);
        assertEquals(12345L, arena.getGameStartMillis());

        arena.forceShutdown();

        assertEquals(0L, arena.getGameStartMillis());
    }

    @Test
    void anAdminSkipRunsThePhaseActionsAsForced() {
        arena.setGamePhases(new GamePhases("t", List.of(new Phase("One", 0, List.of()),
                new Phase("Two", 0, List.of(new PhaseAction("FORCED_PROBE"))))));
        List<Boolean> seen = new ArrayList<>();
        PhaseActionRegistry.register("FORCED_PROBE", (a, argument) -> seen.add(PhaseActionRun.forced()));
        try {
            arena.setStatus(GameStatus.playing);
            arena.advancePhase();
            assertEquals(List.of(true), seen);
            assertFalse(PhaseActionRun.forced());
        } finally {
            PhaseActionRegistry.unregister("FORCED_PROBE");
        }
    }

    @Test
    void aNewGameTurnsNaturalRegenerationBackOn() {
        arena.getGamerules().NaturalRegeneration = true;
        try {
            arena.start();
        } catch (RuntimeException ignored) {
        }
        verify(world).setGameRule(GameRule.NATURAL_REGENERATION, true);
    }

    @Test
    void aNewGameKeepsNaturalRegenerationOffWhenTheGameruleIsOff() {
        arena.getGamerules().NaturalRegeneration = false;
        try {
            arena.start();
        } catch (RuntimeException ignored) {
        }
        verify(world).setGameRule(GameRule.NATURAL_REGENERATION, false);
        verify(world, never()).setGameRule(GameRule.NATURAL_REGENERATION, true);
    }
}
