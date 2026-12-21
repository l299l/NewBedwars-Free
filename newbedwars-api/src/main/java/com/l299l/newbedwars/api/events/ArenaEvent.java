package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import org.bukkit.event.Event;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/** Base of all events that happen inside one arena. */
public abstract class ArenaEvent extends Event {
    private final ArenaView arena;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    protected ArenaEvent(@NotNull ArenaView arena) {
        this.arena = arena;
    }

    public @NotNull ArenaView getArena() {
        return arena;
    }
}
