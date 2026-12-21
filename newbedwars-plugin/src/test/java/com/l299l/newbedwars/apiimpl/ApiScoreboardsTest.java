package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.display.PlayerBoards;
import com.l299l.newbedwars.placeholder.PapiText;
import com.l299l.newbedwars.placeholder.registry.RegistryDefaults;
import com.l299l.newbedwars.scoreboard.ScoreboardManager;
import com.l299l.newbedwars.scoreboard.SidebarLines;
import com.l299l.newbedwars.scoreboard.SidebarRow;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.utils.TeamColorId;
import com.l299l.newbedwars.NewBedwars;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import com.l299l.newbedwars.api.events.ScoreboardUpdateEvent;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.api.text.PlaceholderScope;
import com.l299l.newbedwars.apiimpl.adapter.ApiRegistrations;
import com.l299l.newbedwars.placeholder.registry.PlaceholderRegistry;
import com.l299l.newbedwars.scoreboard.NScoreboard;
import com.l299l.newbedwars.scoreboard.ScoreboardOverrides;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.*;

class ApiScoreboardsTest {
    private static final String YAML = """
            Scoreboards:
              Waiting:
                Enabled: true
                Title: "&6Wait"
                Lines:
                  - "Map /map/"
                  - ""
                  - "/tag/"
              Playing:
                Enabled: true
                Title: "&cPlay"
                Lines:
                  - "Go"
              Hex:
                Enabled: true
                Title: "&#0ED6AAHex"
                Lines:
                  - "&#0ED6AAEvent"
                  - "Map /map/"
              Teams:
                Enabled: true
                Title: "T"
                Lines:
                  - "/teams/: /bed/ /yourteam/"
              Right:
                Enabled: true
                Title: "R"
                Lines:
                  - "Kills{right}&e/player.stats.kills/"
                  - "?Party %party_name%"
                  - "?Shown /map/"
              Numbers:
                Enabled: true
                HideNumbers: false
                Title: "N"
                Lines:
                  - "x"
              Disabled:
                Enabled: false
                Title: "x"
                Lines: []
            """;

    private MockedStatic<Bukkit> bukkit;
    private MockedStatic<ArenaRegistry> registry;
    private final List<Consumer<ScoreboardUpdateEvent>> listeners = new ArrayList<>();
    private int events;
    private String savedName;
    private ScoreboardManager manager;
    private ApiScoreboards api;
    private ApiRegistrations registrations;
    private Plugin addon;
    private Plugin other;
    private Player player;
    private World world;
    private IArena arena;
    private Scoreboard board;
    private Objective objective;
    private Score score;
    private final Map<String, Score> scores = new HashMap<>();
    private Scoreboard mainBoard;
    private String mapName = "castle";

