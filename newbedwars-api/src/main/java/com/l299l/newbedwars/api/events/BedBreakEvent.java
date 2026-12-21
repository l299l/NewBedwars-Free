package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.TeamView;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Fired before an enemy bed is destroyed. Cancelling it leaves the bed intact. */
public class BedBreakEvent extends CancellableArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final TeamView team;
    private final Player breaker;
    private final Location location;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public BedBreakEvent(@NotNull ArenaView arena, @NotNull TeamView team, @Nullable Player breaker,
                         @NotNull Location location) {
        super(arena);
        this.team = team;
        this.breaker = breaker;
        this.location = location.clone();
    }

    public @NotNull TeamView getTeam() {
        return team;
    }

    /** The player who broke the bed; null when it was destroyed through {@code GameControl#destroyBed} (from 2.8-beta). */
    public @Nullable Player getBreaker() {
        return breaker;
    }

    /**
     * A copy of the location NewBedwars stores for the team's bed (one of its two blocks); the same whether a
     * player broke it or {@code GameControl#destroyBed} did.
     *
     * @since 3.0.0
     */
    public @NotNull Location getLocation() {
        return location.clone();
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
