package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Fired after an arena was created while the server runs: by {@code /bw arena create}, or by a successful copy or
 * import. Not fired for arenas that are loaded at startup, on reload or after a restore or map reset. It can't be
 * cancelled.
 *
 * @since 3.0.0
 */
public class ArenaCreatedEvent extends ArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public ArenaCreatedEvent(@NotNull ArenaView arena) {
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
