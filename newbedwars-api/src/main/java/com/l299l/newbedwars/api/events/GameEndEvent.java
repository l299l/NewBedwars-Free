package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.TeamView;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Fired when a game ends, before the winners are announced. The stats of the game are already saved when it
 * fires (unless {@link ArenaView#isStatsRecorded()} is {@code false}), so a handler can't change them; turn
 * recording off earlier with {@link ArenaView#setStatsRecorded}. The arena state is already
 * {@link com.l299l.newbedwars.api.view.ArenaState#ENDING}.
 * <p>
 * It is fired once per game: when it ends by a win, a draw, most kills or an admin stopping it with
 * {@code /bw game stop} ({@link Reason#FORCE_STOP}), and also when a game that is {@code PLAYING} is cut short
 * because the arena is unloaded or deleted ({@link Reason#ARENA_DISABLED}) or the arena is force-stopped, the plugin
 * is reloaded or the server shuts down ({@link Reason#OTHER}). In those cut-short cases there is no winner, the
 * winners list is empty and no stats are saved. A game that is already {@code ENDING} does not fire it again.
 */
public class GameEndEvent extends ArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final TeamView winner;
    private final Reason reason;
    private final List<UUID> winners;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public GameEndEvent(@NotNull ArenaView arena, @Nullable TeamView winner, @NotNull Reason reason,
                        @NotNull List<UUID> winners) {
        super(arena);
        this.winner = winner;
        this.reason = reason;
        this.winners = List.copyOf(winners);
    }

    /** The winning team, or {@code null} for a draw. */
    public @Nullable TeamView getWinner() {
        return winner;
    }

    /** Why the game ended. */
    public @NotNull Reason getReason() {
        return reason;
    }

    /**
     * The players who won: everyone who played for the winning team and did not leave the game, including players
     * who are dead or disconnected but may still rejoin. The same players get a win in the stats. Empty for a
     * draw. Unmodifiable.
     */
    public @NotNull List<UUID> getWinners() {
        return winners;
    }

    public enum Reason {
        /** Only one team was left. */
        WIN,
        /** No team was left, or the game was ended as a draw (the {@code END_GAME} phase action). */
        DRAW,
        /** The game was ended by most kills (the {@code END_GAME:MOST_KILLS} phase action) and one team had most. */
        MOST_KILLS,
        /** An admin or addon stopped the running game ({@code /bw game stop}, {@code GameControl.stop}); it is a draw. */
        FORCE_STOP,
        /** The arena was unloaded or deleted while the game was running. No winner, no stats. */
        ARENA_DISABLED,
        /**
         * The game was cut short by a force-stop of the arena, {@code /bw reload} or a server shutdown (no winner, no
         * stats). Treat unknown values added later like this one.
         */
        OTHER
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
