package com.l299l.newbedwars.arena;

import org.bukkit.Location;
import org.bukkit.entity.Player;

public final class BuildRules {
    private BuildRules() {
    }

    public static boolean isProtected(IArena arena, Location location) {
        return arena.isInTeamBase(location) || arena.isNearIslandGenerator(location);
    }

    public static boolean canBuild(IArena arena, Player player, Location location) {
        return arena.status() == GameStatus.playing
                && arena.isPlayerInArena(player)
                && !arena.getSpectators().contains(player)
                && !isProtected(arena, location);
    }
}
