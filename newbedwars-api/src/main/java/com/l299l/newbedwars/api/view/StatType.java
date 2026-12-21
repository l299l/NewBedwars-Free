package com.l299l.newbedwars.api.view;

import org.jetbrains.annotations.NotNull;

/**
 * A player statistic that can be ranked.
 *
 * @since 2.7-beta
 */
public enum StatType {
    WINS,
    LOSSES,
    KILLS,
    DEATHS,
    FINAL_KILLS,
    BEDS_BROKEN,
    GAMES_PLAYED;

    public int of(@NotNull PlayerStatsView stats) {
        switch (this) {
            case WINS: return stats.getWins();
            case LOSSES: return stats.getLosses();
            case KILLS: return stats.getKills();
            case DEATHS: return stats.getDeaths();
            case FINAL_KILLS: return stats.getFinalKills();
            case BEDS_BROKEN: return stats.getBedsBroken();
            default: return stats.getGamesPlayed();
        }
    }
}
