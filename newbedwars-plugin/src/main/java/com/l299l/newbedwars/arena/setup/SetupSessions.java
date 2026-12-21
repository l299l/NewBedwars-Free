package com.l299l.newbedwars.arena.setup;

import com.l299l.newbedwars.api.events.ArenaSetupEvent;
import com.l299l.newbedwars.apiimpl.ApiEvents;
import com.l299l.newbedwars.arena.IArena;
import org.bukkit.entity.Player;

public final class SetupSessions {
    private SetupSessions() {}

    public static void enter(IArena arena, Player player) {
        if (arena.getPlayersOnSetup().contains(player.getUniqueId())) return;
        arena.getPlayersOnSetup().add(player.getUniqueId());
        ApiEvents.arenaSetup(arena, player, ArenaSetupEvent.Stage.START);
    }

    public static void leave(IArena arena, Player player) {
        if (arena.getPlayersOnSetup().remove(player.getUniqueId())) {
            ApiEvents.arenaSetup(arena, player, ArenaSetupEvent.Stage.FINISH);
        }
    }
}
