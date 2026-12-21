package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.TeamView;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a team is out of the game because its last player is out.
 *
 * @since 2.7-beta
 */
public class TeamEliminatedEvent extends ArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final TeamView team;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public TeamEliminatedEvent(@NotNull ArenaView arena, @NotNull TeamView team) {
        super(arena);
        this.team = team;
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
