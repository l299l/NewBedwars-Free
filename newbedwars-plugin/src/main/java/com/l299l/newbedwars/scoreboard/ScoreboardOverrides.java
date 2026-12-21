package com.l299l.newbedwars.scoreboard;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ScoreboardOverrides {
    private record OwnedOverride(String id, String arena, Plugin owner) {
    }

    private static final Map<UUID, OwnedOverride> OVERRIDES = new ConcurrentHashMap<>();
    private static final Map<UUID, Set<Plugin>> HIDDEN = new ConcurrentHashMap<>();

    private ScoreboardOverrides() {
    }

    public static void set(Plugin owner, Player player, String id, String arenaName) {
        OVERRIDES.put(player.getUniqueId(), new OwnedOverride(id, arenaName, owner));
    }

    public static boolean clear(Plugin owner, Player player) {
        boolean[] removed = {false};
        OVERRIDES.computeIfPresent(player.getUniqueId(), (uuid, value) -> {
            if (!Objects.equals(value.owner(), owner)) return value;
            removed[0] = true;
            return null;
        });
        return removed[0];
    }

    public static String get(Player player, String arenaName) {
        OwnedOverride value = OVERRIDES.get(player.getUniqueId());
        if (value == null) return null;
        if (!Objects.equals(value.arena(), arenaName)) {
            OVERRIDES.remove(player.getUniqueId(), value);
            return null;
        }
        return value.id();
    }

    public static void hide(Plugin owner, Player player) {
        HIDDEN.computeIfAbsent(player.getUniqueId(), id -> ConcurrentHashMap.newKeySet()).add(owner);
    }

    public static boolean unhide(Plugin owner, Player player) {
        boolean[] removed = {false};
        HIDDEN.computeIfPresent(player.getUniqueId(), (uuid, owners) -> {
            removed[0] = owners.remove(owner);
            return owners.isEmpty() ? null : owners;
        });
        return removed[0];
    }

    public static boolean isHidden(Player player) {
        Set<Plugin> owners = HIDDEN.get(player.getUniqueId());
        return owners != null && !owners.isEmpty();
    }

    public static List<UUID> releaseOwner(Plugin owner) {
        List<UUID> affected = new ArrayList<>();
        for (Map.Entry<UUID, OwnedOverride> e : new ArrayList<>(OVERRIDES.entrySet())) {
            if (Objects.equals(e.getValue().owner(), owner) && OVERRIDES.remove(e.getKey(), e.getValue())) {
                affected.add(e.getKey());
            }
        }
        for (UUID id : new ArrayList<>(HIDDEN.keySet())) {
            boolean[] removed = {false};
            HIDDEN.computeIfPresent(id, (uuid, owners) -> {
                removed[0] = owners.remove(owner);
                return owners.isEmpty() ? null : owners;
            });
            if (removed[0] && !affected.contains(id)) affected.add(id);
        }
        return affected;
    }

    public static void forget(Player player) {
        OVERRIDES.remove(player.getUniqueId());
        HIDDEN.remove(player.getUniqueId());
    }

    public static void clearAll() {
        OVERRIDES.clear();
        HIDDEN.clear();
    }
}