    @BeforeEach
    void setUp() {
        RegistryDefaults.install();
        addon = mock(Plugin.class);
        when(addon.getName()).thenReturn("Addon");
        other = mock(Plugin.class);
        when(other.getName()).thenReturn("Other");
        savedName = Properties.ServerName;
        Properties.ServerName = "S";
        PlaceholderRegistry.get().unregisterAll(addon);
        ScoreboardOverrides.clearAll();
        bukkit = mockStatic(Bukkit.class);
        registry = mockStatic(ArenaRegistry.class);
        PluginManager pm = mock(PluginManager.class);
        bukkit.when(Bukkit::getPluginManager).thenReturn(pm);
        BukkitScheduler scheduler = mock(BukkitScheduler.class);
        when(scheduler.runTaskTimer(any(), any(Runnable.class), anyLong(), anyLong())).thenReturn(mock(BukkitTask.class));
        bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
        doAnswer(inv -> {
            events++;
            Event e = inv.getArgument(0);
            if (e instanceof ScoreboardUpdateEvent s) listeners.forEach(l -> l.accept(s));
            return null;
        }).when(pm).callEvent(any(Event.class));
        board = mock(Scoreboard.class);
        objective = mock(Objective.class);
        score = mock(Score.class);
        when(board.registerNewObjective(anyString(), nullable(Criteria.class), any(Component.class))).thenReturn(objective);
        when(objective.getScore(anyString())).thenAnswer(inv -> scores.computeIfAbsent(inv.getArgument(0), k -> mock(Score.class)));
        mainBoard = mock(Scoreboard.class);
        org.bukkit.scoreboard.ScoreboardManager sm = mock(org.bukkit.scoreboard.ScoreboardManager.class);
        when(sm.getNewScoreboard()).thenReturn(board);
        when(sm.getMainScoreboard()).thenReturn(mainBoard);
        bukkit.when(Bukkit::getScoreboardManager).thenReturn(sm);

        NewBedwars plugin = mock(NewBedwars.class);
        NewBedwars.plugin = plugin;
        Messages messages = mock(Messages.class);
        when(messages.getMsg(any(Player.class), anyString())).thenReturn("m");
        when(messages.rawText(any(), any(), anyString())).thenReturn("m");
        when(plugin.getMessages()).thenReturn(messages);
        manager = new ScoreboardManager(YamlConfiguration.loadConfiguration(new StringReader(YAML)));
        when(plugin.getLogger()).thenReturn(Logger.getLogger("test"));
        manager.loadScoreboards();
        when(plugin.getScoreboardManager()).thenReturn(manager);
        registrations = new ApiRegistrations();
        api = new ApiScoreboards(registrations);

        UUID id = UUID.randomUUID();
        player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(id);
        when(player.getName()).thenReturn("Steve");
        when(player.getScoreboard()).thenReturn(mainBoard);
        when(player.isOnline()).thenReturn(true);
        world = mock(World.class);
        when(player.getWorld()).thenReturn(world);
        arena = mock(IArena.class);
        when(arena.getArenaName()).thenAnswer(i -> mapName);
        when(arena.getPlayers()).thenReturn(Set.of(id));
        when(arena.getSpectators()).thenReturn(new ArrayList<>());
        when(arena.status()).thenReturn(GameStatus.waiting);
        when(arena.getNextGamePhase()).thenReturn("");
        when(arena.getCurrentGamePhase()).thenReturn("");
        registry.when(() -> ArenaRegistry.byWorld(world)).thenReturn(arena);
    }

    @AfterEach
    void tearDown() {
        PlaceholderRegistry.get().unregisterAll(addon);
        ScoreboardOverrides.clearAll();
        PlayerBoards.clear();
        Properties.ServerName = savedName;
        NewBedwars.plugin = null;
        registry.close();
        bukkit.close();
    }

    private NScoreboard create(String template) {
        return manager.createPlayerScoreboard(template, arena, player);
    }

    @Test
    void serviceListsAndReportsEnabled() {
        assertEquals(List.of("Disabled", "Hex", "Numbers", "Playing", "Right", "Teams", "Waiting"), api.getScoreboards());
        assertTrue(api.isEnabled("Waiting"));
        assertFalse(api.isEnabled("Disabled"));
        assertFalse(api.isEnabled("Nope"));
        assertFalse(api.isEnabled(null));
    }

    @Test
    void unknownIdIsRejectedAndCaseIsIgnored() {
        assertThrows(IllegalArgumentException.class, () -> api.setPlayerScoreboard(addon, player, "Nope"));
        assertThrows(IllegalArgumentException.class, () -> api.setPlayerScoreboard(addon, player, null));
        assertThrows(IllegalArgumentException.class, () -> api.setPlayerScoreboard(addon, null, "Waiting"));
        api.setPlayerScoreboard(addon, player, "playing");
        assertEquals("Playing", manager.effectiveTemplate("Waiting", arena, player));
        verify(arena).refreshScoreboard(player);
    }

