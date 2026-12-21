package com.l299l.newbedwars.events.gameplay;

import com.l299l.newbedwars.NewBedwars;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CombatTrackerTest {
    private final UUID victim = UUID.randomUUID();
    private final UUID attacker = UUID.randomUUID();
    private MockedStatic<Bukkit> bukkit;
    private BukkitScheduler scheduler;
    private BukkitTask task;

    @BeforeEach
    void setUp() {
        NewBedwars.plugin = mock(NewBedwars.class);
        scheduler = mock(BukkitScheduler.class);
        task = mock(BukkitTask.class);
        when(scheduler.runTaskLater(any(), any(Runnable.class), anyLong())).thenReturn(task);
        bukkit = mockStatic(Bukkit.class);
        bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
    }

    @AfterEach
    void tearDown() {
        bukkit.close();
        NewBedwars.plugin = null;
    }

    @Test
    void lastHitIsForgottenAfterTheTimer() {
        CombatTracker combat = new CombatTracker();
        combat.record(victim, attacker, true);
        assertEquals(attacker, combat.lastAttacker(victim));

        ArgumentCaptor<Runnable> clear = ArgumentCaptor.forClass(Runnable.class);
        verify(scheduler).runTaskLater(any(), clear.capture(), eq(200L));
        clear.getValue().run();
        assertNull(combat.lastAttacker(victim));
        assertFalse(combat.takeMobHit(victim));
    }

    @Test
    void aPlayerHitReplacesTheMobFlagAndTheTimer() {
        CombatTracker combat = new CombatTracker();
        combat.record(victim, attacker, true);
        combat.record(victim, attacker, false);
        verify(task).cancel();
        assertFalse(combat.takeMobHit(victim));
    }

    @Test
    void takeMethodsReturnOnce() {
        CombatTracker combat = new CombatTracker();
        Location ground = new Location(null, 1, 2, 3);
        combat.setGround(victim, ground);
        combat.markVoidDeath(victim);
        assertSame(ground, combat.takeGround(victim));
        assertNull(combat.takeGround(victim));
        assertTrue(combat.takeVoidDeath(victim));
        assertFalse(combat.takeVoidDeath(victim));
    }

    @Test
    void forgetClearsEverything() {
        CombatTracker combat = new CombatTracker();
        combat.record(victim, attacker, true);
        combat.markVoidDeath(victim);
        combat.setGround(victim, new Location(null, 0, 0, 0));
        combat.forget(victim);
        verify(task).cancel();
        assertNull(combat.lastAttacker(victim));
        assertFalse(combat.takeMobHit(victim));
        assertFalse(combat.takeVoidDeath(victim));
        assertNull(combat.takeGround(victim));
    }

    @Test
    void assistersAreTheOtherPlayersWhoHitInTheLastTenSecondsMostRecentFirst() {
        long[] now = {1_000L};
        CombatTracker combat = new CombatTracker(() -> now[0]);
        UUID helper = UUID.randomUUID();
        UUID late = UUID.randomUUID();
        UUID old = UUID.randomUUID();
        combat.record(victim, old, false);
        now[0] += 5_000L;
        combat.record(victim, helper, false);
        now[0] += 1_000L;
        combat.record(victim, attacker, false);
        now[0] += 1_000L;
        combat.record(victim, late, false);
        now[0] += 4_500L;
        assertEquals(List.of(late, helper), combat.assisters(victim, attacker));
    }

    @Test
    void theAssistWindowIsTenSecondsAndEndsExactlyThere() {
        long[] now = {0L};
        CombatTracker combat = new CombatTracker(() -> now[0]);
        combat.record(victim, attacker, false);
        now[0] = 10_000L;
        assertEquals(List.of(attacker), combat.assisters(victim, null));
        now[0] = 10_001L;
        assertEquals(List.of(), combat.assisters(victim, null));
    }

    @Test
    void theKillerAndTheVictimAreNeverAssisters() {
        CombatTracker combat = new CombatTracker(() -> 0L);
        combat.record(victim, attacker, false);
        assertEquals(List.of(), combat.assisters(victim, attacker));
        assertEquals(List.of(), combat.assisters(UUID.randomUUID(), null));
    }

    @Test
    void aSecondHitByTheSamePlayerRefreshesHisTime() {
        long[] now = {0L};
        CombatTracker combat = new CombatTracker(() -> now[0]);
        combat.record(victim, attacker, false);
        now[0] = 9_000L;
        combat.record(victim, attacker, false);
        now[0] = 15_000L;
        assertEquals(List.of(attacker), combat.assisters(victim, null));
    }

    @Test
    void clearingOrForgettingAVictimEndsTheirAssists() {
        CombatTracker combat = new CombatTracker(() -> 0L);
        combat.record(victim, attacker, false);
        combat.clearAttacker(victim);
        assertEquals(List.of(), combat.assisters(victim, null));
        combat.record(victim, attacker, false);
        combat.forget(victim);
        assertEquals(List.of(), combat.assisters(victim, null));
    }

    @Test
    void theClearTimerDropsTheHitsToo() {
        CombatTracker combat = new CombatTracker(() -> 0L);
        combat.record(victim, attacker, false);
        ArgumentCaptor<Runnable> clear = ArgumentCaptor.forClass(Runnable.class);
        verify(scheduler).runTaskLater(any(), clear.capture(), eq(200L));
        clear.getValue().run();
        assertEquals(List.of(), combat.assisters(victim, null));
    }
}
