package com.l299l.newbedwars.bossbar;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.events.BossBarUpdateEvent;
import com.l299l.newbedwars.apiimpl.ApiEvents;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.placeholder.PapiText;
import com.l299l.newbedwars.placeholder.registry.RegistryDefaults;
import com.l299l.newbedwars.text.TextOut;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BossBarManagerTest {

    private static final String YAML = """
            BossBars:
              Waiting:
                Enabled: true
                Time: 5
                Texts: ["A %test_x%", "B %test_x%"]
                Colors: [RED, BLUE]
              Plain:
                Enabled: true
                Time: 5
                Texts: ["plain", "plain2"]
              Lang:
                Enabled: true
                Time: 5
                Texts: ["{lang:Greeting}", "plain"]
              Rainbow:
                Enabled: true
                Time: 5
                Texts: ["R %test_x%", "S %test_x%"]
                Effects: [RAINBOW, NONE]
              Phase:
                Enabled: true
                Texts: ["phase"]
                Progress: PHASE
              Countdown:
                Enabled: true
                Texts: ["countdown"]
                Progress: COUNTDOWN
              Waiters:
                Enabled: true
                Texts: ["waiters"]
                Progress: WAITING
              Half:
                Enabled: true
                Texts: ["half"]
                Value: 0.5
              Bad:
                Enabled: true
                Texts: ["bad"]
                Progress: NOPE
              """;

    private final List<BossBar> bars = new ArrayList<>();
    private final Map<UUID, List<BossBar>> shown = new HashMap<>();
    private final List<Runnable> timers = new ArrayList<>();
    private final List<BukkitTask> taskMocks = new ArrayList<>();
    private final AtomicInteger papiCalls = new AtomicInteger();
    private boolean papiPresent;
    private String savedServerName;

    @BeforeEach
    void setUp() {
        RegistryDefaults.install();
        NewBedwars plugin = mock(NewBedwars.class);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("test"));
        NewBedwars.plugin = plugin;
        savedServerName = Properties.ServerName;
        Properties.ServerName = "Server";
        papiCalls.set(0);
    }

    @AfterEach
    void tearDown() {
        NewBedwars.plugin = null;
        Properties.ServerName = savedServerName;
        PapiText.disable();
    }

    private Player player(String name) {
        Player p = mock(Player.class);
        UUID id = UUID.nameUUIDFromBytes(name.getBytes());
        when(p.getUniqueId()).thenReturn(id);
        when(p.getName()).thenReturn(name);
        when(p.isOnline()).thenReturn(true);
        doAnswer(inv -> {
            BossBar bar = inv.getArgument(0);
            shown.computeIfAbsent(id, k -> new ArrayList<>()).add(bar);
            if (!bars.contains(bar)) bars.add(bar);
            return null;
        }).when(p).showBossBar(any(BossBar.class));
        return p;
    }

    private void withBukkit(Consumer<MockedStatic<ApiEvents>> body) {
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class);
             MockedStatic<ApiEvents> events = mockStatic(ApiEvents.class)) {
            BukkitScheduler scheduler = mock(BukkitScheduler.class);
            when(scheduler.runTaskTimer(any(Plugin.class), any(Runnable.class), anyLong(), anyLong()))
                    .thenAnswer(inv -> {
                        timers.add(inv.getArgument(1));
                        BukkitTask task = mock(BukkitTask.class);
                        taskMocks.add(task);
                        return task;
                    });
            bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
            PluginManager pm = mock(PluginManager.class);
            when(pm.getPlugin("PlaceholderAPI")).thenReturn(papiPresent ? mock(Plugin.class) : null);
            bukkit.when(Bukkit::getPluginManager).thenReturn(pm);
            if (papiPresent) {
                PapiText.use((p, text) -> {
                    papiCalls.incrementAndGet();
                    return p == null ? text : text.replace("%test_x%", "x-" + p.getName());
                });
            }
            events.when(() -> ApiEvents.bossBarUpdate(any(), any(), any(), any(), any(), any())).thenReturn(null);
            body.accept(events);
        }
    }

    private static IArena arena() {
        IArena arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn("castle");
        when(arena.getActivePlayerCount()).thenReturn(1);
        when(arena.getMaxPlayers()).thenReturn(8);
        when(arena.getCurrentGamePhase()).thenReturn("");
        return arena;
    }

    private BossBarManager manager() {
        BossBarManager manager = new BossBarManager(YamlConfiguration.loadConfiguration(new StringReader(YAML)));
        manager.loadBossBars();
        return manager;
    }

    private static String title(BossBar bar) {
        return TextOut.plain(bar.name());
    }

    private BossBar barOf(Player p) {
        List<BossBar> list = shown.get(p.getUniqueId());
        return list.get(list.size() - 1);
    }

    @Test
    void stopAllCancelsTasksAndHidesBars() {
        withBukkit(events -> {
            BossBarManager manager = manager();
            ManagedBossBar bar = manager.createBossBar("Plain", arena());
            assertFalse(taskMocks.isEmpty());
            Player a = player("a");
            bar.addPlayer(a);
            manager.stopAll();
            for (BukkitTask task : taskMocks) verify(task).cancel();
            verify(a).hideBossBar(bars.get(0));
        });
    }

    @Test
    void sharedBarWithoutPercentEvenWithPlaceholderApi() {
        papiPresent = true;
        withBukkit(events -> {
            ManagedBossBar bar = manager().createBossBar("Plain", arena());
            assertFalse(bar.isPerPlayer());
            Player a = player("a");
            Player b = player("b");
            bar.addPlayer(a);
            bar.addPlayer(b);
            assertEquals(1, bars.size());
            assertEquals("plain", title(bars.get(0)));
            assertEquals(List.of(a, b), bar.getPlayers());
        });
    }

    @Test
    void langTokenMakesBarPerPlayerWithoutPlaceholderApi() {
        papiPresent = false;
        Messages messages = mock(Messages.class);
        when(messages.rawText(any(), any(), eq("Greeting"))).thenAnswer(inv ->
                inv.getArgument(0) == null ? "default" : "hi " + ((Player) inv.getArgument(0)).getName());
        when(NewBedwars.plugin.getMessages()).thenReturn(messages);
        withBukkit(events -> {
            ManagedBossBar bar = manager().createBossBar("Lang", arena());
            assertTrue(bar.isPerPlayer());
            assertTrue(bars.isEmpty());
            Player a = player("a");
            bar.addPlayer(a);
            assertEquals("hi a", title(bars.get(0)));
        });
    }

    @Test
    void sharedBarWithoutPlaceholderApi() {
        papiPresent = false;
        withBukkit(events -> {
            ManagedBossBar bar = manager().createBossBar("Waiting", arena());
            assertFalse(bar.isPerPlayer());
            assertEquals("A %test_x%", title(bar.getSharedBar()));
        });
    }

    @Test
    void perPlayerBarsResolvePlaceholdersForEachViewer() {
        papiPresent = true;
        withBukkit(events -> {
            ManagedBossBar bar = manager().createBossBar("Waiting", arena());
            assertTrue(bar.isPerPlayer());
            assertTrue(bars.isEmpty());
            Player a = player("a");
            Player b = player("b");
            bar.addPlayer(a);
            bar.addPlayer(b);
            bar.addPlayer(a);
            assertEquals(2, bars.size());
            assertEquals("A x-a", title(bars.get(0)));
            assertEquals("A x-b", title(bars.get(1)));
            assertEquals(List.of(a, b), bar.getPlayers());
        });
    }

    @Test
    void perPlayerStepFiresOneEventPerViewerAndUpdatesEveryViewer() {
        papiPresent = true;
        withBukkit(events -> {
            events.when(() -> ApiEvents.bossBarUpdate(any(), any(), any(), any(), any(), any())).thenAnswer(inv ->
                    new BossBarUpdateEvent(null, inv.getArgument(1), inv.getArgument(2), inv.getArgument(3), inv.getArgument(4), inv.getArgument(5)));
            ManagedBossBar bar = manager().createBossBar("Waiting", arena());
            Player a = player("a");
            Player b = player("b");
            bar.addPlayer(a);
            bar.addPlayer(b);
            events.verify(() -> ApiEvents.bossBarUpdate(any(), any(), any(), any(), any(), any()), times(0));
            timers.get(1).run();
            events.verify(() -> ApiEvents.bossBarUpdate(any(), any(), eq(a), any(), any(), any()), times(1));
            events.verify(() -> ApiEvents.bossBarUpdate(any(), any(), eq(b), any(), any(), any()), times(1));
            assertEquals("B x-a", title(barOf(a)));
            assertEquals("B x-b", title(barOf(b)));
            assertEquals(BossBar.Color.BLUE, barOf(a).color());
        });
    }

    @Test
    void lateJoinerGetsCurrentStep() {
        papiPresent = true;
        withBukkit(events -> {
            events.when(() -> ApiEvents.bossBarUpdate(any(), any(), any(), any(), any(), any())).thenAnswer(inv ->
                    new BossBarUpdateEvent(null, inv.getArgument(1), inv.getArgument(2), inv.getArgument(3), inv.getArgument(4), inv.getArgument(5)));
            ManagedBossBar bar = manager().createBossBar("Waiting", arena());
            Player a = player("a");
            bar.addPlayer(a);
            timers.get(1).run();
            assertEquals("B x-a", title(barOf(a)));
            Player late = player("late");
            bar.addPlayer(late);
            assertEquals("B x-late", title(barOf(late)));
            assertEquals(BossBar.Color.BLUE, barOf(late).color());
        });
    }

    @Test
    void addonChangedTextGetsPlaceholdersPerViewer() {
        papiPresent = true;
        withBukkit(events -> {
            events.when(() -> ApiEvents.bossBarUpdate(any(), any(), any(), any(), any(), any())).thenAnswer(inv -> {
                BossBarUpdateEvent e = new BossBarUpdateEvent(null, inv.getArgument(1), inv.getArgument(2), inv.getArgument(3), inv.getArgument(4), inv.getArgument(5));
                e.setText("hi %test_x%");
                return e;
            });
            ManagedBossBar bar = manager().createBossBar("Waiting", arena());
            Player a = player("a");
            bar.addPlayer(a);
            timers.get(1).run();
            assertEquals("hi x-a", title(barOf(a)));
        });
    }

    @Test
    void perPlayerEventGetsTheViewersResolvedText() {
        papiPresent = true;
        withBukkit(events -> {
            List<String> texts = new ArrayList<>();
            List<Object> viewers = new ArrayList<>();
            events.when(() -> ApiEvents.bossBarUpdate(any(), any(), any(), any(), any(), any())).thenAnswer(inv -> {
                viewers.add(inv.getArgument(2));
                texts.add(TextOut.plain(inv.getArgument(3)));
                return null;
            });
            ManagedBossBar bar = manager().createBossBar("Waiting", arena());
            Player a = player("a");
            bar.addPlayer(a);
            timers.get(1).run();
            assertEquals(List.of("B x-a"), texts);
            assertEquals(List.of(a), viewers);
        });
    }

    @Test
    void removePlayerAndRemoveCleanUp() {
        papiPresent = true;
        withBukkit(events -> {
            BossBarManager manager = manager();
            ManagedBossBar bar = manager.createBossBar("Waiting", arena());
            Player a = player("a");
            Player b = player("b");
            bar.addPlayer(a);
            bar.addPlayer(b);
            bar.removePlayer(a);
            verify(a).hideBossBar(bars.get(0));
            assertEquals(List.of(b), bar.getPlayers());
            manager.removeBossBar(bar);
            verify(b).hideBossBar(bars.get(1));
            assertTrue(bar.getPlayers().isEmpty());
            for (BukkitTask task : taskMocks) verify(task).cancel();
            bar.addPlayer(a);
            assertEquals(2, bars.size());
        });
    }

    @Test
    void placeholderApiIsResolvedAtMostOncePerSecondPerViewer() {
        papiPresent = true;
        withBukkit(events -> {
            ManagedBossBar bar = manager().createBossBar("Rainbow", arena());
            Player a = player("a");
            bar.addPlayer(a);
            int afterJoin = papiCalls.get();
            Runnable effect = timers.get(0);
            for (int i = 0; i < 19; i++) effect.run();
            assertEquals(afterJoin, papiCalls.get());
            String frame = TextOut.plain(barOf(a).name());
            assertEquals("R x-a", frame);
            effect.run();
            assertTrue(papiCalls.get() > afterJoin);
            int afterSecond = papiCalls.get();
            for (int i = 0; i < 19; i++) effect.run();
            assertEquals(afterSecond, papiCalls.get());
        });
    }

    @Test
    void progressFollowsTheConfiguredMode() {
        papiPresent = false;
        withBukkit(events -> {
            IArena arena = arena();
            when(arena.getPhaseDuration()).thenReturn(100);
            when(arena.getPhaseTime()).thenReturn(25);
            when(arena.getWaitingTime()).thenReturn(10);
            when(arena.status()).thenReturn(GameStatus.starting);
            when(arena.getMinPlayers()).thenReturn(4);
            BossBarManager manager = manager();
            assertEquals(0.25f, manager.createBossBar("Phase", arena).getSharedBar().progress(), 0.0001f);
            ManagedBossBar countdown = manager.createBossBar("Countdown", arena);
            when(arena.getPhaseTime()).thenReturn(4);
            assertEquals(0.4f, countdown.getSharedBar().progress() == 0.4f ? 0.4f : progressAfterTick(countdown), 0.0001f);
            assertEquals(0.25f, manager.createBossBar("Waiters", arena).getSharedBar().progress(), 0.0001f);
            assertEquals(0.5f, manager.createBossBar("Half", arena).getSharedBar().progress(), 0.0001f);
            assertEquals(1.0f, manager.createBossBar("Plain", arena).getSharedBar().progress(), 0.0001f);
        });
    }

    private float progressAfterTick(ManagedBossBar bar) {
        timers.get(timers.size() - 1).run();
        return bar.getSharedBar().progress();
    }

    @Test
    void progressTaskUpdatesTheBarEverySecond() {
        papiPresent = false;
        withBukkit(events -> {
            IArena arena = arena();
            when(arena.getMinPlayers()).thenReturn(4);
            when(arena.getActivePlayerCount()).thenReturn(1);
            ManagedBossBar bar = manager().createBossBar("Waiters", arena);
            assertEquals(0.25f, bar.getSharedBar().progress(), 0.0001f);
            when(arena.getActivePlayerCount()).thenReturn(3);
            timers.get(timers.size() - 1).run();
            assertEquals(0.75f, bar.getSharedBar().progress(), 0.0001f);
        });
    }

    @Test
    void fixedProgressCreatesNoProgressTask() {
        papiPresent = false;
        withBukkit(events -> {
            manager().createBossBar("Plain", arena());
            assertEquals(2, timers.size());
            manager().createBossBar("Phase", arena());
            assertEquals(4, timers.size());
        });
    }

    @Test
    void unknownProgressFallsBackToFixed() {
        papiPresent = false;
        withBukkit(events -> assertEquals(1.0f, manager().createBossBar("Bad", arena()).getSharedBar().progress(), 0.0001f));
    }

    @Test
    void colorAndOverlayAreMappedToAdventure() {
        papiPresent = false;
        withBukkit(events -> {
            ManagedBossBar bar = manager().createBossBar("Waiting", arena());
            assertEquals(BossBar.Color.RED, bar.getSharedBar().color());
            assertEquals(BossBar.Overlay.PROGRESS, bar.getSharedBar().overlay());
        });
    }
}
