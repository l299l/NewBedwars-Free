package com.l299l.newbedwars.api.events;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Fired twice around {@code /bw reload}: before NewBedwars shuts the running arenas down and rebuilds everything,
 * and after it is done. {@link com.l299l.newbedwars.api.view.ArenaView}s, {@link com.l299l.newbedwars.api.view.TeamView}s
 * and other views you kept become invalid; look them up again after {@link Stage#POST}. Registrations of addons
 * ({@code register*}) survive a reload and are not repeated. It is not fired when NewBedwars starts.
 *
 * @since 3.0.0
 */
public class NewBedwarsReloadEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Stage stage;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public NewBedwarsReloadEvent(@NotNull Stage stage) {
        this.stage = stage;
    }

    public @NotNull Stage getStage() {
        return stage;
    }

    public enum Stage {
        /** The reload is about to start; arenas and views are still the old ones. */
        PRE,
        /** The reload is done; arenas are the new ones. */
        POST
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