    @Test
    void overrideBeatsTheArenaTemplateUntilCleared() {
        assertEquals("Waiting", manager.effectiveTemplate("Waiting", arena, player));
        api.setPlayerScoreboard(addon, player, "Playing");
        assertEquals("Playing", manager.effectiveTemplate("Waiting", arena, player));
        assertEquals("Playing", manager.effectiveTemplate("Ending", arena, player));
        api.clearPlayerScoreboard(addon, player);
        assertEquals("Waiting", manager.effectiveTemplate("Waiting", arena, player));
        verify(arena, times(2)).refreshScoreboard(player);
    }

    @Test
    void overrideClearsWhenArenaChangesOrPlayerQuits() {
        api.setPlayerScoreboard(addon, player, "Playing");
        IArena other = mock(IArena.class);
        when(other.getArenaName()).thenReturn("other");
        assertEquals("Waiting", manager.effectiveTemplate("Waiting", other, player));
        assertEquals("Waiting", manager.effectiveTemplate("Waiting", arena, player));

        api.setPlayerScoreboard(addon, player, "Playing");
        api.hide(addon, player);
        ScoreboardOverrides.forget(player);
        assertEquals("Waiting", manager.effectiveTemplate("Waiting", arena, player));
    }

    @Test
    void overridesAreOwnedAndLastWriterWins() {
        api.setPlayerScoreboard(addon, player, "Playing");
        api.setPlayerScoreboard(other, player, "Right");
        assertEquals("Right", manager.effectiveTemplate("Waiting", arena, player));
        api.clearPlayerScoreboard(addon, player);
        assertEquals("Right", manager.effectiveTemplate("Waiting", arena, player));
        api.clearPlayerScoreboard(other, player);
        assertEquals("Waiting", manager.effectiveTemplate("Waiting", arena, player));
    }

    @Test
    void clearByANonOwnerDoesNothingAndDoesNotRefresh() {
        api.setPlayerScoreboard(addon, player, "Playing");
        verify(arena, times(1)).refreshScoreboard(player);
        api.clearPlayerScoreboard(other, player);
        assertEquals("Playing", manager.effectiveTemplate("Waiting", arena, player));
        verify(arena, times(1)).refreshScoreboard(player);
    }

    @Test
    void hideIsKeptWhileAnotherOwnerStillHides() {
        api.hide(addon, player);
        api.hide(other, player);
        api.show(addon, player);
        assertNull(manager.effectiveTemplate("Waiting", arena, player));
        api.show(other, player);
        assertEquals("Waiting", manager.effectiveTemplate("Waiting", arena, player));
    }

    @Test
    void ownerIsRequired() {
        assertThrows(IllegalArgumentException.class, () -> api.setPlayerScoreboard(null, player, "Playing"));
        assertThrows(IllegalArgumentException.class, () -> api.clearPlayerScoreboard(null, player));
        assertThrows(IllegalArgumentException.class, () -> api.hide(null, player));
        assertThrows(IllegalArgumentException.class, () -> api.show(null, player));
    }

    @Test
    void disablingTheOwnerReleasesItsOverridesAndRefreshes() {
        UUID id = player.getUniqueId();
        bukkit.when(() -> Bukkit.getPlayer(id)).thenReturn(player);
        api.setPlayerScoreboard(addon, player, "Playing");
        api.hide(addon, player);
        api.setPlayerScoreboard(other, player, "Right");
        registrations.releaseAll(addon);
        assertEquals("Right", manager.effectiveTemplate("Waiting", arena, player));
        verify(arena, times(4)).refreshScoreboard(player);
        registrations.releaseAll(other);
        assertEquals("Waiting", manager.effectiveTemplate("Waiting", arena, player));
        api.setPlayerScoreboard(addon, player, "Playing");
        assertEquals("Playing", manager.effectiveTemplate("Waiting", arena, player));
    }

