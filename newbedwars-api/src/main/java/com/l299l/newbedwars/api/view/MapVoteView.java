package com.l299l.newbedwars.api.view;

import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * The map vote that runs after a game, shown live.
 *
 * @since 3.0.0
 */
public interface MapVoteView {
    /** The arena whose game ended and whose players vote. */
    @NotNull String getArenaName();

    /**
     * The votes per option that can be voted for right now, counting {@code MapVoteEvent} weights. An option is an
     * arena name, or {@code server/arena} for an arena on another game server.
     *
     * @return a copy
     */
    @NotNull Map<String, Integer> getVotes();

    /** Whether votes are still taken. */
    boolean isOpen();

    /** About when the vote closes, in epoch milliseconds. */
    long getClosesAt();

    /** Whole seconds until {@link #getClosesAt()}, 0 once it passed or the vote closed. */
    default int getSecondsLeft() {
        if (!isOpen()) return 0;
        return (int) Math.max(0, (getClosesAt() - System.currentTimeMillis()) / 1000);
    }
}
