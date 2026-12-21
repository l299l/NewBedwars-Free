package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Fired after an arena was deleted (command, menu, panel or
 * {@link com.l299l.newbedwars.api.maintenance.ArenaMaintenance#delete}), also when some of its files could not be
 * removed. The arena no longer exists: {@link #getArena()} only still answers its name and other last values, and
 * {@link ArenaView#isValid()} is {@code false}. It can't be cancelled.
 *
 * @since 3.0.0
 */
public class ArenaDeletedEvent extends ArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public ArenaDeletedEvent(@NotNull ArenaView arena) {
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
