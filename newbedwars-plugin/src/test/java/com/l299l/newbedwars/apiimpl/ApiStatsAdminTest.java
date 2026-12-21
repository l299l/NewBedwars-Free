package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.events.PlayerStatsChangeEvent;
import com.l299l.newbedwars.api.maintenance.MaintenanceResult;
import com.l299l.newbedwars.config.data.DataManager;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.player.PlayerManager;
import com.l299l.newbedwars.player.PlayerStats;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.EventExecutor;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.RegisteredListener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ApiStatsAdminTest {
    private final PlayerManager players = new PlayerManager();
    private final DataManager data = mock(DataManager.class);
    private final ApiStatsAdmin admin = new ApiStatsAdmin();
    private final UUID id = UUID.randomUUID();
    private final List<String> events = new ArrayList<>();
    private RegisteredListener listener;
    private MockedStatic<Bukkit> bukkit;

    @BeforeEach
    void setUp() {
        NewBedwars plugin = mock(NewBedwars.class);
        when(plugin.getPlayerManager()).thenReturn(players);
        when(plugin.getDataManager()).thenReturn(data);
        when(plugin.getLogger()).thenReturn(Logger.getAnonymousLogger());
        Messages messages = mock(Messages.class, invocation -> invocation.getMethod().getReturnType() == Component.class
                ? Component.text("done") : null);
        when(plugin.getMessages()).thenReturn(messages);
        NewBedwars.plugin = plugin;
        PluginManager manager = mock(PluginManager.class);
        doAnswer(i -> {
            PlayerStatsChangeEvent e = (PlayerStatsChangeEvent) i.<Event>getArgument(0);
            events.add(e.getStat() + " " + e.getOldValue() + ">" + e.getNewValue());
            return null;
        }).when(manager).callEvent(any());
        bukkit = mockStatic(Bukkit.class);
        bukkit.when(Bukkit::getPluginManager).thenReturn(manager);
        bukkit.when(Bukkit::isPrimaryThread).thenReturn(true);
        listener = new RegisteredListener(mock(Listener.class), mock(EventExecutor.class), EventPriority.NORMAL,
                mock(Plugin.class), false);
        PlayerStatsChangeEvent.getHandlerList().register(listener);
    }

    @AfterEach
    void tearDown() {
        PlayerStatsChangeEvent.getHandlerList().unregister(listener);
        bukkit.close();
        NewBedwars.plugin = null;
    }

    @Test
    void aGameResultFiresOneEventPerChangedStat() {
        players.addGameResult(id, "Leo", PlayerStats.game(2, 0, 0, 0, true, 30, 500));
        assertEquals(List.of("wins 0>1", "kills 0>2", "games_played 0>1", "win_streak 0>1", "best_win_streak 0>1",
                "playtime_seconds 0>30", "first_played 0>500", "last_played 0>500"), events);
    }

    @Test
    void addedStatsFireAndLoadedStatsDoNot() {
        players.mergeStats(id, "Leo", new PlayerStats(5, 0, 0, 0, 0, 0, 5));
        assertEquals(List.of(), events);
        players.addStat(id, "Leo", new PlayerStats(0, 0, 3, 0, 0, 0, 0));
        assertEquals(List.of("kills 0>3"), events);
    }

    @Test
    void setAndResetChangeTheSavedStats() {
        MaintenanceResult set = admin.set(id, "wins", 9, "Panel").join();
        assertEquals(MaintenanceResult.Code.OK, set.code());
        assertEquals(id.toString(), set.arena());
        assertEquals(9, players.getStats(id).wins());
        assertEquals(List.of("wins 0>9"), events);
        events.clear();
        assertEquals(MaintenanceResult.Code.OK, admin.reset(id, "Panel").join().code());
        assertEquals(PlayerStats.empty(), players.getStats(id));
        assertEquals(List.of("wins 9>0"), events);
        verify(data, times(2)).savePlayerStats();
    }

    @Test
    void badArgumentsAreRefused() {
        assertEquals(MaintenanceResult.Code.INVALID_NAME, admin.set(id, "elo", 1, "a").join().code());
        assertEquals(MaintenanceResult.Code.INVALID_NAME, admin.set(id, "wins", -1, "a").join().code());
        assertEquals(MaintenanceResult.Code.NOT_FOUND, admin.reset(id, "a").join().code());
        verify(data, never()).savePlayerStats();
        assertEquals(List.of(), events);
    }
}
