package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.TeamView;
import java.util.List;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when the bed destruction phase destroys the remaining beds. Beds broken by players fire
 * {@link BedBreakEvent} instead.
 *
 * @since 2.7-beta
 */
public class BedsDestroyedEvent extends ArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final List<TeamView> teams;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public BedsDestroyedEvent(@NotNull ArenaView arena, @NotNull List<TeamView> teams) {
        super(arena);
        this.teams = teams;
    }

    /** The teams whose bed was still standing. */
    public @NotNull List<TeamView> getTeams() {
        return teams;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
