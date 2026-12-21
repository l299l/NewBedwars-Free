package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Fired at the game start after every player was put into a team, before the players are teleported to
 * their team spawns and before {@link GameStartEvent}. {@code getArena().getTeams()} shows the teams with their players.
 *
 * @since 2.8-beta
 */
public class TeamsAssignedEvent extends ArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public TeamsAssignedEvent(@NotNull ArenaView arena) {
        super(arena);
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
