package com.l299l.newbedwars.api.view;

import org.jetbrains.annotations.NotNull;

/**
 * One row of a leaderboard: the player's name and all their statistics.
 *
 * @since 2.7-beta
 */
public final class LeaderboardEntry {
    private final String name;
    private final PlayerStatsView stats;

    public LeaderboardEntry(@NotNull String name, @NotNull PlayerStatsView stats) {
        this.name = name;
        this.stats = stats;
    }

    public @NotNull String getName() {
        return name;
    }

    public @NotNull PlayerStatsView getStats() {
        return stats;
    }
}
