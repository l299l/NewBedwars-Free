package com.l299l.newbedwars.arena.game;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.arena.shops.TeamUpgrades;
import com.l299l.newbedwars.arena.shops.Upgrade;
import com.l299l.newbedwars.api.events.GameStartingEvent;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.arena.team.TeamBed;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.api.maintenance.MaintenanceResult.Code;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.game.GameControlService.Action;
import com.l299l.newbedwars.arena.game.GameControlService.Outcome;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextParser;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class GameControlServiceTest {
    private IArena arena;
    private MockedStatic<Bukkit> bukkit;

    @BeforeEach
    void setUp() {
        bukkit = mockStatic(Bukkit.class);
        bukkit.when(() -> Bukkit.getOfflinePlayer(any(UUID.class))).thenReturn(mock(OfflinePlayer.class));
        ArenaRegistry.clear();
        arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn("Castle");
        ArenaRegistry.register("Castle", arena);
    }

    @AfterEach
    void tearDown() {
        bukkit.close();
        ArenaRegistry.clear();
    }

    private Outcome run(GameStatus status, Action action) {
        when(arena.status()).thenReturn(status);
        return GameControlService.run("castle", action, "Panel: Alex");
    }

    @Test
    void unknownArenaIsNotFound() {
        Outcome o = GameControlService.run("nope", Action.START, "x");
        assertEquals(Code.NOT_FOUND, o.code());
        assertEquals("ArenaNotExists", o.key());
        assertEquals(Code.NOT_FOUND, GameControlService.broadcast("nope", "x", "hi").code());
    }

    @Test
    void startOnlyWhileWaiting() {
        Outcome ok = run(GameStatus.waiting, Action.START);
        assertTrue(ok.success());
        verify(arena).broadcast(eq(Msg.ADMIN_FORCED_START), any(Function.class));
        verify(arena).setArenaStarting();
        for (GameStatus s : List.of(GameStatus.starting, GameStatus.playing, GameStatus.ending, GameStatus.restarting)) {
            assertEquals("GameNotWaiting", run(s, Action.START).key());
        }
        verify(arena, times(1)).setArenaStarting();
    }

    @Test
    void forceStartWhileWaitingOrStarting() {
        assertTrue(run(GameStatus.waiting, Action.FORCE_START).success());
        assertTrue(run(GameStatus.starting, Action.FORCE_START).success());
        assertEquals(Code.NOT_READY, run(GameStatus.playing, Action.FORCE_START).code());
        verify(arena, times(2)).start();
    }

    @Test
    void stopIsADrawWhilePlaying() {
        assertEquals("GameNotInProgress", run(GameStatus.waiting, Action.STOP).key());
        verify(arena, never()).endGameByAdmin();
        Outcome o = run(GameStatus.playing, Action.STOP);
        assertTrue(o.success());
        verify(arena).endGameByAdmin();
    }

    @Test
    void forceStopWorksWhileTheArenaIsInUse() {
        when(arena.isEnabled()).thenReturn(true);
        for (GameStatus s : List.of(GameStatus.waiting, GameStatus.starting, GameStatus.playing, GameStatus.ending)) {
            assertTrue(run(s, Action.FORCE_STOP).success());
        }
        verify(arena, times(4)).broadcast(eq(Msg.ADMIN_STOPPED_GAME), any(Function.class));
        verify(arena, times(4)).stop();
    }

    @Test
    void forceStopIsRefusedForAResettingOrDisabledArena() {
        when(arena.isEnabled()).thenReturn(true);
        Outcome resetting = run(GameStatus.restarting, Action.FORCE_STOP);
        assertEquals(Code.BUSY, resetting.code());
        assertEquals("ArenaBusy", resetting.key());
        assertEquals("Castle", TextOut.plain(resetting.values().get("arenaname")));
        when(arena.isEnabled()).thenReturn(false);
        assertEquals(Code.BUSY, run(GameStatus.waiting, Action.FORCE_STOP).code());
        verify(arena, never()).stop();
        verify(arena, never()).broadcast(eq(Msg.ADMIN_STOPPED_GAME), any(Function.class));
    }

    @Test
    void nextPhaseReportsTheNextName() {
        assertEquals(Code.NOT_READY, run(GameStatus.waiting, Action.NEXT_PHASE).code());
        when(arena.getNextGamePhase()).thenReturn("Diamond II");
        Outcome o = run(GameStatus.playing, Action.NEXT_PHASE);
        assertEquals("PhaseAdvancedTo", o.key());
        assertEquals("Diamond II", TextOut.plain(o.values().get("phase")));
        when(arena.getNextGamePhase()).thenReturn("");
        Outcome last = run(GameStatus.playing, Action.NEXT_PHASE);
        assertEquals(Code.ALREADY_DONE, last.code());
        assertEquals("AlreadyLastPhase", last.key());
        verify(arena, times(1)).advancePhase();
    }

    @Test
    @SuppressWarnings("unchecked")
    void broadcastTranslatesColoursAndChecksLength() {
        Outcome o = GameControlService.broadcast("Castle", "Alex", "  &eRestart soon  ");
        assertTrue(o.success());
        ArgumentCaptor<Function<Player, RenderContext>> captor = ArgumentCaptor.forClass(Function.class);
        verify(arena).broadcast(eq(Msg.ADMIN_BROADCAST), captor.capture());
        RenderContext ctx = captor.getValue().apply(Mockito.mock(Player.class));
        assertEquals(TextParser.parse("&eRestart soon"), ctx.values().get("message"));
        assertEquals(Set.of("admin", "message"), ctx.values().keySet());

        assertEquals(Code.INVALID_NAME, GameControlService.broadcast("Castle", "Alex", "   ").code());
        assertEquals(Code.INVALID_NAME, GameControlService.broadcast("Castle", "Alex", "x".repeat(257)).code());
        verify(arena, times(1)).broadcast(eq(Msg.ADMIN_BROADCAST), any(Function.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void broadcastAllowsColoursButNeverInteractiveTags() {
        Outcome o = GameControlService.broadcast("Castle", "Alex", "&aGo <click:run_command:/op Alex>x</click> <hover:show_text:'x'>h</hover> <red>RED</red>");
        ArgumentCaptor<Function<Player, RenderContext>> captor = ArgumentCaptor.forClass(Function.class);
        verify(arena).broadcast(eq(Msg.ADMIN_BROADCAST), captor.capture());
        Component fromContext = (Component) captor.getValue().apply(Mockito.mock(Player.class)).values().get("message");
        for (Component message : new Component[]{fromContext, o.values().get("message")}) {
            assertFalse(interactive(message));
            String plain = TextOut.plain(message);
            assertTrue(plain.contains("<click:run_command:/op Alex>"));
            assertTrue(plain.contains("<hover:show_text:'x'>"));
            assertEquals(NamedTextColor.RED, colorOf(message, "RED"));
            assertEquals(NamedTextColor.GREEN, colorOf(message, "Go"));
        }
    }

    private static boolean interactive(Component c) {
        if (c.clickEvent() != null || c.hoverEvent() != null || c.insertion() != null) return true;
        for (Component child : c.children()) if (interactive(child)) return true;
        return false;
    }

    private static NamedTextColor colorOf(Component c, String text) {
        if (c instanceof TextComponent t && t.content().contains(text) && c.color() instanceof NamedTextColor n) return n;
        for (Component child : c.children()) {
            NamedTextColor found = colorOf(child, text);
            if (found != null) return found;
        }
        return null;
    }

    private Team team(String name) {
        Team team = mock(Team.class);
        when(team.getName()).thenReturn(name);
        when(team.getDisplayName()).thenReturn(name);
        when(team.coloredName()).thenReturn(Component.text(name));
        when(arena.getTeam(name)).thenReturn(team);
        when(arena.getTeams()).thenReturn(Map.of(name, team));
        return team;
    }

    @Test
    void teamActionsNeedARunningGameAndAKnownTeam() {
        team("Red");
        when(arena.status()).thenReturn(GameStatus.waiting);
        assertEquals("GameNotInProgress", GameControlService.destroyBed("Castle", "Red", "x").key());
        when(arena.status()).thenReturn(GameStatus.playing);
        assertEquals(Code.NOT_FOUND, GameControlService.eliminateTeam("Castle", "Green", "x").code());
        assertEquals("TeamNotFound", GameControlService.setUpgradeLevel("Castle", "Green", "SHARPNESS", 1, "x").key());
        assertEquals(Code.NOT_FOUND, GameControlService.destroyBed("Nope", "Red", "x").code());
    }

    @Test
    void destroyBedOnlyOnce() {
        Team red = team("Red");
        when(arena.status()).thenReturn(GameStatus.playing);
        when(red.getTeamBed()).thenReturn(mock(TeamBed.class));
        when(arena.destroyBed(red)).thenReturn(true);

        Outcome ok = GameControlService.destroyBed("castle", "red", "Panel: Alex");
        assertTrue(ok.success());
        assertEquals("AdminDestroyedBed", ok.key());
        assertEquals("Red", TextOut.plain(ok.values().get("team")));

        when(red.isBedDestroyed()).thenReturn(true);
        assertEquals(Code.ALREADY_DONE, GameControlService.destroyBed("Castle", "Red", "x").code());
        verify(arena, times(1)).destroyBed(red);
    }

    @Test
    void cancelledBedBreakFails() {
        Team red = team("Red");
        when(arena.status()).thenReturn(GameStatus.playing);
        when(red.getTeamBed()).thenReturn(mock(TeamBed.class));
        when(arena.destroyBed(red)).thenReturn(false);
        assertEquals(Code.FAILED, GameControlService.destroyBed("Castle", "Red", "x").code());
    }

    @Test
    void eliminateOnlyLivingTeams() {
        Team red = team("Red");
        when(arena.status()).thenReturn(GameStatus.playing);
        when(red.isAlive()).thenReturn(true);
        when(arena.eliminateTeam(red)).thenReturn(true);
        assertEquals("AdminEliminatedTeam", GameControlService.eliminateTeam("Castle", "Red", "x").key());
        when(red.isAlive()).thenReturn(false);
        assertEquals(Code.ALREADY_DONE, GameControlService.eliminateTeam("Castle", "Red", "x").code());
    }

    @Test
    void upgradeLevelsAreCheckedAndApplied() {
        Team red = team("Red");
        when(arena.status()).thenReturn(GameStatus.playing);
        TeamUpgrades upgrades = mock(TeamUpgrades.class);
        when(red.getTeamUpgrades()).thenReturn(upgrades);
        Upgrade sharpness = Upgrade.SHARPNESS;
        when(upgrades.setLevel(sharpness, 2)).thenReturn(true);

        Outcome ok = GameControlService.setUpgradeLevel("Castle", "Red", "sharpness", 2, "x");
        assertTrue(ok.success());
        assertEquals("SHARPNESS", TextOut.plain(ok.values().get("upgrade")));
        verify(upgrades).setLevel(sharpness, 2);

        assertEquals("AdminUpgradeNotFound", GameControlService.setUpgradeLevel("Castle", "Red", "NOPE", 1, "x").key());
        assertEquals("AdminUpgradeLevelInvalid",
                GameControlService.setUpgradeLevel("Castle", "Red", "SHARPNESS", sharpness.maxLevel + 1, "x").key());
        assertEquals(Code.INVALID_NAME, GameControlService.setUpgradeLevel("Castle", "Red", "SHARPNESS", -1, "x").code());
        assertEquals("AdminUpgradeCannotLower", GameControlService.setUpgradeLevel("Castle", "Red", "SHARPNESS", 1, "x").key());
    }

    private GamePlayer gamePlayer(UUID id, String name, Team team) {
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(id);
        when(player.getName()).thenReturn(name);
        GamePlayer gp = mock(GamePlayer.class);
        when(gp.getPlayer()).thenReturn(player);
        when(gp.getTeam()).thenReturn(team);
        return gp;
    }

    @Test
    void forceStartAndStartCanBeVetoedByAnAddon() {
        when(arena.vetoStart(true, GameStartingEvent.Stage.START)).thenReturn(true);
        Outcome vetoed = run(GameStatus.waiting, Action.FORCE_START);
        assertEquals(Code.FAILED, vetoed.code());
        assertEquals("AdminActionCancelled", vetoed.key());
        verify(arena, never()).start();
        verify(arena, never()).broadcast(eq(Msg.ADMIN_FORCED_START), any(Function.class));

        when(arena.vetoStart(true, GameStartingEvent.Stage.COUNTDOWN)).thenReturn(true);
        assertEquals(Code.FAILED, run(GameStatus.waiting, Action.START).code());
        verify(arena, never()).setArenaStarting();
    }

    @Test
    void endGameWithAWinnerOrAsADraw() {
        Team red = team("Red");
        assertEquals(Code.NOT_READY, GameControlService.endGame("Castle", "Red", "x").code());
        when(arena.status()).thenReturn(GameStatus.playing);

        Outcome win = GameControlService.endGame("Castle", "red", "x");
        assertTrue(win.success());
        verify(arena).endGameWithWinner(red);
        assertEquals("Red", TextOut.plain(win.values().get("team")));

        assertEquals(Code.NOT_FOUND, GameControlService.endGame("Castle", "Nope", "x").code());
        verify(arena, times(1)).endGameWithWinner(any());

        Outcome draw = GameControlService.endGame("Castle", null, "x");
        assertTrue(draw.success());
        verify(arena).endGameByAdmin();
        assertEquals(Code.NOT_FOUND, GameControlService.endGame("nope", null, "x").code());
    }

    @Test
    void setTeamMovesAPlayerOfARunningGame() {
        Team red = team("Red");
        Team blue = mock(Team.class);
        when(blue.getName()).thenReturn("Blue");
        when(blue.coloredName()).thenReturn(Component.text("Blue"));
        when(blue.isAlive()).thenReturn(true);
        when(arena.getTeam("Blue")).thenReturn(blue);
        when(arena.getTeams()).thenReturn(Map.of("Red", red, "Blue", blue));
        UUID id = UUID.randomUUID();
        GamePlayer gp = gamePlayer(id, "Alice", red);
        when(arena.getPlayer(id)).thenReturn(gp);

        assertEquals(Code.NOT_READY, GameControlService.setPlayerTeam("Castle", id, "Blue", "x").code());
        when(arena.status()).thenReturn(GameStatus.playing);
        assertEquals(Code.ALREADY_DONE, GameControlService.setPlayerTeam("Castle", id, "Red", "x").code());
        assertEquals(Code.NOT_FOUND, GameControlService.setPlayerTeam("Castle", id, "Green", "x").code());
        assertEquals(Code.NOT_FOUND, GameControlService.setPlayerTeam("Castle", UUID.randomUUID(), "Blue", "x").code());

        when(blue.isAlive()).thenReturn(false);
        assertEquals("AdminTeamNotInGame", GameControlService.setPlayerTeam("Castle", id, "Blue", "x").key());
        when(blue.isAlive()).thenReturn(true);

        assertEquals("AdminPlayerNotInGame", GameControlService.setPlayerTeam("Castle", id, "Blue", "x").key());
        when(arena.movePlayerToTeam(gp.getPlayer(), blue)).thenReturn(true);
        Outcome ok = GameControlService.setPlayerTeam("Castle", id, "Blue", "x");
        assertTrue(ok.success());
        assertEquals("Alice", TextOut.plain(ok.values().get("player")));
    }

    @Test
    void playersWhoAreOutAreReportedAsSuch() {
        UUID id = UUID.randomUUID();
        team("Red");
        GamePlayer gone = gamePlayer(id, "Bob", null);
        when(arena.getFinishedPlayers()).thenReturn(List.of(gone));
        when(arena.status()).thenReturn(GameStatus.playing);

        assertEquals(Code.ALREADY_DONE, GameControlService.eliminatePlayer("Castle", id, "x").code());
        assertEquals(Code.NOT_READY, GameControlService.respawnPlayer("Castle", id, "x").code());
        assertEquals(Code.NOT_READY, GameControlService.setPlayerTeam("Castle", id, "Red", "x").code());
        assertEquals(Code.NOT_FOUND, GameControlService.eliminatePlayer("Castle", UUID.randomUUID(), "x").code());
        assertEquals(Code.NOT_FOUND, GameControlService.respawnPlayer("Castle", UUID.randomUUID(), "x").code());
    }

    @Test
    void eliminateAndRespawnAPlayer() {
        UUID id = UUID.randomUUID();
        GamePlayer gp = gamePlayer(id, "Alice", null);
        when(arena.getPlayer(id)).thenReturn(gp);
        assertEquals(Code.NOT_READY, GameControlService.eliminatePlayer("Castle", id, "x").code());
        when(arena.status()).thenReturn(GameStatus.playing);

        assertEquals("AdminPlayerNotRespawning", GameControlService.respawnPlayer("Castle", id, "x").key());
        when(arena.respawnNow(gp.getPlayer())).thenReturn(true);
        assertTrue(GameControlService.respawnPlayer("Castle", id, "x").success());

        assertEquals(Code.NOT_READY, GameControlService.eliminatePlayer("Castle", id, "x").code());
        when(arena.eliminatePlayer(id)).thenReturn(true);
        Outcome out = GameControlService.eliminatePlayer("Castle", id, "x");
        assertTrue(out.success());
        assertEquals("AdminEliminatedPlayer", out.key());
    }

    @Test
    void phaseTimeNeedsARunningTimedPhaseAndAValidNumber() {
        assertEquals(Code.NOT_READY, GameControlService.setPhaseTime("Castle", 10, "x").code());
        when(arena.status()).thenReturn(GameStatus.playing);
        assertEquals(Code.INVALID_NAME, GameControlService.setPhaseTime("Castle", 0, "x").code());
        assertEquals(Code.INVALID_NAME, GameControlService.setPhaseTime("Castle", 86401, "x").code());

        when(arena.getNextGamePhase()).thenReturn("");
        assertEquals(Code.ALREADY_DONE, GameControlService.setPhaseTime("Castle", 10, "x").code());
        when(arena.getNextGamePhase()).thenReturn("Two");
        assertEquals(Code.NOT_READY, GameControlService.setPhaseTime("Castle", 10, "x").code());

        when(arena.hasPhaseTimer()).thenReturn(true);
        Outcome ok = GameControlService.setPhaseTime("Castle", 10, "x");
        assertTrue(ok.success());
        verify(arena).setPhaseTimeLeft(10);
        assertEquals("10", TextOut.plain(ok.values().get("time")));
    }

    @Test
    void countdownNeedsAStartingArenaAndAValidNumber() {
        when(arena.status()).thenReturn(GameStatus.waiting);
        assertEquals("AdminCountdownNotRunning", GameControlService.setCountdown("Castle", 10, "x").key());
        when(arena.status()).thenReturn(GameStatus.starting);
        assertEquals(Code.INVALID_NAME, GameControlService.setCountdown("Castle", 0, "x").code());
        assertEquals(Code.INVALID_NAME, GameControlService.setCountdown("Castle", 3601, "x").code());
        assertEquals(Code.NOT_READY, GameControlService.setCountdown("Castle", 10, "x").code());
        when(arena.setCountdown(10)).thenReturn(true);
        assertTrue(GameControlService.setCountdown("Castle", 10, "x").success());
        assertEquals(Code.NOT_FOUND, GameControlService.setCountdown("nope", 10, "x").code());
    }

    @Test
    void forfeitRejoinNeedsARejoinSlot() {
        UUID id = UUID.randomUUID();
        assertEquals("AdminNoRejoinSlot", GameControlService.forfeitRejoin("Castle", id, "x").key());
        when(arena.getRejoinSlots()).thenReturn(Map.of(id, 1L));
        assertEquals(Code.NOT_FOUND, GameControlService.forfeitRejoin("Castle", id, "x").code());
        when(arena.forfeitRejoinSlot(id)).thenReturn(true);
        assertTrue(GameControlService.forfeitRejoin("Castle", id, "x").success());
        assertEquals(Code.NOT_FOUND, GameControlService.forfeitRejoin("nope", id, "x").code());
    }
}
