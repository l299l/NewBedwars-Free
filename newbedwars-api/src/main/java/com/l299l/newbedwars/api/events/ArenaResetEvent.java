package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/** Fired twice per map reset: before it starts and after the arena world is ready again. */
public class ArenaResetEvent extends ArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Stage stage;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public ArenaResetEvent(@NotNull ArenaView arena, @NotNull Stage stage) {
        super(arena);
        this.stage = stage;
    }

    public @NotNull Stage getStage() {
        return stage;
    }

    public enum Stage {
        /** The reset is about to start. The arena world is still the old one. */
        PRE,
        /** The map is restored and the arena world is ready again. */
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
