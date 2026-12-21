package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.api.display.NametagVisibility;
import com.l299l.newbedwars.api.events.ArenaStateChangeEvent;
import com.l299l.newbedwars.api.events.MapChosenEvent;
import com.l299l.newbedwars.api.events.MapVoteEvent;
import com.l299l.newbedwars.api.events.PartyChangeEvent;
import com.l299l.newbedwars.api.events.PlayerRespawnArenaEvent;
import com.l299l.newbedwars.api.events.ShopItemStackEvent;
import com.l299l.newbedwars.api.events.TrapTriggerEvent;
import com.l299l.newbedwars.api.view.ArenaState;
import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.GeneratorKind;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.generators.GeneratorType;
import com.l299l.newbedwars.arena.group.ArenaGroup;
import com.l299l.newbedwars.parties.Party;
import com.l299l.newbedwars.utils.TeamColorId;
import com.l299l.newbedwars.api.events.*;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.join.JoinRefusal;
import com.l299l.newbedwars.arena.team.Team;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ApiEventsTest {
    private MockedStatic<Bukkit> bukkit;
    private PluginManager pm;
    private IArena arena;
    private Team team;
    private Player player;

    @BeforeEach
    void setUp() {
        bukkit = mockStatic(Bukkit.class);
        pm = mock(PluginManager.class);
        bukkit.when(Bukkit::getPluginManager).thenReturn(pm);
        arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn("A1");
        team = new Team(TeamColorId.RED, "Red", arena);
        player = mock(Player.class);
    }

    @AfterEach
    void tearDown() {
        bukkit.close();
    }

    private <E extends Event> E captured(Class<E> type) {
        ArgumentCaptor<Event> captor = ArgumentCaptor.forClass(Event.class);
        verify(pm).callEvent(captor.capture());
        assertInstanceOf(type, captor.getValue());
        return type.cast(captor.getValue());
    }

    private void cancelEverything() {
        doAnswer(inv -> {
            Event e = inv.getArgument(0);
            if (e instanceof Cancellable c) c.setCancelled(true);
            return null;
        }).when(pm).callEvent(any(Event.class));
    }

    @Test
    void phaseChangeCarriesNamesAndForcedFlag() {
        ApiEvents.phaseChange(arena, "Diamond II", "Beds gone", true);
        GamePhaseChangeEvent e = captured(GamePhaseChangeEvent.class);
        assertEquals("Diamond II", e.getPrevious());
        assertEquals("Beds gone", e.getNext());
        assertTrue(e.isForced());
    }

    @Test
    void arenaChatCarriesMessageAndTeam() {
        ApiEvents.arenaChat(arena, player, "gg", Component.text("gg"), true, team);
        ArenaChatEvent e = captured(ArenaChatEvent.class);
        assertSame(player, e.getPlayer());
        assertEquals("gg", e.getMessage());
        assertTrue(e.isTeamChat());
        assertEquals("Red", e.getTeam().getName());
    }

    @Test
    void bedsDestroyedListsTeams() {
        ApiEvents.bedsDestroyed(arena, List.of(team));
        BedsDestroyedEvent e = captured(BedsDestroyedEvent.class);
        assertEquals(1, e.getTeams().size());
        assertThrows(UnsupportedOperationException.class, () -> e.getTeams().clear());
    }

    @Test
    void teamEliminatedCarriesTeam() {
        ApiEvents.teamEliminated(arena, team);
        assertEquals("Red", captured(TeamEliminatedEvent.class).getTeam().getName());
    }

    @Test
    void generatorUpgradeMapsKind() {
        ApiEvents.generatorUpgrade(arena, GeneratorType.EMERALD, 3);
        GeneratorUpgradeEvent e = captured(GeneratorUpgradeEvent.class);
        assertEquals(GeneratorKind.EMERALD, e.getKind());
        assertEquals(3, e.getLevel());
    }

    @Test
    void gameStartCarriesArena() {
        ApiEvents.gameStart(arena);
        assertEquals("A1", captured(GameStartEvent.class).getArena().getName());
    }

    @Test
    void gameEndCarriesWinnerOrNullOnDraw() {
        ApiEvents.gameEnd(arena, team, GameEndEvent.Reason.WIN, List.of());
        assertEquals("Red", captured(GameEndEvent.class).getWinner().getName());
    }

    @Test
    void gameEndCarriesTheReasonAndTheWinnerIds() {
        UUID id = UUID.randomUUID();
        ApiEvents.gameEnd(arena, team, GameEndEvent.Reason.MOST_KILLS, List.of(id));
        GameEndEvent e = captured(GameEndEvent.class);
        assertEquals(GameEndEvent.Reason.MOST_KILLS, e.getReason());
        assertEquals(List.of(id), e.getWinners());
        assertThrows(UnsupportedOperationException.class, () -> e.getWinners().add(UUID.randomUUID()));
    }

    @Test
    void playerDeathIsReturnedSoTheCallerSeesWhatListenersChanged() {
        doAnswer(inv -> {
            PlayerDeathArenaEvent e = inv.getArgument(0);
            e.setRespawnDelay(9);
            e.setCancelled(true);
            return null;
        }).when(pm).callEvent(any(Event.class));
        PlayerDeathArenaEvent e = ApiEvents.playerDeath(arena, player, null, DamageCause.FALL, false, null, 5, List.of());
        assertEquals(9, e.getRespawnDelay());
        assertTrue(e.isCancelled());
        assertEquals(DamageCause.FALL, e.getCause());
        assertEquals("A1", e.getArena().getName());
    }

    @Test
    void reloadEventCarriesTheStage() {
        ApiEvents.reload(NewBedwarsReloadEvent.Stage.PRE);
        assertEquals(NewBedwarsReloadEvent.Stage.PRE, captured(NewBedwarsReloadEvent.class).getStage());
    }

    @Test
    void sendToLobbyEventIsBuiltHereAndReturnedToTheCaller() {
        Location lobby = mock(Location.class);
        PlayerSendToLobbyEvent e = ApiEvents.sendToLobby(player, PlayerSendToLobbyEvent.Reason.ADDON, lobby);
        assertSame(player, e.getPlayer());
        assertEquals(PlayerSendToLobbyEvent.Reason.ADDON, e.getReason());
        assertSame(lobby, e.getTarget());
        verify(pm).callEvent(e);
    }

    @Test
    void gameEndDrawHasNoWinner() {
        ApiEvents.gameEnd(arena, null, GameEndEvent.Reason.DRAW, List.of());
        assertNull(captured(GameEndEvent.class).getWinner());
    }

    @Test
    void arenaResetCarriesStage() {
        ApiEvents.arenaReset(arena, ArenaResetEvent.Stage.POST);
        assertEquals(ArenaResetEvent.Stage.POST, captured(ArenaResetEvent.class).getStage());
    }

    @Test
    void joinIsAllowedByDefaultAndCarriesRejoinFlag() {
        assertTrue(ApiEvents.playerJoin(arena, player, true));
        PlayerJoinArenaEvent e = captured(PlayerJoinArenaEvent.class);
        assertTrue(e.isRejoin());
        assertSame(player, e.getPlayer());
    }

    @Test
    void cancelledJoinIsReported() {
        cancelEverything();
        assertFalse(ApiEvents.playerJoin(arena, player, false));
    }

    @Test
    void leaveCarriesReason() {
        ApiEvents.playerLeave(arena, player, LeaveReason.DISCONNECT);
        assertEquals(LeaveReason.DISCONNECT, captured(PlayerLeaveArenaEvent.class).getReason());
    }

    @Test
    void bedBreakCarriesACopyOfTheBedLocation() {
        Location bed = new Location(null, 5, 65, 7);
        team.setTeamBed(bed);
        ApiEvents.bedBreak(arena, team, player);
        Location seen = captured(BedBreakEvent.class).getLocation();
        assertEquals(5, seen.getX());
        assertEquals(7, seen.getZ());
        seen.setX(99);
        assertEquals(5, bed.getX());
    }

    @Test
    void killCarriesLocationWeaponVoidFlagAndAssisters() {
        Player helper = mock(Player.class);
        ItemStack weapon = mock(ItemStack.class);
        ItemStack copy = mock(ItemStack.class);
        when(weapon.clone()).thenReturn(copy);
        when(copy.clone()).thenReturn(copy);
        Location at = new Location(null, 1, 2, 3);
        List<Player> assisters = new ArrayList<>(List.of(helper));
        ApiEvents.playerKill(arena, player, null, false, DamageCause.VOID, null, at, weapon, true, assisters);
        PlayerKillEvent e = captured(PlayerKillEvent.class);
        assertEquals(3, e.getVictimLocation().getZ());
        e.getVictimLocation().setZ(0);
        assertEquals(3, e.getVictimLocation().getZ());
        assertSame(copy, e.getWeapon());
        assertTrue(e.isVoid());
        assertEquals(List.of(helper), e.getAssisters());
        assisters.clear();
        assertEquals(1, e.getAssisters().size());
    }

    @Test
    void arenaChatCancelIsReportedBeforeDelivery() {
        assertTrue(ApiEvents.arenaChat(arena, player, "gg", Component.text("gg"), false, null));
        cancelEverything();
        assertFalse(ApiEvents.arenaChat(arena, player, "gg", Component.text("gg"), false, null));
    }

    @Test
    void shopOpenCarriesKindAndTeamAndCanBeCancelled() {
        assertTrue(ApiEvents.shopOpen(arena, player, ShopOpenEvent.Kind.SHOP, team));
        cancelEverything();
        assertFalse(ApiEvents.shopOpen(arena, player, ShopOpenEvent.Kind.UPGRADES, null));
    }

    @Test
    void shopCloseIsInformationOnly() {
        ApiEvents.shopClose(arena, player, ShopOpenEvent.Kind.UPGRADES, team);
        ShopCloseEvent e = captured(ShopCloseEvent.class);
        assertEquals(ShopOpenEvent.Kind.UPGRADES, e.getKind());
        assertEquals(team.getName(), e.getTeam().orElseThrow().getName());
        assertFalse(e instanceof Cancellable);
    }

    @Test
    void bedBreakCancelIsReported() {
        assertTrue(ApiEvents.bedBreak(arena, team, player));
        cancelEverything();
        assertFalse(ApiEvents.bedBreak(arena, team, player));
    }

    @Test
    void killCarriesFinalFlagKillerAndCause() {
        Player killer = mock(Player.class);
        ApiEvents.playerKill(arena, player, killer, true, DamageCause.VOID, null, new Location(null, 1, 2, 3), null, true, List.of());
        PlayerKillEvent e = captured(PlayerKillEvent.class);
        assertSame(player, e.getVictim());
        assertSame(killer, e.getKiller());
        assertTrue(e.isFinalKill());
        assertEquals(DamageCause.VOID, e.getCause());
        assertTrue(e.getDragonTeam().isEmpty());
    }

    @Test
    void killByDragonCarriesTheDragonTeam() {
        ApiEvents.playerKill(arena, player, null, false, DamageCause.ENTITY_EXPLOSION, team, new Location(null, 0, 0, 0), null, false, List.of());
        assertEquals(team.getName(), captured(PlayerKillEvent.class).getDragonTeam().orElseThrow().getName());
    }

    @Test
    void killerMayBeNull() {
        ApiEvents.playerKill(arena, player, null, false, DamageCause.FALL, null, new Location(null, 0, 0, 0), null, false, List.of());
        assertNull(captured(PlayerKillEvent.class).getKiller());
    }

    @Test
    void shopPurchaseCarriesDetailsAndCanBeCancelled() {
        assertEquals(4, ApiEvents.shopPurchase(arena, player, "Wool", ShopPurchaseEvent.Kind.ITEM, "IRON", 4, null));
        cancelEverything();
        assertEquals(-1, ApiEvents.shopPurchase(arena, player, "Wool", ShopPurchaseEvent.Kind.ITEM, "IRON", 4, null));
    }

    @Test
    void teamUpgradeCarriesLevelAndCanBeCancelled() {
        cancelEverything();
        assertFalse(ApiEvents.teamUpgrade(arena, team, "SHARPNESS", 2, player));
        ArgumentCaptor<Event> captor = ArgumentCaptor.forClass(Event.class);
        verify(pm).callEvent(captor.capture());
        TeamUpgradeEvent e = (TeamUpgradeEvent) captor.getValue();
        assertEquals("SHARPNESS", e.getUpgrade());
        assertEquals(2, e.getNewLevel());
        assertEquals("Red", e.getTeam().getName());
    }

    @Test
    void armorEquipReturnsArmorReplacedByListener() {
        ItemStack[] original = new ItemStack[4];
        ItemStack[] replacement = new ItemStack[]{mock(ItemStack.class), null, null, null};
        doAnswer(inv -> {
            ((ArmorEquipEvent) inv.getArgument(0)).setArmor(replacement);
            return null;
        }).when(pm).callEvent(any(Event.class));
        ItemStack[] result = ApiEvents.armorEquip(arena, player, original);
        assertNotSame(replacement, result);
        assertArrayEquals(replacement, result);
    }

    @Test
    void armorEquipKeepsArmorWhenNobodyChangesIt() {
        ItemStack[] original = new ItemStack[4];
        assertArrayEquals(original, ApiEvents.armorEquip(arena, player, original));
    }

    @Test
    void armorEquipRejectsWrongSize() {
        ApiEvents.armorEquip(arena, player, new ItemStack[4]);
        ArmorEquipEvent e = captured(ArmorEquipEvent.class);
        assertThrows(IllegalArgumentException.class, () -> e.setArmor(new ItemStack[3]));
    }

    @Test
    void mapVoteCarriesVoterAndChoiceAndCanBeCancelled() {
        IArena voted = mock(IArena.class);
        when(voted.getArenaName()).thenReturn("B2");
        assertEquals(1, ApiEvents.mapVote(arena, player, voted));
        MapVoteEvent e = captured(MapVoteEvent.class);
        assertSame(player, e.getPlayer());
        assertEquals("A1", e.getArena().getName());
        assertEquals("B2", e.getVotedArena().getName());
    }

    @Test
    void cancelledMapVoteIsReported() {
        cancelEverything();
        assertEquals(0, ApiEvents.mapVote(arena, player, arena));
    }

    @Test
    void teamPickCarriesPlayerTeamsAndMovedPlayers() {
        Player mate = mock(Player.class);
        assertTrue(ApiEvents.teamPick(arena, player, team, null, List.of(player, mate)));
        TeamPickEvent e = captured(TeamPickEvent.class);
        assertSame(player, e.getPlayer());
        assertEquals("A1", e.getArena().getName());
        assertEquals("Red", e.getTeam().orElseThrow().getName());
        assertTrue(e.getPreviousTeam().isEmpty());
        assertEquals(List.of(player, mate), e.getMovedPlayers());
    }

    @Test
    void teamPickClearedHasNoTeam() {
        assertTrue(ApiEvents.teamPick(arena, player, null, team, List.of(player)));
        TeamPickEvent e = captured(TeamPickEvent.class);
        assertTrue(e.getTeam().isEmpty());
        assertEquals("Red", e.getPreviousTeam().orElseThrow().getName());
    }

    @Test
    void cancelledTeamPickIsReported() {
        cancelEverything();
        assertFalse(ApiEvents.teamPick(arena, player, team, null, List.of(player)));
    }

    @Test
    void mapChosenCarriesGroupAndChosenArena() {
        IArena chosen = mock(IArena.class);
        when(chosen.getArenaName()).thenReturn("B2");
        ArenaGroup group = new ArenaGroup("solo", null);
        group.add("A1");
        group.add("B2");
        ApiEvents.mapChosen(arena, group, chosen);
        MapChosenEvent e = captured(MapChosenEvent.class);
        assertEquals("A1", e.getArena().getName());
        assertEquals("B2", e.getChosenArena().getName());
        assertEquals("solo", e.getGroup().getName());
        assertEquals(List.of("A1", "B2"), e.getGroup().getArenaNames());
    }

    @Test
    void stateChangeMapsBothStates() {
        ApiEvents.stateChange(arena, GameStatus.waiting, GameStatus.starting);
        ArenaStateChangeEvent e = captured(ArenaStateChangeEvent.class);
        assertEquals(ArenaState.WAITING, e.getPrevious());
        assertEquals(ArenaState.STARTING, e.getNext());
    }

    @Test
    void shopPurchaseReturnsThePriceAListenerSet() {
        doAnswer(inv -> {
            if (inv.getArgument(0) instanceof ShopPurchaseEvent e) e.setPrice(1);
            return null;
        }).when(pm).callEvent(any(Event.class));
        assertEquals(1, ApiEvents.shopPurchase(arena, player, "Wool", ShopPurchaseEvent.Kind.ITEM, "IRON", 4, team));
    }

    @Test
    void shopPurchaseCarriesTheTeam() {
        ApiEvents.shopPurchase(arena, player, "Wool", ShopPurchaseEvent.Kind.ITEM, "IRON", 4, team);
        assertEquals("Red", captured(ShopPurchaseEvent.class).getTeam().orElseThrow().getName());
    }

    @Test
    void negativePricesAreRefused() {
        ShopPurchaseEvent e = new ShopPurchaseEvent(null, player, "Wool", ShopPurchaseEvent.Kind.ITEM, "IRON", 4);
        assertThrows(IllegalArgumentException.class, () -> e.setPrice(-1));
        assertTrue(e.getTeam().isEmpty());
    }

    @Test
    void trapTriggerAndSpectateCanBeCancelled() {
        assertTrue(ApiEvents.trapTrigger(arena, team, player, "ALARMTRAP"));
        assertTrue(ApiEvents.spectate(arena, player, PlayerSpectateEvent.Reason.JOIN_AS_SPECTATOR));
        cancelEverything();
        assertFalse(ApiEvents.trapTrigger(arena, team, player, "ALARMTRAP"));
        assertFalse(ApiEvents.spectate(arena, player, PlayerSpectateEvent.Reason.JOIN_AS_SPECTATOR));
    }

    @Test
    void trapTriggerCarriesTheTrapAndTeam() {
        ApiEvents.trapTrigger(arena, team, player, "BLINDTRAP");
        TrapTriggerEvent e = captured(TrapTriggerEvent.class);
        assertEquals("BLINDTRAP", e.getTrap());
        assertEquals("Red", e.getTeam().getName());
        assertSame(player, e.getEnemy());
    }

    @Test
    void respawnCarriesPlayerAndTeam() {
        ApiEvents.respawn(arena, player, team);
        PlayerRespawnArenaEvent e = captured(PlayerRespawnArenaEvent.class);
        assertSame(player, e.getPlayer());
        assertEquals("Red", e.getTeam().getName());
    }

    @Test
    void partyChangeShowsTheLiveParty() {
        UUID leader = UUID.randomUUID();
        Party party = new Party(leader);
        ApiEvents.partyChange(null, party, leader, PartyChangeEvent.Change.CREATED);
        PartyChangeEvent e = captured(PartyChangeEvent.class);
        assertEquals(leader, e.getParty().getLeader());
        assertTrue(e.getParty().contains(leader));
        assertEquals(1, e.getParty().size());
        assertEquals(PartyChangeEvent.Change.CREATED, e.getChange());
    }

    @Test
    void eventsAreSkippedWithoutAServer() {
        bukkit.when(Bukkit::getPluginManager).thenThrow(new NullPointerException());
        assertEquals(4, ApiEvents.shopPurchase(arena, player, "Wool", ShopPurchaseEvent.Kind.ITEM, "IRON", 4, null));
    }

    @Test
    void shopItemStackCanBeReplaced() {
        ItemStack oak = mock(ItemStack.class);
        ItemStack mangrove = mock(ItemStack.class);
        when(mangrove.getType()).thenReturn(Material.STONE);
        doAnswer(inv -> {
            if (inv.getArgument(0) instanceof ShopItemStackEvent e) {
                assertEquals("Planks", e.getItemName());
                assertEquals(ShopItemStackEvent.Use.ICON, e.getUse());
                assertTrue(e.getArena().isEmpty());
                e.setItem(mangrove);
            }
            return null;
        }).when(pm).callEvent(any(Event.class));
        assertSame(mangrove, ApiEvents.shopItemStack(player, "Planks", ShopItemStackEvent.Use.ICON, oak));
    }

    @Test
    void shopItemStackRefusesAir() {
        ShopItemStackEvent e = new ShopItemStackEvent(
                player, "Planks", ShopItemStackEvent.Use.GIVEN, mock(ItemStack.class), null, null);
        ItemStack air = mock(ItemStack.class);
        when(air.getType()).thenReturn(Material.AIR);
        assertThrows(IllegalArgumentException.class, () -> e.setItem(air));
        assertThrows(IllegalArgumentException.class, () -> e.setItem(null));
    }

    @Test
    void nametagUpdateIsFiredOnceAndListenersCanChangeIt() {
        Player viewer = mock(Player.class);
        doAnswer(inv -> {
            if (inv.getArgument(0) instanceof NametagUpdateEvent e) {
                e.setPrefix(Component.text("P"));
                e.setVisibility(NametagVisibility.NEVER);
            }
            return null;
        }).when(pm).callEvent(any(Event.class));
        NametagUpdateEvent e = ApiEvents.nametagUpdate(viewer, player, arena, Component.empty(),
                Component.text("S"), NametagVisibility.ALWAYS);
        verify(pm, times(1)).callEvent(any(Event.class));
        assertSame(viewer, e.getViewer());
        assertSame(player, e.getTarget());
        assertEquals("A1", e.getArena().orElseThrow().getName());
        assertEquals(Component.text("P"), e.getPrefix());
        assertEquals(Component.text("S"), e.getSuffix());
        assertEquals(NametagVisibility.NEVER, e.getVisibility());
        assertFalse(e.isCancelled());
    }

    @Test
    void nametagUpdateCancellationIsReported() {
        cancelEverything();
        assertTrue(ApiEvents.nametagUpdate(player, player, null, null, null, null).isCancelled());
    }

    @Test
    void chatFormatReturnsTheFormatOrNullWhenCancelled() {
        Player reader = mock(Player.class);
        Component line = Component.text("line");
        assertEquals(line, ApiEvents.chatFormat(arena, player, reader, team, true, line));
        ChatFormatEvent e = captured(ChatFormatEvent.class);
        assertSame(player, e.getSender());
        assertSame(reader, e.getReader());
        assertTrue(e.isTeamChat());
        assertEquals("Red", e.getTeam().getName());
        cancelEverything();
        assertNull(ApiEvents.chatFormat(null, player, reader, null, false, line));
    }

    @Test
    void chatFormatListenerReplacesTheLine() {
        doAnswer(inv -> {
            if (inv.getArgument(0) instanceof ChatFormatEvent e) e.setFormat(Component.text("new"));
            return null;
        }).when(pm).callEvent(any(Event.class));
        assertEquals(Component.text("new"),
                ApiEvents.chatFormat(null, player, null, null, false, Component.text("old")));
    }

    @Test
    void tablistSortReturnsTheListenersKey() {
        assertEquals("k", ApiEvents.tablistSort(player, player, arena, "k"));
        TablistSortEvent e = captured(TablistSortEvent.class);
        assertEquals("k", e.getRankKey());
        doAnswer(inv -> {
            if (inv.getArgument(0) instanceof TablistSortEvent t) t.setRankKey("0first");
            return null;
        }).when(pm).callEvent(any(Event.class));
        assertEquals("0first", ApiEvents.tablistSort(player, player, null, "k"));
    }

    @Test
    void tablistUpdateKeepsComponentsAndHonoursCancellation() {
        Component head = Component.text("h", NamedTextColor.RED);
        Component[] result = ApiEvents.tablistUpdate(player, arena, "L", head, Component.empty(), null);
        assertEquals(head, result[0]);
        assertEquals(Component.empty(), result[1]);
        assertNull(result[2]);
        cancelEverything();
        assertNull(ApiEvents.tablistUpdate(player, arena, "L", head, head, head));
    }

    @Test
    void scoreboardAndBossBarUpdatesReturnNullWhenCancelled() {
        Component c = Component.text("x");
        ScoreboardUpdateEvent board = ApiEvents.scoreboardUpdate(player, arena, "S", c, List.of(c), Arrays.asList((Component) null));
        assertEquals(c, board.getTitleComponent());
        assertEquals(List.of(c), board.getLineComponents());
        BossBarUpdateEvent bar = ApiEvents.bossBarUpdate(arena, "B", player, c, BarColor.RED, BarStyle.SOLID);
        assertSame(player, bar.getViewer());
        assertEquals(c, bar.getTextComponent());
        cancelEverything();
        assertNull(ApiEvents.scoreboardUpdate(player, arena, "S", c, List.of(c), null));
        assertNull(ApiEvents.bossBarUpdate(arena, "B", null, c, BarColor.RED, BarStyle.SOLID));
    }

    @Test
    void arenaChatCarriesTheStyledComponent() {
        Component styled = Component.text("gg", NamedTextColor.GREEN);
        ApiEvents.arenaChat(arena, player, "gg", styled, false, null);
        assertEquals(styled, captured(ArenaChatEvent.class).getMessageComponent());
    }

    @Test
    void gameStartingCarriesStageAndForcedAndReportsAVeto() {
        assertFalse(ApiEvents.gameStarting(arena, true, GameStartingEvent.Stage.COUNTDOWN));
        GameStartingEvent e = captured(GameStartingEvent.class);
        assertTrue(e.isForced());
        assertEquals(GameStartingEvent.Stage.COUNTDOWN, e.getStage());
        assertEquals("A1", e.getArena().getName());

        cancelEverything();
        assertTrue(ApiEvents.gameStarting(arena, false, GameStartingEvent.Stage.START));
    }

    @Test
    void countdownCarriesTheSecondsLeftAndCannotBeCancelled() {
        ApiEvents.countdown(arena, 7);
        ArenaCountdownEvent e = captured(ArenaCountdownEvent.class);
        assertEquals(7, e.getSecondsLeft());
        assertFalse(e instanceof Cancellable);
    }

    @Test
    void onlyAJoinAsSpectatorCanBeCancelled() {
        cancelEverything();
        assertFalse(ApiEvents.spectate(arena, player, PlayerSpectateEvent.Reason.JOIN_AS_SPECTATOR));
        for (PlayerSpectateEvent.Reason reason : PlayerSpectateEvent.Reason.values()) {
            if (reason == PlayerSpectateEvent.Reason.JOIN_AS_SPECTATOR) continue;
            assertTrue(ApiEvents.spectate(arena, player, reason), reason.name());
        }
    }

    @Test
    void spectateCarriesTheReason() {
        ApiEvents.spectate(arena, player, PlayerSpectateEvent.Reason.FINAL_DEATH);
        PlayerSpectateEvent e = captured(PlayerSpectateEvent.class);
        assertEquals(PlayerSpectateEvent.Reason.FINAL_DEATH, e.getReason());
        assertSame(player, e.getPlayer());
        e.setCancelled(true);
        assertFalse(e.isCancelled());
    }

    @Test
    void aCancelledJoinShowsTheAddonsMessageInsteadOfTheGenericRefusal() {
        Player named = mock(Player.class);
        when(named.getUniqueId()).thenReturn(UUID.randomUUID());
        Component message = Component.text("You are banned from queues");
        doAnswer(inv -> {
            PlayerJoinArenaEvent e = inv.getArgument(0);
            e.setCancelled(true);
            e.setCancelMessage(message);
            return null;
        }).when(pm).callEvent(any(Event.class));

        assertFalse(ApiEvents.playerJoin(arena, named, false));

        verify(named).sendMessage(message);
        assertTrue(JoinRefusal.take(named));
        assertFalse(JoinRefusal.take(named));
    }

    @Test
    void aCancelledJoinWithoutAMessageKeepsTheGenericRefusal() {
        Player named = mock(Player.class);
        when(named.getUniqueId()).thenReturn(UUID.randomUUID());
        cancelEverything();

        assertFalse(ApiEvents.playerJoin(arena, named, true));

        verify(named, never()).sendMessage(any(Component.class));
        assertFalse(JoinRefusal.take(named));
    }

    @Test
    void theJoinMessageOnlyCountsWhenCancelled() {
        PlayerJoinArenaEvent e = new PlayerJoinArenaEvent(mock(ArenaView.class), player, false);
        assertNull(e.getCancelMessage());
        e.setCancelMessage(Component.text("x"));
        assertEquals(Component.text("x"), e.getCancelMessage());
        e.setCancelMessage(null);
        assertNull(e.getCancelMessage());
    }
}
