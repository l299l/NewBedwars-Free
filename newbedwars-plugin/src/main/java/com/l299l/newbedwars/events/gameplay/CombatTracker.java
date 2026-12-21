package com.l299l.newbedwars.events.gameplay;

import com.l299l.newbedwars.NewBedwars;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;

public class CombatTracker {

    private static final long ATTACKER_TICKS = 200L;
    static final long ASSIST_MILLIS = 10_000L;

    private final Map<UUID, UUID> lastAttacker = new HashMap<>();
    private final Map<UUID, BukkitTask> clearTasks = new HashMap<>();
    private final Map<UUID, Map<UUID, Long>> hits = new HashMap<>();
    private final LongSupplier clock;

    private final Set<UUID> lastHitByMob = new HashSet<>();
    private final Set<UUID> quickVoidDeaths = new HashSet<>();
    private final Map<UUID, Location> lastGround = new HashMap<>();

    public CombatTracker() {
        this(System::currentTimeMillis);
    }

    CombatTracker(LongSupplier clock) {
        this.clock = clock;
    }

    public void record(UUID victimId, UUID attackerId, boolean byMob) {
        lastAttacker.put(victimId, attackerId);
        hits.computeIfAbsent(victimId, id -> new HashMap<>()).put(attackerId, clock.getAsLong());
        if (byMob) lastHitByMob.add(victimId);
        else lastHitByMob.remove(victimId);
        BukkitTask prev = clearTasks.remove(victimId);
        if (prev != null) prev.cancel();
        clearTasks.put(victimId, Bukkit.getScheduler().runTaskLater(NewBedwars.plugin, () -> {
            lastAttacker.remove(victimId);
            lastHitByMob.remove(victimId);
            hits.remove(victimId);
            clearTasks.remove(victimId);
        }, ATTACKER_TICKS));
    }

    public List<UUID> assisters(UUID victimId, UUID killerId) {
        Map<UUID, Long> byAttacker = hits.get(victimId);
        if (byAttacker == null) return List.of();
        long now = clock.getAsLong();
        List<Map.Entry<UUID, Long>> recent = new ArrayList<>();
        for (Map.Entry<UUID, Long> hit : byAttacker.entrySet()) {
            if (hit.getKey().equals(killerId) || hit.getKey().equals(victimId)) continue;
            if (now - hit.getValue() <= ASSIST_MILLIS) recent.add(hit);
        }
        recent.sort(Map.Entry.<UUID, Long>comparingByValue().reversed());
        List<UUID> result = new ArrayList<>(recent.size());
        for (Map.Entry<UUID, Long> hit : recent) result.add(hit.getKey());
        return result;
    }

    public UUID lastAttacker(UUID victimId) {
        return lastAttacker.get(victimId);
    }

    public boolean takeMobHit(UUID victimId) {
        return lastHitByMob.remove(victimId);
    }

    public void markVoidDeath(UUID id) {
        quickVoidDeaths.add(id);
    }

    public boolean takeVoidDeath(UUID id) {
        return quickVoidDeaths.remove(id);
    }

    public void setGround(UUID id, Location location) {
        lastGround.put(id, location);
    }

    public Location takeGround(UUID id) {
        return lastGround.remove(id);
    }

    public void clearAttacker(UUID id) {
        hits.remove(id);
        lastAttacker.remove(id);
        lastHitByMob.remove(id);
        BukkitTask clearTask = clearTasks.remove(id);
        if (clearTask != null) clearTask.cancel();
    }

    public void forget(UUID id) {
        hits.remove(id);
        lastAttacker.remove(id);
        lastHitByMob.remove(id);
        BukkitTask clearTask = clearTasks.remove(id);
        if (clearTask != null) clearTask.cancel();
        quickVoidDeaths.remove(id);
        lastGround.remove(id);
    }
}
