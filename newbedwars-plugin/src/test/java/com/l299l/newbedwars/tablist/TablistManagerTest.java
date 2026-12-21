package com.l299l.newbedwars.tablist;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.display.NametagVisibility;
import com.l299l.newbedwars.api.events.NametagUpdateEvent;
import com.l299l.newbedwars.api.events.TablistUpdateEvent;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.display.AddonDisplay;
import com.l299l.newbedwars.display.HealthBoards;
import com.l299l.newbedwars.display.PlayerBoards;
import com.l299l.newbedwars.display.TeamStyles;
import com.l299l.newbedwars.placeholder.registry.RegistryDefaults;
import com.l299l.newbedwars.testsupport.TabText;
import com.l299l.newbedwars.text.animation.Animation;
import com.l299l.newbedwars.text.animation.Animations;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import com.l299l.newbedwars.text.TextOut;
import org.bukkit.Bukkit;
import com.l299l.newbedwars.utils.TeamColorId;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.ScoreboardManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TablistManagerTest {
    private static final String YAML = """
            Lobby:
              Enabled: true
              Header: ["lobby head"]
              PlayerFormat: "&7{player}"
            Layouts:
              Default:
                Waiting:
                  Header: ["W {arena} {players}/{maxPlayers}"]
                  Footer: ["wf"]
                  PlayerFormat: "{teamColor}{player}"
                  Nametag:
                    Prefix: "{teamColor}[{teamShort}] "
                    Suffix: "!"
                    Visibility: TEAM
                Playing:
                  Header: ["P {phase}"]
                  PlayerFormat: "{teamColor}[{teamShort}] {player}"
                Spectator:
                  PlayerFormat: "&7{player}"
              Other:
                Playing:
                  Header: ["other"]
            """;

    private boolean savedEnabled;
    private String savedDefault;
    private final List<String> warnings = new ArrayList<>();
    private TablistManager manager;
    private Player player;
    private World world;
    private IArena arena;
    private Team team;
    private MockedStatic<Bukkit> bukkit;
    private Scoreboard board;
    private Scoreboard mainBoard;
    private final Map<String, org.bukkit.scoreboard.Team> boardTeams = new LinkedHashMap<>();

    @BeforeEach
    void setUp() {
        RegistryDefaults.install();
        savedEnabled = Properties.TablistEnabled;
        savedDefault = Properties.DefaultTablist;
        Properties.TablistEnabled = true;
        Properties.DefaultTablist = "Default";
        NewBedwars.plugin = mock(NewBedwars.class);
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                warnings.add(record.getMessage());
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });
        manager = new TablistManager(TablistConfig.parse(YamlConfiguration.loadConfiguration(new StringReader(YAML)), log), log);
        player = mock(Player.class);
        UUID id = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(id);
        when(player.getName()).thenReturn("Steve");
        world = mock(World.class);
        when(player.getWorld()).thenReturn(world);
        arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn("castle");
        when(arena.getActivePlayerCount()).thenReturn(3);
        when(arena.getMaxPlayers()).thenReturn(8);
        when(arena.getNextGamePhase()).thenReturn("Diamond II");
        when(arena.getPlayers()).thenReturn(Set.of(id));
        when(arena.getSpectators()).thenReturn(new ArrayList<>());
        when(arena.status()).thenReturn(GameStatus.waiting);
        team = mock(Team.class);
        when(team.getColor()).thenReturn(TeamColorId.RED);
        when(team.getDisplayName()).thenReturn("Red");
        when(arena.getTeam(player)).thenReturn(team);
        when(arena.getPlayer(id)).thenReturn(mock(GamePlayer.class));
        bukkit = mockStatic(Bukkit.class);
        board = mock(Scoreboard.class);
        mainBoard = mock(Scoreboard.class);
        when(board.getTeam(ArgumentMatchers.anyString())).thenAnswer(inv -> boardTeams.get(inv.<String>getArgument(0)));
        when(board.registerNewTeam(ArgumentMatchers.anyString())).thenAnswer(inv -> {
            org.bukkit.scoreboard.Team created = mock(org.bukkit.scoreboard.Team.class);
            boardTeams.put(inv.getArgument(0), created);
            return created;
        });
        ScoreboardManager sm = mock(ScoreboardManager.class);
        when(sm.getNewScoreboard()).thenReturn(board);
        when(sm.getMainScoreboard()).thenReturn(mainBoard);
        bukkit.when(Bukkit::getScoreboardManager).thenReturn(sm);
        bukkit.when(() -> Bukkit.getPlayer(id)).thenReturn(player);
        when(player.getScoreboard()).thenReturn(mainBoard);
        when(player.isOnline()).thenReturn(true);
    }

    @AfterEach
    void tearDown() {
        Properties.TablistEnabled = savedEnabled;
        Properties.DefaultTablist = savedDefault;
        NewBedwars.plugin = null;
        PlayerBoards.clear();
        AddonDisplay.get().clearAll();
        AddonDisplay.get().onChange(null);
        bukkit.close();
    }

    private static String legacy(Component component) {
        return TextOut.legacy(component);
    }

    private void verifyText(String header, String footer) {
        ArgumentCaptor<Component> h = ArgumentCaptor.forClass(Component.class);
        ArgumentCaptor<Component> f = ArgumentCaptor.forClass(Component.class);
        verify(player).sendPlayerListHeaderAndFooter(h.capture(), f.capture());
        assertEquals(header, legacy(h.getValue()));
        assertEquals(footer, legacy(f.getValue()));
    }

    private String listName() {
        ArgumentCaptor<Component> name = ArgumentCaptor.forClass(Component.class);
        verify(player).playerListName(name.capture());
        return legacy(name.getValue());
    }

    private void updateIn(IArena where) {
        try (MockedStatic<ArenaRegistry> reg = mockStatic(ArenaRegistry.class)) {
            reg.when(() -> ArenaRegistry.byWorld(world)).thenReturn(where);
            manager.update(player);
        }
    }

    @Test
    void waitingPlayerGetsWaitingLayout() {
        updateIn(arena);
        verifyText("W castle 3/8", "wf");
        assertEquals("\u00a7c" + "Steve", listName());
    }

    @Test
    void playingPlayerGetsPlayingFormatAndSecondUpdateIsSkipped() {
        when(arena.status()).thenReturn(GameStatus.playing);
        try (MockedStatic<ArenaRegistry> reg = mockStatic(ArenaRegistry.class)) {
            reg.when(() -> ArenaRegistry.byWorld(world)).thenReturn(arena);
            manager.update(player);
            manager.update(player);
        }
        assertEquals("\u00a7c" + "[R] Steve", listName());
        verifyText("P Diamond II", "wf");
    }

    @Test
    void spectatorUsesSpectatorFormat() {
        ArrayList<Player> spectators = new ArrayList<>(List.of(player));
        when(arena.getSpectators()).thenReturn(spectators);
        when(arena.getPlayers()).thenReturn(Set.of());
        when(arena.status()).thenReturn(GameStatus.playing);
        updateIn(arena);
        assertEquals("\u00a77" + "Steve", listName());
        verifyText("P Diamond II", "wf");
    }

    @Test
    void arenaFieldBeatsConfigDefault() {
        when(arena.getTablistId()).thenReturn("other");
        assertEquals("Other", manager.layoutFor(arena).id());
        when(arena.getTablistId()).thenReturn(null);
        assertEquals("Default", manager.layoutFor(arena).id());
        Properties.DefaultTablist = "Other";
        assertEquals("Other", manager.layoutFor(arena).id());
        when(arena.getTablistId()).thenReturn("Default");
        assertEquals("Default", manager.layoutFor(arena).id());
    }

    @Test
    void unknownLayoutFallsBackToDefaultWithOneWarning() {
        when(arena.getTablistId()).thenReturn("Nope");
        assertEquals("Default", manager.layoutFor(arena).id());
        assertEquals("Default", manager.layoutFor(arena).id());
        assertEquals(1, warnings.size());
    }

    @Test
    void lobbyLayoutAppliesOutsideArenasWhenEnabled() {
        updateIn(null);
        verifyText("lobby head", "");
        assertEquals("\u00a77" + "Steve", listName());
        verify(board, never()).registerNewTeam(ArgumentMatchers.anyString());
    }

    @Test
    void leavingArenaForDisabledLobbyRestoresVanillaAndThePreviousBoard() {
        TablistManager noLobby = new TablistManager(TablistConfig.parse(YamlConfiguration.loadConfiguration(
                new StringReader(YAML.replace("Enabled: true", "Enabled: false"))), null), null);
        try (MockedStatic<ArenaRegistry> reg = mockStatic(ArenaRegistry.class)) {
            reg.when(() -> ArenaRegistry.byWorld(world)).thenReturn(arena);
            noLobby.update(player);
            when(player.getScoreboard()).thenReturn(board);
            reg.when(() -> ArenaRegistry.byWorld(world)).thenReturn(null);
            noLobby.update(player);
        }
        verify(player).sendPlayerListHeaderAndFooter(Component.empty(), Component.empty());
        verify(player).playerListName(null);
        verify(player).setScoreboard(mainBoard);
    }

    @Test
    void disabledSwitchNeverTouchesPlayers() {
        Properties.TablistEnabled = false;
        try (MockedStatic<ArenaRegistry> reg = mockStatic(ArenaRegistry.class)) {
            reg.when(() -> ArenaRegistry.byWorld(any())).thenReturn(arena);
            manager.update(player);
            reg.when(() -> ArenaRegistry.byWorld(any())).thenReturn(null);
            manager.update(player);
        }
        verify(player, never()).playerListName(any());
        verify(player, never()).sendPlayerListHeaderAndFooter(any(Component.class), any(Component.class));
        verify(player, never()).setScoreboard(any());
    }

    @Test
    void playerOutsideBothListsInArenaWorldIsLeftAlone() {
        when(arena.getPlayers()).thenReturn(Set.of());
        updateIn(arena);
        verify(player, never()).playerListName(any());
    }

    @Test
    void rendererFillsPlaceholdersWithoutTeam() {
        when(arena.getTeam(player)).thenReturn(null);
        assertEquals("[]Steve castle", TabText.render("[{teamShort}]{player} {arena}", player, arena, player));
        assertEquals("", TabText.join(List.of(), player, arena, player));
    }

    @Test
    void nametagGetsPrefixSuffixTeamColourAndVisibility() {
        updateIn(arena);
        org.bukkit.scoreboard.Team nametag = boardTeams.get("nbw00000");
        Mockito.verify(nametag).addEntry("Steve");
        ArgumentCaptor<Component> prefix = ArgumentCaptor.forClass(Component.class);
        verify(nametag).prefix(prefix.capture());
        assertEquals("\u00a7c" + "[R] ", legacy(prefix.getValue()));
        verify(nametag).suffix(Component.text("!"));
        verify(nametag).color(NamedTextColor.RED);
        verify(nametag).setOption(org.bukkit.scoreboard.Team.Option.NAME_TAG_VISIBILITY, org.bukkit.scoreboard.Team.OptionStatus.FOR_OWN_TEAM);
    }

    @Test
    void nametagTeamColourComesFromTheNameColourOfTeamsYml() {
        TeamStyles.load(YamlConfiguration.loadConfiguration(new StringReader("""
                Teams:
                  RED:
                    Color: "#C0392B"
                    NameColor: gold
                """)), null);
        try {
            updateIn(arena);
            org.bukkit.scoreboard.Team nametag = boardTeams.get("nbw00000");
            verify(nametag).color(NamedTextColor.GOLD);
            ArgumentCaptor<Component> prefix = ArgumentCaptor.forClass(Component.class);
            verify(nametag).prefix(prefix.capture());
            assertEquals("\u00a7x\u00a7c\u00a70\u00a73\u00a79\u00a72\u00a7b[R] ", legacy(prefix.getValue()));
        } finally {
            TeamStyles.reset();
        }
    }

    @Test
    void waitingPlayerWithoutATeamGetsNoPrefixAndNoColour() {
        when(arena.getTeam(player)).thenReturn(null);
        updateIn(arena);
        org.bukkit.scoreboard.Team nametag = boardTeams.get("nbw00000");
        verify(nametag).prefix(Component.empty());
        verify(nametag).suffix(Component.empty());
        verify(nametag, never()).color(any());
    }

    @Test
    void spectatorNametagIsHidden() {
        ArrayList<Player> spectators = new ArrayList<>(List.of(player));
        when(arena.getSpectators()).thenReturn(spectators);
        when(arena.getPlayers()).thenReturn(Set.of());
        when(arena.status()).thenReturn(GameStatus.playing);
        updateIn(arena);
        org.bukkit.scoreboard.Team nametag = boardTeams.get("nbw00000");
        verify(nametag).setOption(org.bukkit.scoreboard.Team.Option.NAME_TAG_VISIBILITY, org.bukkit.scoreboard.Team.OptionStatus.NEVER);
        verify(nametag).prefix(Component.empty());
    }

    @Test
    void disabledNametagsStillSortButShowNoPrefix() {
        TablistManager plain = new TablistManager(TablistConfig.parse(YamlConfiguration.loadConfiguration(
                new StringReader(YAML.replace("Visibility: TEAM", "Visibility: TEAM\n        Enabled: false"))), null), null);
        try (MockedStatic<ArenaRegistry> reg = mockStatic(ArenaRegistry.class)) {
            reg.when(() -> ArenaRegistry.byWorld(world)).thenReturn(arena);
            plain.update(player);
        }
        org.bukkit.scoreboard.Team nametag = boardTeams.get("nbw00000");
        verify(nametag).prefix(Component.empty());
        verify(nametag, never()).color(any());
    }

    @Test
    void nothingEnabledMeansNoBoardAtAll() {
        TablistManager none = new TablistManager(TablistConfig.parse(YamlConfiguration.loadConfiguration(
                new StringReader("""
                        Layouts:
                          Default:
                            Waiting:
                              Header: ["x"]
                              Nametag:
                                Enabled: false
                              Sort: []
                        """)), null), null);
        try (MockedStatic<ArenaRegistry> reg = mockStatic(ArenaRegistry.class)) {
            reg.when(() -> ArenaRegistry.byWorld(world)).thenReturn(arena);
            none.update(player);
        }
        verify(player, never()).setScoreboard(any());
        assertEquals(0, boardTeams.size());
    }

    @Test
    void lobbyNametagsAreOffByDefaultAndWorkWhenEnabled() {
        updateIn(null);
        assertEquals(0, boardTeams.size());
        TablistManager withTags = new TablistManager(TablistConfig.parse(YamlConfiguration.loadConfiguration(
                new StringReader(YAML.replace("Lobby:\n  Enabled: true", "Lobby:\n  Enabled: true\n  Nametags: true"))), null), null);
        try (MockedStatic<ArenaRegistry> reg = mockStatic(ArenaRegistry.class)) {
            reg.when(() -> ArenaRegistry.byWorld(world)).thenReturn(null);
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn(new ArrayList<Player>(List.of(player)));
            withTags.update(player);
        }
        assertEquals(1, boardTeams.size());
    }

    @Test
    void stopRestoresEveryPlayerAndTheirBoard() {
        updateIn(arena);
        when(player.getScoreboard()).thenReturn(board);
        manager.stop();
        verify(player).sendPlayerListHeaderAndFooter(Component.empty(), Component.empty());
        verify(player).setScoreboard(mainBoard);
    }

    private TablistManager managerFor(String yaml) {
        return new TablistManager(TablistConfig.parse(YamlConfiguration.loadConfiguration(new StringReader(yaml)), null), null);
    }

    @Test
    void animatedHeaderFollowsTheSharedClock() {
        AtomicLong clock = new AtomicLong();
        Animations.use(Map.of("pulse",
                new Animation("pulse", 5, List.of("<red>one", "<blue>two"))), clock::get);
        try {
            TablistManager animated = managerFor("""
                    Layouts:
                      Default:
                        Waiting:
                          Header: ["{anim:pulse}"]
                          Footer:
                            Interval: 10
                            Frames: ["f1", "f2"]
                    """);
            try (MockedStatic<ArenaRegistry> reg = mockStatic(ArenaRegistry.class)) {
                reg.when(() -> ArenaRegistry.byWorld(world)).thenReturn(arena);
                animated.update(player);
                clock.set(5);
                animated.update(player);
                clock.set(10);
                animated.update(player);
            }
            ArgumentCaptor<Component> header = ArgumentCaptor.forClass(Component.class);
            ArgumentCaptor<Component> footer = ArgumentCaptor.forClass(Component.class);
            verify(player, Mockito.times(3)).sendPlayerListHeaderAndFooter(header.capture(), footer.capture());
            assertEquals(List.of("\u00a7c" + "one", "\u00a79" + "two", "\u00a7c" + "one"),
                    header.getAllValues().stream().map(TextOut::legacy).toList());
            assertEquals(List.of("f1", "f1", "f2"), footer.getAllValues().stream().map(TextOut::legacy).toList());
        } finally {
            Animations.reset();
        }
    }

    @Test
    void pingHealthAndTeamPlayersWorkInHeaders() {
        when(player.getPing()).thenReturn(42);
        when(player.getHealth()).thenReturn(17.4);
        when(team.getPlayers()).thenReturn(new ArrayList<>(List.of(player, mock(Player.class))));
        TablistManager custom = managerFor("""
                Layouts:
                  Default:
                    Waiting:
                      Header: ["{ping}ms {health}hp {team_players}p"]
                      Sort: []
                      Nametag:
                        Enabled: false
                """);
        try (MockedStatic<ArenaRegistry> reg = mockStatic(ArenaRegistry.class)) {
            reg.when(() -> ArenaRegistry.byWorld(world)).thenReturn(arena);
            custom.update(player);
        }
        verifyText("42ms 17hp 2p", "");
    }

    @Test
    void belowNameObjectiveIsCreatedForEveryTargetAndRefreshedOnHealthChange() {
        when(player.getHealth()).thenReturn(20.0);
        Objective objective = mock(Objective.class);
        Score score = mock(Score.class);
        when(objective.getScore("Steve")).thenReturn(score);
        when(board.registerNewObjective(ArgumentMatchers.eq(HealthBoards.BELOW_NAME),
                ArgumentMatchers.nullable(Criteria.class), ArgumentMatchers.any(Component.class))).thenReturn(objective);
        when(board.getObjective(HealthBoards.BELOW_NAME)).thenReturn(null, objective);
        TablistManager below = managerFor("""
                BelowName:
                  Enabled: true
                  Format: "<red>{health}!"
                Layouts:
                  Default:
                    Waiting:
                      Header: ["x"]
                """);
        try (MockedStatic<ArenaRegistry> reg = mockStatic(ArenaRegistry.class)) {
            reg.when(() -> ArenaRegistry.byWorld(world)).thenReturn(arena);
            below.update(player);
            verify(objective).setDisplaySlot(DisplaySlot.BELOW_NAME);
            verify(score).setScore(20);
            verify(score).numberFormat(ArgumentMatchers.argThat(f -> f != null));
            when(player.getHealth()).thenReturn(8.0);
            below.applyHealth(player);
            verify(score).setScore(8);
            verify(score, Mockito.times(2)).numberFormat(ArgumentMatchers.argThat(f -> f != null));
        }
    }

    private PluginManager firedEvents(Consumer<Event> listener, List<Event> seen) {
        PluginManager pm = mock(PluginManager.class);
        Mockito.doAnswer(inv -> {
            Event e = inv.getArgument(0);
            seen.add(e);
            listener.accept(e);
            return null;
        }).when(pm).callEvent(any(Event.class));
        bukkit.when(Bukkit::getPluginManager).thenReturn(pm);
        return pm;
    }

    @Test
    void nametagEventFiresOncePerChangeAndListenerChangesApply() {
        List<Event> seen = new ArrayList<>();
        firedEvents(e -> {
            if (e instanceof NametagUpdateEvent tag) {
                tag.setPrefix(Component.text("X "));
                tag.setVisibility(NametagVisibility.NEVER);
            }
        }, seen);
        try (MockedStatic<ArenaRegistry> reg = mockStatic(ArenaRegistry.class)) {
            reg.when(() -> ArenaRegistry.byWorld(world)).thenReturn(arena);
            manager.update(player);
            manager.refresh(player);
            manager.refresh(player);
        }
        long tagEvents = seen.stream().filter(NametagUpdateEvent.class::isInstance).count();
        assertEquals(1, tagEvents);
        org.bukkit.scoreboard.Team nametag = boardTeams.get("nbw00000");
        verify(nametag).prefix(Component.text("X "));
        verify(nametag).setOption(org.bukkit.scoreboard.Team.Option.NAME_TAG_VISIBILITY, org.bukkit.scoreboard.Team.OptionStatus.NEVER);
    }

    @Test
    void cancelledNametagEventGivesAPlainTag() {
        firedEvents(e -> {
            if (e instanceof Cancellable c) c.setCancelled(true);
        }, new ArrayList<>());
        updateIn(arena);
        org.bukkit.scoreboard.Team nametag = boardTeams.get("nbw00000");
        verify(nametag).prefix(Component.empty());
        verify(nametag).suffix(Component.empty());
        verify(nametag, never()).color(any());
        verify(nametag).setOption(org.bukkit.scoreboard.Team.Option.NAME_TAG_VISIBILITY, org.bukkit.scoreboard.Team.OptionStatus.ALWAYS);
    }

    @Test
    void addonNametagOverridesBeatTheConfigAndReachTheEvent() {
        Plugin owner = mock(Plugin.class);
        AddonDisplay.get().setPrefix(owner, player.getUniqueId(), Component.text("[VIP] "));
        List<Event> seen = new ArrayList<>();
        firedEvents(e -> {
        }, seen);
        updateIn(arena);
        NametagUpdateEvent event = seen.stream()
                .filter(NametagUpdateEvent.class::isInstance)
                .map(NametagUpdateEvent.class::cast).findFirst().orElseThrow();
        assertEquals(Component.text("[VIP] "), event.getPrefix());
        assertEquals(Component.text("!"), event.getSuffix());
        org.bukkit.scoreboard.Team nametag = boardTeams.get("nbw00000");
        verify(nametag).prefix(Component.text("[VIP] "));
        verify(nametag).suffix(Component.text("!"));
    }

    @Test
    void addonOverridesAreDroppedWhenThePlayerLeavesTheArena() {
        Plugin owner = mock(Plugin.class);
        updateIn(arena);
        AddonDisplay.get().setPrefix(owner, player.getUniqueId(), Component.text("[VIP] "));
        AddonDisplay.get().setBelow(owner, player.getUniqueId(), Component.text("below"));
        updateIn(null);
        assertEquals(null, AddonDisplay.get().prefix(player.getUniqueId()));
        assertEquals(null, AddonDisplay.get().below(player.getUniqueId()));
    }

    @Test
    void addonBelowNameTextReplacesTheConfiguredFormat() {
        when(player.getHealth()).thenReturn(20.0);
        Objective objective = mock(Objective.class);
        Score score = mock(Score.class);
        when(objective.getScore("Steve")).thenReturn(score);
        when(board.registerNewObjective(ArgumentMatchers.eq(HealthBoards.BELOW_NAME),
                ArgumentMatchers.nullable(Criteria.class), any(Component.class))).thenReturn(objective);
        when(board.getObjective(HealthBoards.BELOW_NAME)).thenReturn(null, objective);
        AddonDisplay.get().setBelow(mock(Plugin.class), player.getUniqueId(), Component.text("custom"));
        TablistManager below = managerFor("""
                BelowName:
                  Enabled: true
                  Format: "<red>{health}!"
                Layouts:
                  Default:
                    Waiting:
                      Header: ["x"]
                """);
        try (MockedStatic<ArenaRegistry> reg = mockStatic(ArenaRegistry.class)) {
            reg.when(() -> ArenaRegistry.byWorld(world)).thenReturn(arena);
            below.update(player);
            verify(score).numberFormat(NumberFormat.fixed(Component.text("custom")));
        }
    }

    @Test
    void tablistUpdateEventSeesComponentsAndChangesApply() {
        firedEvents(e -> {
            if (e instanceof TablistUpdateEvent t) {
                t.setHeader(Component.text("changed", NamedTextColor.GOLD));
                t.setPlayerListName(Component.text("listed"));
            }
        }, new ArrayList<>());
        updateIn(arena);
        ArgumentCaptor<Component> h = ArgumentCaptor.forClass(Component.class);
        verify(player).sendPlayerListHeaderAndFooter(h.capture(), any(Component.class));
        assertEquals(Component.text("changed", NamedTextColor.GOLD), h.getValue());
        verify(player).playerListName(Component.text("listed"));
    }

    @Test
    void belowNameTitleIsRenderedAndPassedToTheObjective() {
        when(player.getHealth()).thenReturn(20.0);
        Objective objective = mock(Objective.class);
        Score score = mock(Score.class);
        when(objective.getScore("Steve")).thenReturn(score);
        when(board.registerNewObjective(ArgumentMatchers.eq(HealthBoards.BELOW_NAME),
                ArgumentMatchers.nullable(Criteria.class), any(Component.class))).thenReturn(objective);
        when(board.getObjective(HealthBoards.BELOW_NAME)).thenReturn(null, objective);
        TablistManager below = managerFor("""
                BelowName:
                  Enabled: true
                  Title: "HP"
                Layouts:
                  Default:
                    Waiting:
                      Header: ["x"]
                """);
        try (MockedStatic<ArenaRegistry> reg = mockStatic(ArenaRegistry.class)) {
            reg.when(() -> ArenaRegistry.byWorld(world)).thenReturn(arena);
            below.update(player);
            verify(objective).displayName(ArgumentMatchers.argThat((Component c) ->
                    c != null && "HP".equals(net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(c))));
        }
    }
}
