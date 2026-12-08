package com.l299l.newbedwars.bossbar;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.apiimpl.ApiEvents;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.placeholder.PapiText;
import com.l299l.newbedwars.placeholder.registry.RegistryDefaults;
import org.bukkit.Bukkit;
import org.bukkit.World;
import com.l299l.newbedwars.text.TextOut;
import net.kyori.adventure.bossbar.BossBar;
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
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LobbyBossBarTest {

    @BeforeEach
    void setUp() {
        RegistryDefaults.install();
        NewBedwars plugin = mock(NewBedwars.class);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("test"));
        NewBedwars.plugin = plugin;
    }

    @AfterEach
    void tearDown() {
        NewBedwars.plugin = null;
    }

    @Test
    void lobbyPlaceholdersUseAllArenas() {
        IArena a = mock(IArena.class);
        when(a.isEnabled()).thenReturn(true);
        when(a.getActivePlayerCount()).thenReturn(7);
        when(a.getMaxPlayers()).thenReturn(32);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class);
             MockedStatic<ArenaRegistry> registry = mockStatic(ArenaRegistry.class)) {
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn(List.of());
            registry.when(ArenaRegistry::all).thenReturn(List.of(a));
            assertEquals("Players: 7 of 32 []", TextOut.plain(BossBarManager.render("Players: /players/ of /max_players/ [/arena_name//phase/]", null, null)));
        }
    }

    private static Player player(String name, World world) {
        Player p = mock(Player.class);
        when(p.getUniqueId()).thenReturn(UUID.randomUUID());
        when(p.getName()).thenReturn(name);
        when(p.isOnline()).thenReturn(true);
        when(p.getWorld()).thenReturn(world);
        return p;
    }

    @Test
    void lobbyBarWithPapiTextIsPerPlayerAndFollowsLobbyPlayers() {
        YamlConfiguration conf = new YamlConfiguration();
        conf.set("BossBars.MainLobby.Enabled", true);
        conf.set("BossBars.MainLobby.Texts", List.of("Hi %test_x%"));
        conf.set("BossBars.MainLobby.Action", "NONE");
        List<BossBar> bars = new ArrayList<>();
        List<Runnable> timers = new ArrayList<>();
        World lobbyWorld = mock(World.class);
        World arenaWorld = mock(World.class);
        Player in = player("in", lobbyWorld);
        Player out = player("out", arenaWorld);
        String saved = Properties.ServerName;
        Properties.ServerName = "S";
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class);
             MockedStatic<ApiEvents> events = mockStatic(ApiEvents.class);
             MockedStatic<ArenaRegistry> registry = mockStatic(ArenaRegistry.class)) {
            BukkitScheduler scheduler = mock(BukkitScheduler.class);
            when(scheduler.runTaskTimer(any(Plugin.class), any(Runnable.class), anyLong(), anyLong())).thenAnswer(inv -> {
                timers.add(inv.getArgument(1));
                return mock(BukkitTask.class);
            });
            bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
            PluginManager pm = mock(PluginManager.class);
            when(pm.getPlugin("PlaceholderAPI")).thenReturn(mock(Plugin.class));
            bukkit.when(Bukkit::getPluginManager).thenReturn(pm);
            bukkit.when(Bukkit::getOnlinePlayers).thenAnswer(inv -> List.of(in, out));
            for (Player p : List.of(in, out)) {
                Mockito.doAnswer(inv -> {
                    bars.add(inv.getArgument(0));
                    return null;
                }).when(p).showBossBar(any(BossBar.class));
            }
            registry.when(() -> ArenaRegistry.byWorld(lobbyWorld)).thenReturn(null);
            registry.when(() -> ArenaRegistry.byWorld(arenaWorld)).thenReturn(mock(IArena.class));
            PapiText.use((p, text) -> p == null ? text : text.replace("%test_x%", p.getName()));
            events.when(() -> ApiEvents.bossBarUpdate(any(), any(), any(), any(), any(), any())).thenReturn(null);

            BossBarManager manager = new BossBarManager(conf);
            manager.loadBossBars();
            manager.startLobbyBossBar();
            timers.get(timers.size() - 1).run();

            assertEquals(1, bars.size());
            assertEquals("Hi in", TextOut.plain(bars.get(0).name()));
            verify(in).showBossBar(bars.get(0));
            verify(out, never()).showBossBar(any(BossBar.class));

            manager.stopLobbyBossBar();
            verify(in).hideBossBar(bars.get(0));
        } finally {
            PapiText.disable();
            Properties.ServerName = saved;
        }
    }

    @Test
    void worldChangeSyncsTheSinglePlayerAtOnce() {
        YamlConfiguration conf = new YamlConfiguration();
        conf.set("BossBars.MainLobby.Enabled", true);
        conf.set("BossBars.MainLobby.Texts", List.of("Hi"));
        conf.set("BossBars.MainLobby.Action", "NONE");
        World lobbyWorld = mock(World.class);
        World arenaWorld = mock(World.class);
        Player p = player("p", lobbyWorld);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class);
             MockedStatic<ApiEvents> events = mockStatic(ApiEvents.class);
             MockedStatic<ArenaRegistry> registry = mockStatic(ArenaRegistry.class)) {
            BukkitScheduler scheduler = mock(BukkitScheduler.class);
            when(scheduler.runTaskTimer(any(Plugin.class), any(Runnable.class), anyLong(), anyLong())).thenReturn(mock(BukkitTask.class));
            bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
            PluginManager pm = mock(PluginManager.class);
            bukkit.when(Bukkit::getPluginManager).thenReturn(pm);
            bukkit.when(Bukkit::getOnlinePlayers).thenAnswer(inv -> List.of(p));
            registry.when(() -> ArenaRegistry.byWorld(lobbyWorld)).thenReturn(null);
            registry.when(() -> ArenaRegistry.byWorld(arenaWorld)).thenReturn(mock(IArena.class));
            events.when(() -> ApiEvents.bossBarUpdate(any(), any(), any(), any(), any(), any())).thenReturn(null);

            BossBarManager manager = new BossBarManager(conf);
            manager.syncLobbyBossBar(p);
            manager.loadBossBars();
            manager.startLobbyBossBar();

            manager.syncLobbyBossBar(p);
            verify(p, times(1)).showBossBar(any(BossBar.class));

            when(p.getWorld()).thenReturn(arenaWorld);
            manager.syncLobbyBossBar(p);
            verify(p).hideBossBar(any(BossBar.class));

            when(p.getWorld()).thenReturn(lobbyWorld);
            manager.syncLobbyBossBar(p);
            verify(p, times(2)).showBossBar(any(BossBar.class));
        }
    }

    @Test
    void singlePlayerSyncIsSafeWithoutALobbyBar() {
        Player p = player("p", mock(World.class));
        BossBarManager manager = new BossBarManager(new YamlConfiguration());
        manager.syncLobbyBossBar(p);
        verify(p, never()).showBossBar(any(BossBar.class));
    }
}
