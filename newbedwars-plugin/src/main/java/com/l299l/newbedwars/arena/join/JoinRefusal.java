package com.l299l.newbedwars.arena.join;

import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class JoinRefusal {
    private static final long VALID_MILLIS = 2000;
    private static final Map<UUID, Long> SHOWN = new ConcurrentHashMap<>();

    private JoinRefusal() {}

    public static void shown(UUID player) {
        SHOWN.put(player, System.currentTimeMillis());
    }

    public static boolean take(Player player) {
        return takeAny(List.of(player));
    }

    public static boolean takeAny(Collection<Player> players) {
        long now = System.currentTimeMillis();
        boolean any = false;
        for (Player player : players) {
            Long at = SHOWN.remove(player.getUniqueId());
            if (at != null && now - at <= VALID_MILLIS) any = true;
        }
        return any;
    }
}
