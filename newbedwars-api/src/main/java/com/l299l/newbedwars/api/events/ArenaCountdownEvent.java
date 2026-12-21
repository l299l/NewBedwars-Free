package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Fired every second while an arena counts down to the game start ({@code STARTING}), before the title, chat
 * message and sound of that second. {@link #getSecondsLeft()} is the number shown to the players; the game starts
 * when the countdown passes 0. Not cancellable: veto the start with {@link GameStartingEvent}.
 *
 * @since 3.0.0
 */
public class ArenaCountdownEvent extends ArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final int secondsLeft;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public ArenaCountdownEvent(@NotNull ArenaView arena, int secondsLeft) {
        super(arena);
        this.secondsLeft = secondsLeft;
    }

    /** Seconds until the game starts, at least 1. */
    public int getSecondsLeft() {
        return secondsLeft;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
