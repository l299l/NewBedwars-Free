package com.l299l.newbedwars.api.view;

/** A snapshot of a player's saved stats. It doesn't change when the stats do. */
public interface PlayerStatsView {
    int getWins();

    int getLosses();

    int getKills();

    int getDeaths();

    int getFinalKills();

    int getBedsBroken();

    int getGamesPlayed();

    /**
     * Games won in a row up to the last game.
     *
     * @since 3.0.0
     */
    int getWinStreak();

    /** @since 3.0.0 */
    int getBestWinStreak();

    /**
     * Time spent in running games, added when a game ends.
     *
     * @since 3.0.0
     */
    long getPlaytimeSeconds();

    /**
     * When the first recorded game ended, in epoch milliseconds; 0 if unknown.
     *
     * @since 3.0.0
     */
    long getFirstPlayed();

    /**
     * When the last recorded game ended, in epoch milliseconds; 0 if unknown.
     *
     * @since 3.0.0
     */
    long getLastPlayed();
}
