package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Fired twice on the way to a game start, so queue plugins and anti-cheat can delay or veto it. Check
 * {@link #getStage()}:
 * <ul>
 *     <li>{@link Stage#COUNTDOWN}: before the countdown begins (enough players joined, or an admin started it).
 *     Cancelling keeps the arena {@code WAITING}; it is asked again when the next player joins.</li>
 *     <li>{@link Stage#START}: the countdown reached 0 (or an admin forced the start) and the game is about to
 *     start, nothing has changed yet. Cancelling a countdown that ran out returns the arena to {@code WAITING}
 *     ("start cancelled"); cancelling a forced start only refuses it.</li>
 * </ul>
 * {@link #isForced()} is {@code true} when an admin or the API caused it ({@code /bw game start|forcestart},
 * {@code GameControl.start|forceStart}) and {@code false} when the players did.
 *
 * @since 3.0.0
 */
public class GameStartingEvent extends CancellableArenaEvent {
    /** The two moments {@link GameStartingEvent} is fired at. */
    public enum Stage {
        /** The countdown is about to begin. */
        COUNTDOWN,
        /** The countdown ended, the game is about to start. */
        START
    }

    private static final HandlerList HANDLERS = new HandlerList();
    private final boolean forced;
    private final Stage stage;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public GameStartingEvent(@NotNull ArenaView arena, boolean forced, @NotNull Stage stage) {
        super(arena);
        this.forced = forced;
        this.stage = stage;
    }

    /** Whether an admin or the API caused this start. */
    public boolean isForced() {
        return forced;
    }

    public @NotNull Stage getStage() {
        return stage;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