    @Test
    void hideAndShow() {
        api.hide(addon, player);
        assertNull(manager.effectiveTemplate("Waiting", arena, player));
        api.show(addon, player);
        assertEquals("Waiting", manager.effectiveTemplate("Waiting", arena, player));
        verify(arena, times(2)).refreshScoreboard(player);
        api.show(addon, player);
        verify(arena, times(2)).refreshScoreboard(player);
    }

    @Test
    void currentScoreboardComesFromTheArenaAndIsNullOutside() {
        when(arena.getCurrentScoreboardId(player)).thenReturn("Waiting");
        assertEquals("Waiting", api.getCurrentScoreboard(player));
        registry.when(() -> ArenaRegistry.byWorld(world)).thenReturn(null);
        assertNull(api.getCurrentScoreboard(player));
        assertNull(api.getCurrentScoreboard(null));
        api.refresh(player);
        verify(arena, never()).refreshScoreboard(player);
    }

    private Score row(int index) {
        return scores.get(SidebarLines.entry(index));
    }

    @Test
    void creationRendersAndFiresOneEvent() {
        new ApiText(registrations, new ApiMessages()).registerPlaceholder(addon, "tag", PlaceholderScope.SERVER, (v, a, t) -> "TAG");
        List<ScoreboardUpdateEvent> seen = new ArrayList<>();
        listeners.add(seen::add);
        NScoreboard sb = create("Waiting");
        assertNotNull(sb);
        assertEquals(1, events);
        ScoreboardUpdateEvent e = seen.get(0);
        assertEquals("Waiting", e.getScoreboard());
        assertSame(player, e.getPlayer());
        assertEquals("castle", e.getArena().orElseThrow().getName());
        assertEquals("§6Wait", e.getTitle());
        assertEquals(List.of("Map castle", "", "TAG"), e.getLines());
        verify(row(0)).customName(Component.text("Map castle"));
        verify(player).setScoreboard(board);
        verify(objective).numberFormat(any(NumberFormat.class));
    }

    @Test
    void killRestoresThePreviousBoardNotTheMainOne() {
        Scoreboard other = mock(Scoreboard.class);
        when(player.getScoreboard()).thenReturn(other);
        NScoreboard sb = create("Waiting");
        when(player.getScoreboard()).thenReturn(board);
        sb.kill();
        verify(player).setScoreboard(other);
        verify(player, never()).setScoreboard(mainBoard);
        verify(objective).unregister();
    }

    @Test
    void killLeavesABoardAnotherPluginSetAlone() {
        NScoreboard sb = create("Waiting");
        when(player.getScoreboard()).thenReturn(mock(Scoreboard.class));
        sb.kill();
        verify(player, times(1)).setScoreboard(any(Scoreboard.class));
    }

    @Test
    void unchangedContentFiresNoEventAndNoResend() {
        NScoreboard sb = create("Waiting");
        for (int i = 0; i < 10; i++) sb.update();
        assertEquals(1, events);
        verify(row(0), times(1)).customName(any(Component.class));
        mapName = "keep";
        sb.update();
        assertEquals(2, events);
        verify(row(0)).customName(Component.text("Map keep"));
        verify(row(1), times(1)).customName(any(Component.class));
    }

    @Test
    void listenerChangesTitleAndLinesWithoutResendLoop() {
        listeners.add(e -> {
            e.setTitle("custom");
            e.setLines(List.of("A", "A", "B"));
        });
        NScoreboard sb = create("Waiting");
        for (int i = 0; i < 5; i++) sb.update();
        assertEquals(1, events);
        verify(objective).displayName(Component.text("custom"));
        verify(row(0), times(1)).customName(Component.text("A"));
        verify(row(1), times(1)).customName(Component.text("A"));
        verify(row(2), times(1)).customName(Component.text("B"));
        verify(row(0), times(1)).setScore(3);
    }

