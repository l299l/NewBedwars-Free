package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.bossbar.AddonBossBar;
import com.l299l.newbedwars.api.events.BossBarUpdateEvent;
import com.l299l.newbedwars.apiimpl.adapter.ApiRegistrations;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.bossbar.AddonBossBars;
import com.l299l.newbedwars.bossbar.BossBarManager;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.api.text.PlaceholderScope;
import com.l299l.newbedwars.placeholder.registry.PlaceholderRegistry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import com.l299l.newbedwars.text.TextOut;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class ApiBossBarsTest {
    private static final String YAML = """
            BossBars:
              Cycle:
                Enabled: true
                Time: 7
                Texts: ["One /players/", "Two /tag/"]
                Colors: [RED, BLUE]
                Styles: [SOLID, SEGMENTED_10]
              Disabled:
                Enabled: false
                Texts: ["x"]
            """;

    private MockedStatic<Bukkit> bukkit;
    private MockedStatic<ArenaRegistry> registry;
    private BukkitScheduler scheduler;
    private final List<BossBar> created = new ArrayList<>();
    private final List<Consumer<BossBarUpdateEvent>> listeners = new ArrayList<>();
    private int events;
    private String savedName;
    private ApiRegistrations registrations;
    private ApiBossBars api;
    private AddonBossBars bars;
    private BossBarManager manager;
    private Player player;
    private World world;
    private IArena arena;
    private Plugin addon;

    @BeforeEach
    void setUp() {
        savedName = Properties.ServerName;
        Properties.ServerName = "S";
        bukkit = mockStatic(Bukkit.class);
        registry = mockStatic(ArenaRegistry.class);
        scheduler = mock(BukkitScheduler.class);
        when(scheduler.runTaskTimer(any(), any(Runnable.class), anyLong(), anyLong())).thenReturn(mock(BukkitTask.class));
        bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
        PluginManager pm = mock(PluginManager.class);
        bukkit.when(Bukkit::getPluginManager).thenReturn(pm);
        doAnswer(inv -> {
            events++;
            Event e = inv.getArgument(0);
            if (e instanceof BossBarUpdateEvent b) listeners.forEach(l -> l.accept(b));
            return null;
        }).when(pm).callEvent(any(Event.class));
        NewBedwars plugin = mock(NewBedwars.class);
        NewBedwars.plugin = plugin;
        when(plugin.getLogger()).thenReturn(Logger.getLogger("test"));
        manager = new BossBarManager(YamlConfiguration.loadConfiguration(new StringReader(YAML)));
        manager.loadBossBars();
        when(plugin.getBossBarManager()).thenReturn(manager);
        bars = new AddonBossBars();
        when(plugin.getAddonBossBars()).thenReturn(bars);
        registrations = new ApiRegistrations();
        api = new ApiBossBars(registrations);

        UUID id = UUID.randomUUID();
        player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(id);
        when(player.isOnline()).thenReturn(true);
        doAnswer(inv -> {
            created.add(inv.getArgument(0));
            return null;
        }).when(player).showBossBar(any(BossBar.class));
        world = mock(World.class);
        when(player.getWorld()).thenReturn(world);
        arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn("castle");
        when(arena.getPlayers()).thenReturn(Set.of(id));
        when(arena.getSpectators()).thenReturn(new ArrayList<>());
        when(arena.getActivePlayerCount()).thenReturn(3);
        when(arena.getMaxPlayers()).thenReturn(8);
        when(arena.getCurrentGamePhase()).thenReturn("");
        registry.when(() -> ArenaRegistry.byWorld(world)).thenReturn(null);
        registry.when(ArenaRegistry::all).thenReturn(List.of());
        addon = mock(Plugin.class);
        when(addon.getName()).thenReturn("Addon");
    }

    @AfterEach
    void tearDown() {
        PlaceholderRegistry.get().unregisterAll(addon);
        Properties.ServerName = savedName;
        NewBedwars.plugin = null;
        registry.close();
        bukkit.close();
    }

    private void inArena() {
        registry.when(() -> ArenaRegistry.byWorld(world)).thenReturn(arena);
    }

    private Runnable cycleStep() {
        ArgumentCaptor<Runnable> run = ArgumentCaptor.forClass(Runnable.class);
        ArgumentCaptor<Long> period = ArgumentCaptor.forClass(Long.class);
        verify(scheduler, atLeastOnce()).runTaskTimer(any(), run.capture(), anyLong(), period.capture());
        for (int i = 0; i < period.getAllValues().size(); i++) {
            if (period.getAllValues().get(i) == 140L) return run.getAllValues().get(i);
        }
        throw new AssertionError("no cycle task");
    }

    @Test
    void serviceListsBars() {
        assertEquals(List.of("Cycle", "Disabled"), api.getBossBars());
        assertTrue(api.isEnabled("Cycle"));
        assertFalse(api.isEnabled("Disabled"));
        assertFalse(api.isEnabled("Nope"));
    }

    @Test
    void showUpdateAndRemove() {
        AddonBossBar handle = api.show(addon, player, "&aHello", BarColor.GREEN, BarStyle.SOLID, 0.5);
        BossBar bar = created.get(0);
        assertEquals(0.5f, bar.progress(), 0.0001f);
        assertEquals("Hello", TextOut.plain(bar.name()));
        assertSame(player, handle.getPlayer());
        assertTrue(handle.isVisible());
        handle.setText("&bNew");
        assertEquals("New", TextOut.plain(bar.name()));
        handle.setColor(BarColor.RED);
        handle.setStyle(BarStyle.SEGMENTED_6);
        assertEquals(BossBar.Color.RED, bar.color());
        assertEquals(BossBar.Overlay.NOTCHED_6, bar.overlay());
        handle.remove();
        assertFalse(handle.isVisible());
        verify(player).hideBossBar(bar);
        handle.remove();
        verify(player, times(1)).hideBossBar(bar);
        assertEquals(0, bars.count());
        handle.setProgress(1);
        assertEquals(0.5f, bar.progress(), 0.0001f);
    }

    @Test
    void componentTextIsShownAsIsAndNotResolved() {
        Component fixed = Component.text("/players/ %x%", NamedTextColor.GOLD);
        AddonBossBar handle = api.show(addon, player, fixed, BarColor.GREEN, BarStyle.SOLID, 1);
        BossBar bar = created.get(0);
        assertEquals(fixed, bar.name());
        bars.refresh();
        assertEquals(fixed, bar.name());
        Component next = Component.text("next");
        handle.setText(next);
        assertEquals(next, bar.name());
        handle.setText("&aback");
        assertEquals("back", TextOut.plain(bar.name()));
        handle.setText((Component) null);
        assertEquals(Component.empty(), bar.name());
        handle.remove();
        assertThrows(IllegalArgumentException.class, () -> api.show(null, player, next, BarColor.GREEN, BarStyle.SOLID, 1));
    }

    @Test
    void componentComesBackThroughTheUpdateEventForSharedBars() {
        inArena();
        Component styled = Component.text("styled", NamedTextColor.AQUA);
        AtomicReference<Player> viewer = new AtomicReference<>(player);
        listeners.add(e -> {
            viewer.set(e.getViewer());
            e.setText(styled);
        });
        BossBar bar = manager.createBossBar("Cycle", arena).getSharedBar();
        assertEquals(styled, bar.name());
        assertNull(viewer.get());
    }

    @Test
    void progressIsClamped() {
        AddonBossBar handle = api.show(addon, player, "x", BarColor.WHITE, BarStyle.SOLID, 5);
        BossBar bar = created.get(0);
        assertEquals(1.0f, bar.progress(), 0.0001f);
        handle.setProgress(-3);
        assertEquals(0.0f, bar.progress(), 0.0001f);
        handle.setProgress(Double.NaN);
        assertEquals(0.0f, bar.progress(), 0.0001f);
        handle.setProgress(0.25);
        assertEquals(0.25f, bar.progress(), 0.0001f);
    }

    @Test
    void invalidArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> api.show(null, player, "x", BarColor.WHITE, BarStyle.SOLID, 0));
        assertThrows(IllegalArgumentException.class, () -> api.show(addon, null, "x", BarColor.WHITE, BarStyle.SOLID, 0));
        assertThrows(IllegalArgumentException.class, () -> api.show(addon, player, "x", null, BarStyle.SOLID, 0));
        assertThrows(IllegalArgumentException.class, () -> api.show(addon, player, "x", BarColor.WHITE, null, 0));
        assertEquals(0, bars.count());
    }

    @Test
    void placeholdersResolveAndOnlyDynamicTextsRefresh() {
        inArena();
        new ApiText(registrations, new ApiMessages()).registerPlaceholder(addon, "tag", PlaceholderScope.SERVER, (v, a, t) -> "TAG");
        AddonBossBar dynamic = api.show(addon, player, "/arena_name/ /players/ /tag/", BarColor.WHITE, BarStyle.SOLID, 1);
        AddonBossBar fixed = api.show(addon, player, "static", BarColor.WHITE, BarStyle.SOLID, 1);
        BossBar dynamicBar = created.get(0);
        BossBar fixedBar = created.get(1);
        assertEquals("castle 3 TAG", TextOut.plain(dynamicBar.name()));
        when(arena.getActivePlayerCount()).thenReturn(4);
        bars.refresh();
        assertEquals("castle 4 TAG", TextOut.plain(dynamicBar.name()));
        assertEquals("static", TextOut.plain(fixedBar.name()));
        assertTrue(dynamic.isVisible() && fixed.isVisible());
    }

    @Test
    void removedOnQuitAndWhenPlayerIsGone() {
        AddonBossBar a = api.show(addon, player, "x", BarColor.WHITE, BarStyle.SOLID, 1);
        bars.removeForPlayer(player);
        assertFalse(a.isVisible());
        AddonBossBar b = api.show(addon, player, "x", BarColor.WHITE, BarStyle.SOLID, 1);
        when(player.isOnline()).thenReturn(false);
        bars.refresh();
        assertFalse(b.isVisible());
        assertEquals(0, bars.count());
    }

    @Test
    void arenaBarsGoOnLeaveButLobbyBarsStay() {
        AddonBossBar lobby = api.show(addon, player, "lobby", BarColor.WHITE, BarStyle.SOLID, 1);
        inArena();
        AddonBossBar inGame = api.show(addon, player, "game", BarColor.WHITE, BarStyle.SOLID, 1);
        bars.removeForArena(player, "other");
        assertTrue(inGame.isVisible());
        bars.removeForArena(player, "castle");
        assertFalse(inGame.isVisible());
        assertTrue(lobby.isVisible());
    }

    @Test
    void unregisterAllRemovesOnlyThatOwnersBars() {
        Plugin other = mock(Plugin.class);
        AddonBossBar mine = api.show(addon, player, "a", BarColor.WHITE, BarStyle.SOLID, 1);
        AddonBossBar mine2 = api.show(addon, player, "b", BarColor.WHITE, BarStyle.SOLID, 1);
        AddonBossBar theirs = api.show(other, player, "c", BarColor.WHITE, BarStyle.SOLID, 1);
        registrations.releaseAll(addon);
        assertFalse(mine.isVisible());
        assertFalse(mine2.isVisible());
        assertTrue(theirs.isVisible());
        AddonBossBar again = api.show(addon, player, "d", BarColor.WHITE, BarStyle.SOLID, 1);
        registrations.releaseAll(addon);
        assertFalse(again.isVisible());
        bars.stop();
        assertFalse(theirs.isVisible());
    }

    @Test
    void configuredBarFiresEventAtCreationAndEachStepNotForAddonBars() {
        inArena();
        List<BossBarUpdateEvent> seen = new ArrayList<>();
        listeners.add(seen::add);
        BossBar bar = manager.createBossBar("Cycle", arena).getSharedBar();
        assertEquals(1, events);
        BossBarUpdateEvent first = seen.get(0);
        assertEquals("Cycle", first.getBossBar());
        assertEquals("castle", first.getArena().orElseThrow().getName());
        assertEquals("One 3", first.getText());
        assertEquals(BarColor.RED, first.getColor());
        cycleStep().run();
        assertEquals(2, events);
        assertEquals("Two /tag/", seen.get(1).getText());
        assertEquals(BarStyle.SEGMENTED_10, seen.get(1).getStyle());
        assertEquals(BossBar.Color.BLUE, bar.color());
        api.show(addon, player, "x", BarColor.WHITE, BarStyle.SOLID, 1);
        assertEquals(2, events);
    }

    @Test
    void lobbyBarEventHasNoArena() {
        List<BossBarUpdateEvent> seen = new ArrayList<>();
        listeners.add(seen::add);
        manager.createBossBar("Cycle", null);
        assertTrue(seen.get(0).getArena().isEmpty());
        assertEquals("One 0", seen.get(0).getText());
    }

    @Test
    void eventModifiesTextColorAndStyle() {
        inArena();
        listeners.add(e -> {
            e.setText("custom " + e.getBossBar());
            e.setColor(BarColor.PURPLE);
            e.setStyle(BarStyle.SEGMENTED_20);
            e.setColor(null);
        });
        BossBar bar = manager.createBossBar("Cycle", arena).getSharedBar();
        assertEquals("custom Cycle", TextOut.plain(bar.name()));
        assertEquals(BossBar.Color.PURPLE, bar.color());
        assertEquals(BossBar.Overlay.NOTCHED_20, bar.overlay());
        cycleStep().run();
        assertEquals("custom Cycle", TextOut.plain(bar.name()));
    }

    @Test
    void cancelledStepKeepsPreviousDisplay() {
        inArena();
        BossBar bar = manager.createBossBar("Cycle", arena).getSharedBar();
        assertEquals(BossBar.Color.RED, bar.color());
        listeners.add(e -> e.setCancelled(true));
        cycleStep().run();
        assertEquals(BossBar.Color.RED, bar.color());
        assertEquals("One 3", TextOut.plain(bar.name()));
    }

    @Test
    void cancelledFirstDisplayIsShownAsConfigured() {
        inArena();
        listeners.add(e -> e.setCancelled(true));
        BossBar bar = manager.createBossBar("Cycle", arena).getSharedBar();
        assertEquals("One 3", TextOut.plain(bar.name()));
        assertEquals(BossBar.Color.RED, bar.color());
    }
}
