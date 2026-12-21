package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.TeamView;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Fired after a player respawned at their team spawn (after the respawn countdown), with their armor,
 * permanent items and team upgrades already given back.
 *
 * @since 2.8-beta
 */
public class PlayerRespawnArenaEvent extends ArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final TeamView team;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public PlayerRespawnArenaEvent(@NotNull ArenaView arena, @NotNull Player player, @NotNull TeamView team) {
        super(arena);
        this.player = player;
        this.team = team;
    }

    public @NotNull Player getPlayer() {
        return player;
    }

    public @NotNull TeamView getTeam() {
        return team;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