    @Test
    void cancelledEventSendsNothingUntilChangeOrRefresh() {
        listeners.add(e -> e.setCancelled(true));
        NScoreboard sb = create("Waiting");
        sb.update();
        sb.update();
        assertEquals(1, events);
        assertTrue(scores.isEmpty());
        listeners.clear();
        sb.refresh();
        assertEquals(2, events);
        verify(row(0)).customName(Component.text("Map castle"));
    }

    @Test
    void disabledScoreboardIsNotCreated() {
        assertNull(create("Disabled"));
        assertNull(create("Nope"));
        assertEquals(0, events);
    }

    @Test
    void eventValidatesLines() {
        ScoreboardUpdateEvent e = new ScoreboardUpdateEvent(player, null, "x", "t", List.of("a"));
        assertTrue(e.getArena().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> e.setLines(null));
        List<String> withNull = new ArrayList<>();
        withNull.add(null);
        assertThrows(IllegalArgumentException.class, () -> e.setLines(withNull));
        assertThrows(IllegalArgumentException.class, () -> e.setLines(Collections.nCopies(16, "x")));
        e.setLines(Collections.nCopies(15, "x"));
        assertEquals(15, e.getLines().size());
        e.getLines().clear();
        assertEquals(15, e.getLines().size());
        e.setTitle((String) null);
        assertEquals("", e.getTitle());
        List<String> source = new ArrayList<>(List.of("a"));
        ScoreboardUpdateEvent copy = new ScoreboardUpdateEvent(player, null, "x", "t", source);
        source.add("b");
        assertEquals(List.of("a"), copy.getLines());
    }

    @Test
    void hexLineKeepsItsColourInTheComponent() {
        List<ScoreboardUpdateEvent> seen = new ArrayList<>();
        listeners.add(seen::add);
        create("Hex");
        assertEquals("§x§0§e§d§6§a§aHex", seen.get(0).getTitle());
        assertEquals(List.of("§x§0§e§d§6§a§aEvent", "Map castle"), seen.get(0).getLines());
        verify(row(0)).customName(Component.text("Event").color(TextColor.fromHexString("#0ED6AA")));
        verify(board, never()).registerNewTeam(anyString());
    }

    @Test
    void titleChangeIsResolvedEachUpdate() {
        NScoreboard sb = create("Hex");
        mapName = "x";
        sb.update();
        verify(objective, atLeastOnce()).displayName(any(Component.class));
    }


    private List<String> legacy(List<SidebarRow> rows) {
        List<String> out = new ArrayList<>();
        for (SidebarRow row : rows) {
            out.add(TextOut.legacy(row.left())
                    + (row.right() == null ? "" : "|" + TextOut.legacy(row.right())));
        }
        return out;
    }

    @Test
    void defaultTeamSymbolsAndLayoutAreUnchanged() {
        Messages messages = NewBedwars.plugin.getMessages();
        when(messages.rawText(any(), any(), anyString())).thenAnswer(inv -> switch ((String) inv.getArgument(2)) {
            case "ScoreboardTeamFormat" -> "/color//initial/ &f/name/";
            case "ScoreboardBedAlive" -> "&a✔";
            case "ScoreboardTeamOut" -> "&c✗";
            case "ScoreboardBedGone" -> "&e/count/";
            case "ScoreboardYouFormat" -> "&7/you/";
            case "ScoreboardYou" -> "YOU";
            default -> "m";
        });
        Team alive = mock(Team.class);
        Team gone = mock(Team.class);
        when(alive.getDisplayName()).thenReturn("Red");
        when(alive.getColor()).thenReturn(TeamColorId.RED);
        when(alive.isBedDestroyed()).thenReturn(false);
        when(gone.getDisplayName()).thenReturn("Blue");
        when(gone.getColor()).thenReturn(TeamColorId.BLUE);
        when(gone.isBedDestroyed()).thenReturn(true);
        when(gone.getPlayers()).thenReturn(new ArrayList<>(List.of(mock(Player.class), mock(Player.class))));
        LinkedHashMap<String, Team> teams = new LinkedHashMap<>();
        teams.put("red", alive);
        teams.put("blue", gone);
        when(arena.getTeams()).thenReturn(teams);
        when(arena.getTeam("red")).thenReturn(alive);
        when(arena.getTeam("blue")).thenReturn(gone);
        when(arena.getTeam(player)).thenReturn(alive);
        assertEquals(List.of("§cR §fRed§r: §a✔§r §7YOU", "§9B §fBlue§r: §e2§r "), legacy(manager.render("Teams", arena, player)));
    }

