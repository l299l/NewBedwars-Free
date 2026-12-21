package com.l299l.newbedwars.arena;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.events.GameStartingEvent;
import com.l299l.newbedwars.apiimpl.ApiEvents;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class CountdownTimerTest {
    private MockedStatic<Bukkit> bukkit;
    private MockedStatic<ApiEvents> apiEvents;
    private IArena arena;
    private Runnable tick;

    @BeforeEach
    void setUp() {
        NewBedwars.plugin = mock(NewBedwars.class);
        BukkitScheduler scheduler = mock(BukkitScheduler.class);
        BukkitTask task = mock(BukkitTask.class);
        when(scheduler.runTaskTimer(any(Plugin.class), any(Runnable.class), anyLong(), anyLong())).thenReturn(task);
        bukkit = mockStatic(Bukkit.class);
        bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
        apiEvents = mockStatic(ApiEvents.class);
        arena = mock(IArena.class);
    }

    @AfterEach
    void tearDown() {
        apiEvents.close();
        bukkit.close();
        NewBedwars.plugin = null;
    }

    private CountdownTimer started(int seconds) {
        CountdownTimer timer = new CountdownTimer(new HashSet<>(), seconds, arena);
        timer.start();
        ArgumentCaptor<Runnable> captor = ArgumentCaptor.forClass(Runnable.class);
        verify(Bukkit.getScheduler()).runTaskTimer(any(Plugin.class), captor.capture(), anyLong(), anyLong());
        tick = captor.getValue();
        return timer;
    }

    @Test
    void everySecondFiresTheCountdownEventAndTheGameStartsAtZero() {
        CountdownTimer timer = started(3);

        tick.run();
        tick.run();
        tick.run();
        apiEvents.verify(() -> ApiEvents.countdown(arena, 3));
        apiEvents.verify(() -> ApiEvents.countdown(arena, 2));
        apiEvents.verify(() -> ApiEvents.countdown(arena, 1));
        verify(arena, never()).start();
        verify(arena).setPhaseTime(1);

        tick.run();
        verify(arena).vetoStart(false, GameStartingEvent.Stage.START);
        verify(arena).start();
        apiEvents.verify(() -> ApiEvents.countdown(any(), eq(0)), never());
        assertEquals(0, timer.getLeft());
    }

    @Test
    void aVetoedStartDoesNotStartTheGame() {
        when(arena.vetoStart(false, GameStartingEvent.Stage.START)).thenReturn(true);
        started(1);

        tick.run();
        tick.run();

        verify(arena).vetoStart(false, GameStartingEvent.Stage.START);
        verify(arena, never()).start();
    }

    @Test
    void settingTheCountdownJumpsTheTimer() {
        CountdownTimer timer = started(30);
        tick.run();
        assertEquals(29, timer.getLeft());

        timer.setLeft(2);
        tick.run();
        apiEvents.verify(() -> ApiEvents.countdown(arena, 2));
        tick.run();
        apiEvents.verify(() -> ApiEvents.countdown(arena, 1));
        tick.run();
        verify(arena).start();
    }

    @Test
    void aListenerThatChangesTheCountdownWinsOverTheTick() {
        CountdownTimer timer = started(30);
        apiEvents.when(() -> ApiEvents.countdown(arena, 30)).thenAnswer(inv -> {
            timer.setLeft(10);
            return null;
        });

        tick.run();

        assertEquals(10, timer.getLeft());
    }
}
