package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.events.TablistUpdateEvent;
import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.apiimpl.adapter.ApiRegistrations;
import com.l299l.newbedwars.apiimpl.edit.ApiEditor;
import com.l299l.newbedwars.apiimpl.view.ApiArena;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.placeholder.registry.RegistryDefaults;
import com.l299l.newbedwars.tablist.TablistConfig;
import com.l299l.newbedwars.tablist.TablistManager;
import com.l299l.newbedwars.api.text.PlaceholderScope;
import com.l299l.newbedwars.placeholder.registry.PlaceholderRegistry;
import com.l299l.newbedwars.testsupport.TabText;
import com.l299l.newbedwars.text.TextOut;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class ApiTablistsTest {
    private static final String YAML = """
            Lobby:
              Enabled: true
              Header: ["lobby"]
            Layouts:
              Default:
                Playing:
                  Header: ["P {arena}"]
                  PlayerFormat: "{player}"
              Tagged:
                Playing:
                  Header: ["T {tag}"]
                  PlayerFormat: "{player}{tag}"
              Zeta:
                Playing:
                  Header: ["Z"]
              Alpha:
                Playing:
                  Header: ["A"]
            """;

    private MockedStatic<Bukkit> bukkit;
    private MockedStatic<ArenaRegistry> registry;
    private PluginManager pm;
    private final List<Consumer<TablistUpdateEvent>> listeners = new ArrayList<>();
    private int events;
    private String savedDefault;
    private boolean savedEnabled;
    private ApiRegistrations registrations;
    private ApiTablists api;
    private ApiText text;
    private Plugin addon;
    private Plugin other;
    private final List<Plugin> owners = new ArrayList<>();
    private TablistManager manager;
    private Player player;
    private World world;
    private IArena arena;
    private NewBedwars plugin;

    @BeforeEach
    void setUp() {
        RegistryDefaults.install();
        savedDefault = Properties.DefaultTablist;
        savedEnabled = Properties.TablistEnabled;
        Properties.DefaultTablist = "Default";
        Properties.TablistEnabled = true;
        owners.clear();
        addon = owner("Addon");
        other = owner("Other");
        bukkit = mockStatic(Bukkit.class);
        registry = mockStatic(ArenaRegistry.class);
        pm = mock(PluginManager.class);
        bukkit.when(Bukkit::getPluginManager).thenReturn(pm);
        bukkit.when(Bukkit::getScheduler).thenReturn(mock(BukkitScheduler.class));
        doAnswer(inv -> {
            events++;
            Event e = inv.getArgument(0);
            if (e instanceof TablistUpdateEvent t) listeners.forEach(l -> l.accept(t));
            return null;
        }).when(pm).callEvent(any(Event.class));
        plugin = mock(NewBedwars.class);
        NewBedwars.plugin = plugin;
        manager = new TablistManager(TablistConfig.parse(YamlConfiguration.loadConfiguration(new StringReader(YAML)), null), null);
        when(plugin.getTablistManager()).thenReturn(manager);
        registrations = new ApiRegistrations();
        api = new ApiTablists(registrations);
        text = new ApiText(registrations, new ApiMessages());

        UUID id = UUID.randomUUID();
        player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(id);
        when(player.getName()).thenReturn("Steve");
        world = mock(World.class);
        when(player.getWorld()).thenReturn(world);
        arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn("castle");
        when(arena.getPlayers()).thenReturn(Set.of(id));
        when(arena.getSpectators()).thenReturn(new ArrayList<>());
        when(arena.status()).thenReturn(GameStatus.playing);
        when(arena.getArenaWorld()).thenReturn(world);
        registry.when(() -> ArenaRegistry.byWorld(world)).thenReturn(arena);
        registry.when(() -> ArenaRegistry.byName("castle")).thenReturn(arena);
        bukkit.when(() -> Bukkit.getPlayer(id)).thenReturn(player);
    }

    @AfterEach
    void tearDown() {
        for (Plugin o : owners) PlaceholderRegistry.get().unregisterAll(o);
        Properties.DefaultTablist = savedDefault;
        Properties.TablistEnabled = savedEnabled;
        NewBedwars.plugin = null;
        registry.close();
        bukkit.close();
    }

    private static Component text(String legacy) {
        return ArgumentMatchers.argThat(c -> c != null && TextOut.legacy(c).equals(legacy));
    }

    private Plugin owner(String name) {
        Plugin owner = mock(Plugin.class);
        when(owner.getName()).thenReturn(name);
        owners.add(owner);
        return owner;
    }

    private void placeholder(Plugin o, String name, BiFunction<Player, ArenaView, Object> function) {
        text.registerPlaceholder(o, name, PlaceholderScope.SERVER,
                function == null ? null : (viewer, arena, team) -> function.apply(viewer, arena));
    }

    @Test
    void serviceReportsConfig() {
        assertTrue(api.isEnabled());
        assertTrue(api.isLobbyEnabled());
        assertEquals(List.of("Alpha", "Default", "Tagged", "Zeta"), api.getLayouts());
        assertEquals("Default", api.getDefaultLayout());
        Properties.TablistEnabled = false;
        assertFalse(api.isEnabled());
    }

    @Test
    void serviceWithoutManagerIsEmpty() {
        when(plugin.getTablistManager()).thenReturn(null);
        assertEquals(List.of(), api.getLayouts());
        assertFalse(api.isLobbyEnabled());
        assertEquals("Default", api.getEffectiveLayout(null));
    }

    @Test
    void effectiveLayoutPrefersArenaThenDefaultThenFallback() {
        ArenaView view = new ApiArena(arena);
        assertEquals("Default", api.getEffectiveLayout(view));
        assertEquals("Default", api.getEffectiveLayout(null));
        when(arena.getTablistId()).thenReturn("zeta");
        assertEquals("Zeta", api.getEffectiveLayout(new ApiArena(arena)));
        when(arena.getTablistId()).thenReturn("Nope");
        assertEquals("Default", api.getEffectiveLayout(new ApiArena(arena)));
        when(arena.getTablistId()).thenReturn(null);
        Properties.DefaultTablist = "Alpha";
        assertEquals("Alpha", api.getEffectiveLayout(new ApiArena(arena)));
    }

    @Test
    void viewExposesArenaTablist() {
        assertNull(new ApiArena(arena).getTablist());
        when(arena.getTablistId()).thenReturn("Alpha");
        assertEquals("Alpha", new ApiArena(arena).getTablist());
    }

    @Test
    void editorSetsAndClearsTablist() {
        when(arena.status()).thenReturn(GameStatus.waiting);
        ApiEditor editor = new ApiEditor(arena);
        editor.setTablist("zeta");
        verify(arena).setTablistId("Zeta");
        editor.setTablist(null);
        verify(arena).setTablistId(null);
        assertThrows(IllegalArgumentException.class, () -> editor.setTablist("Nope"));
        assertThrows(IllegalArgumentException.class, () -> editor.setTablist(""));
        verify(arena, times(2)).setTablistId(any());
    }

    @Test
    void editorRefreshesPlayersOfTheArena() {
        when(arena.status()).thenReturn(GameStatus.waiting);
        manager.update(player);
        int before = events;
        when(arena.getTablistId()).thenReturn("Zeta");
        new ApiEditor(arena).setTablist("Zeta");
        assertEquals(before + 1, events);
        verify(player).sendPlayerListHeaderAndFooter(text("Z"), text(""));
    }

    @Test
    void editorRejectsRunningArena() {
        when(arena.status()).thenReturn(GameStatus.waiting);
        ApiEditor editor = new ApiEditor(arena);
        when(arena.status()).thenReturn(GameStatus.playing);
        assertThrows(IllegalStateException.class, () -> editor.setTablist("Zeta"));
    }

    @Test
    void placeholderNamesAreValidated() {
        Plugin o = owner("Addon");
        for (String bad : new String[]{null, "", "a b", "x".repeat(49), "a-b", "{tag}", "ä"}) {
            assertThrows(IllegalArgumentException.class, () -> placeholder(o, bad, (p, a) -> "x"), String.valueOf(bad));
        }
        for (String shadow : new String[]{"player", "arena", "TeamColor", "bedsBroken", "server"}) {
            assertThrows(IllegalArgumentException.class, () -> placeholder(o, shadow, (p, a) -> "x"), shadow);
        }
        assertThrows(IllegalArgumentException.class, () -> placeholder(o, "ok", null));
        placeholder(o, "tag", (p, a) -> "x");
        assertThrows(IllegalArgumentException.class, () -> placeholder(o, "tag", (p, a) -> "y"));
    }

    @Test
    void placeholderRendersWithViewerAndArena() {
        List<Object> seen = new ArrayList<>();
        placeholder(owner("Addon"), "tag", (p, a) -> {
            seen.add(p);
            seen.add(a == null ? null : a.getName());
            return "[T]";
        });
        assertEquals("Steve [T]", TabText.render("{player} {tag}", player, arena, player));
        assertEquals(List.of(player, "castle"), seen);
        assertEquals("[T]", TabText.render("{tag}", player, null, player));
        assertNull(seen.get(3));
        assertEquals("{unknown}", TabText.render("{unknown}", player, arena, player));
    }

    @Test
    void placeholderIsUsedInLayoutsAndNullIsEmpty() {
        placeholder(owner("Addon"), "tag", (p, a) -> null);
        when(arena.getTablistId()).thenReturn("Tagged");
        manager.update(player);
        verify(player).sendPlayerListHeaderAndFooter(text("T "), text(""));
        verify(player).playerListName(text("Steve"));
    }

    @Test
    void thrownPlaceholderRendersEmptyAndLogsOnce() {
        Logger log = Logger.getLogger("NewBedwars");
        List<LogRecord> records = new ArrayList<>();
        Handler handler = new Handler() {
            @Override
            public void publish(LogRecord r) {
                records.add(r);
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        log.addHandler(handler);
        try {
            placeholder(owner("Addon"), "boom", (p, a) -> {
                throw new IllegalStateException("bad");
            });
            placeholder(owner("Addon"), "fine", (p, a) -> "ok");
            assertEquals("a--ok", TabText.render("a-{boom}-{fine}", player, arena, player));
            assertEquals("", TabText.render("{boom}", player, arena, player));
        } finally {
            log.removeHandler(handler);
        }
        assertEquals(1, records.size());
    }

    @Test
    void unregisterAllAndDisableRemovePlaceholders() {
        Plugin a = owner("A");
        Plugin b = owner("B");
        placeholder(a, "one", (p, x) -> "1");
        placeholder(b, "two", (p, x) -> "2");
        assertEquals("1 2", TabText.render("{one} {two}", player, arena, player));
        registrations.releaseAll(a);
        assertEquals("{one} 2", TabText.render("{one} {two}", player, arena, player));
        placeholder(a, "one", (p, x) -> "again");
        assertEquals("again", TabText.render("{one}", player, arena, player));
        registrations.releaseAll(a);
        registrations.releaseAll(b);
        assertEquals("{one} {two}", TabText.render("{one} {two}", player, arena, player));
    }

    @Test
    void playerLayoutBeatsArenaAndDefault() {
        when(arena.getTablistId()).thenReturn("Zeta");
        manager.update(player);
        verify(player).sendPlayerListHeaderAndFooter(text("Z"), text(""));
        api.setPlayerLayout(addon, player, "alpha");
        verify(player).sendPlayerListHeaderAndFooter(text("A"), text(""));
        api.clearPlayerLayout(addon, player);
        verify(player, times(2)).sendPlayerListHeaderAndFooter(text("Z"), text(""));
    }

    @Test
    void layoutsAreOwnedAndLastWriterWins() {
        api.setPlayerLayout(addon, player, "Alpha");
        api.setPlayerLayout(other, player, "Tagged");
        assertEquals("Tagged", manager.layoutFor(arena, player).id());
        api.clearPlayerLayout(addon, player);
        assertEquals("Tagged", manager.layoutFor(arena, player).id());
        api.clearPlayerLayout(other, player);
        assertEquals("Default", manager.layoutFor(arena, player).id());
    }

    @Test
    void clearByANonOwnerDoesNothing() {
        api.setPlayerLayout(addon, player, "Alpha");
        api.clearPlayerLayout(other, player);
        assertEquals("Alpha", manager.layoutFor(arena, player).id());
        api.clearPlayerLayout(addon, player);
        assertEquals("Default", manager.layoutFor(arena, player).id());
    }

    @Test
    void disablingTheOwnerReleasesItsLayoutsAndRefreshes() {
        api.setPlayerLayout(addon, player, "Alpha");
        verify(player).sendPlayerListHeaderAndFooter(text("A"), text(""));
        api.setPlayerLayout(other, player, "Zeta");
        registrations.releaseAll(addon);
        assertEquals("Zeta", manager.layoutFor(arena, player).id());
        registrations.releaseAll(other);
        assertEquals("Default", manager.layoutFor(arena, player).id());
        verify(player).sendPlayerListHeaderAndFooter(text("P castle"), text(""));
    }

    @Test
    void ownerIsRequired() {
        assertThrows(IllegalArgumentException.class, () -> api.setPlayerLayout(null, player, "Zeta"));
        assertThrows(IllegalArgumentException.class, () -> api.clearPlayerLayout(null, player));
    }

    @Test
    void unknownPlayerLayoutIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> api.setPlayerLayout(addon, player, "Nope"));
        assertThrows(IllegalArgumentException.class, () -> api.setPlayerLayout(addon, player, null));
        assertThrows(IllegalArgumentException.class, () -> api.setPlayerLayout(addon, null, "Zeta"));
        verify(player, never()).sendPlayerListHeaderAndFooter(any(Component.class), any(Component.class));
    }

    @Test
    void playerLayoutClearsWhenLeavingTheArena() {
        api.setPlayerLayout(addon, player, "Alpha");
        verify(player).sendPlayerListHeaderAndFooter(text("A"), text(""));
        registry.when(() -> ArenaRegistry.byWorld(world)).thenReturn(null);
        manager.update(player);
        registry.when(() -> ArenaRegistry.byWorld(world)).thenReturn(arena);
        manager.update(player);
        verify(player).sendPlayerListHeaderAndFooter(text("P castle"), text(""));
    }

    @Test
    void playerLayoutClearsOnQuitAndWhenArenaChanges() {
        api.setPlayerLayout(addon, player, "Alpha");
        manager.forget(player);
        manager.refresh(player);
        verify(player).sendPlayerListHeaderAndFooter(text("P castle"), text(""));

        api.setPlayerLayout(addon, player, "Alpha");
        IArena other = mock(IArena.class);
        when(other.getArenaName()).thenReturn("other");
        UUID playerId = player.getUniqueId();
        when(other.getPlayers()).thenReturn(Set.of(playerId));
        when(other.getSpectators()).thenReturn(new ArrayList<>());
        when(other.status()).thenReturn(GameStatus.playing);
        registry.when(() -> ArenaRegistry.byWorld(world)).thenReturn(other);
        manager.update(player);
        verify(player).sendPlayerListHeaderAndFooter(text("P other"), text(""));
    }

    @Test
    void playerLayoutSurvivesReload() {
        api.setPlayerLayout(addon, player, "Alpha");
        TablistManager reloaded = new TablistManager(TablistConfig.parse(YamlConfiguration.loadConfiguration(new StringReader(YAML)), null), null);
        reloaded.inheritOverrides(manager);
        reloaded.update(player);
        verify(player, times(2)).sendPlayerListHeaderAndFooter(text("A"), text(""));
    }

    @Test
    void refreshForcesRenderAndArenaRefreshReachesPlayers() {
        manager.update(player);
        manager.update(player);
        assertEquals(1, events);
        api.refresh(player);
        assertEquals(2, events);
        verify(player, times(1)).sendPlayerListHeaderAndFooter(text("P castle"), text(""));
        api.refresh(new ApiArena(arena));
        assertEquals(3, events);
        api.refresh((ArenaView) null);
        api.refresh((Player) null);
    }

    @Test
    void eventListenerChangesWhatIsSentWithoutResendLoop() {
        listeners.add(e -> {
            e.setHeader(e.getHeader() + "!");
            e.setFooter("foot");
            e.setPlayerListName("custom");
        });
        for (int i = 0; i < 5; i++) manager.update(player);
        verify(player, times(1)).sendPlayerListHeaderAndFooter(text("P castle!"), text("foot"));
        verify(player, times(1)).playerListName(text("custom"));
        assertEquals(1, events);
    }

    @Test
    void eventCarriesContext() {
        List<TablistUpdateEvent> seen = new ArrayList<>();
        listeners.add(seen::add);
        manager.update(player);
        registry.when(() -> ArenaRegistry.byWorld(world)).thenReturn(null);
        manager.update(player);
        assertEquals(2, seen.size());
        TablistUpdateEvent game = seen.get(0);
        assertSame(player, game.getPlayer());
        assertEquals("castle", game.getArena().orElseThrow().getName());
        assertEquals("Default", game.getLayout());
        assertEquals("P castle", game.getHeader());
        assertEquals("", game.getFooter());
        assertEquals("Steve", game.getPlayerListName());
        TablistUpdateEvent lobby = seen.get(1);
        assertTrue(lobby.getArena().isEmpty());
        assertNull(lobby.getLayout());
        assertEquals("lobby", lobby.getHeader());
        assertNull(lobby.getPlayerListName());
    }

    @Test
    void cancelledEventSendsNothingAndDoesNotRefireUntilChange() {
        listeners.add(e -> e.setCancelled(true));
        manager.update(player);
        manager.update(player);
        manager.update(player);
        assertEquals(1, events);
        verify(player, never()).playerListName(any());
        verify(player, never()).sendPlayerListHeaderAndFooter(any(Component.class), any(Component.class));
        listeners.clear();
        api.refresh(player);
        verify(player).playerListName(text("Steve"));
    }

    @Test
    void unchangedTablistFiresNoEvent() {
        manager.update(player);
        for (int i = 0; i < 10; i++) manager.update(player);
        assertEquals(1, events);
    }
}