    @Test
    void teamsLineWithoutAnArenaRendersNothingInsteadOfFailing() {
        assertEquals(List.of(), manager.render("Teams", null, player));
    }

    @Test
    void optionalLineAppearsWhenItsPlaceholderHasAValue() {
        PapiText.use((p, text) -> text.replace("%party_name%", "Gold"));
        try {
            assertEquals(List.of("Kills|§e0", "Party Gold", "Shown castle"), legacy(manager.render("Right", arena, player)));
        } finally {
            PapiText.disable();
        }
    }

    @Test
    void optionalLineIsHiddenWhenAPlaceholderResolvesEmpty() {
        PapiText.use((p, text) -> text.replace("%party_name%", ""));
        try {
            assertEquals(List.of("Kills|§e0", "Shown castle"), legacy(manager.render("Right", arena, player)));
        } finally {
            PapiText.disable();
        }
    }

    @Test
    void optionalLineIsHiddenWhenAPlaceholderIsNotRecognised() {
        PapiText.use((p, text) -> text);
        try {
            assertEquals(List.of("Kills|§e0", "Shown castle"), legacy(manager.render("Right", arena, player)));
        } finally {
            PapiText.disable();
        }
    }

    @Test
    void numbersAreHiddenByDefaultAndShownWhenAsked() {
        create("Waiting");
        verify(objective).numberFormat(any(NumberFormat.class));
        PlayerBoards.clear();
        Objective second = mock(Objective.class);
        when(second.getScore(anyString())).thenReturn(mock(Score.class));
        when(board.registerNewObjective(anyString(), nullable(Criteria.class), any(Component.class))).thenReturn(second);
        create("Numbers");
        verify(second).numberFormat(null);
    }

    @Test
    void rightPartIsAppliedAsFixedFormatOnTheScore() {
        create("Right");
        verify(row(0)).numberFormat(any(NumberFormat.class));
    }

    @Test
    void perModeBoardBeatsTheDefaultAndTheApiOverrideBeatsBoth() {
        assertEquals("WaitingScoreboard", manager.templateFor("WaitingScoreboard", arena));
        when(arena.getScoreboardIds()).thenReturn(Map.of("Waiting", "playing", "Ending", "Nope"));
        assertEquals("Playing", manager.templateFor("WaitingScoreboard", arena));
        assertEquals("EndingScoreboard", manager.templateFor("EndingScoreboard", arena));
        assertEquals("InGameScoreboard", manager.templateFor("InGameScoreboard", arena));
        assertEquals("Hex", manager.effectiveTemplate("Hex", arena, player));
        api.setPlayerScoreboard(addon, player, "Right");
        assertEquals("Right", manager.effectiveTemplate(manager.templateFor("WaitingScoreboard", arena), arena, player));
    }

    @Test
    void lobbyBoardIsCreatedWithoutAnArenaAndRemovedAgain() {
        manager.syncLobby(player, "Waiting");
        verify(player).setScoreboard(board);
        manager.syncLobby(player, "Waiting");
        verify(player, times(1)).setScoreboard(board);
        when(player.getScoreboard()).thenReturn(board);
        manager.syncLobby(player, null);
        verify(player).setScoreboard(mainBoard);
        verify(objective).unregister();
    }
}
