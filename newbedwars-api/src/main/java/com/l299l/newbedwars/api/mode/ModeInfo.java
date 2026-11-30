package com.l299l.newbedwars.api.mode;

import java.util.Map;

/**
 * A game mode from {@code modes.yml}: the settings {@link ModeService#applyMode} copies into an arena.
 *
 * @param id          mode name, e.g. {@code Squads}
 * @param generators  generator config id, or {@code null} when the mode leaves it unchanged
 * @param gamePhases  phase list id, or {@code null} when the mode leaves it unchanged
 * @param shopGui     shop GUI id, or {@code null} when the mode leaves it unchanged
 * @param upgradeGui  upgrade GUI id, or {@code null} when the mode leaves it unchanged
 * @param maxInTeam   players per team, 0 when the mode leaves it unchanged
 * @param teams       team count the mode is made for (only a hint, never applied), 0 when not set
 * @param builtIn     {@code true} for a mode that ships with NewBedwars
 * @param tablist     tab list layout id, or {@code null} when the mode leaves it unchanged
 * @param scoreboards sidebar ids from {@code scoreboards.yml} per game state ({@code Waiting}, {@code InGame},
 *                    {@code Ending}); a state that is not in the map is left unchanged. Empty for none
 * @since 2.8-beta
 */
public record ModeInfo(String id, String generators, String gamePhases, String shopGui, String upgradeGui,
                       int maxInTeam, int teams, boolean builtIn, String tablist, Map<String, String> scoreboards) {
    public ModeInfo {
        scoreboards = scoreboards == null ? Map.of() : Map.copyOf(scoreboards);
    }

    /**
     * Same as the full constructor with {@code scoreboards} empty.
     *
     * @since 2.8-beta
     */
    public ModeInfo(String id, String generators, String gamePhases, String shopGui, String upgradeGui,
                    int maxInTeam, int teams, boolean builtIn, String tablist) {
        this(id, generators, gamePhases, shopGui, upgradeGui, maxInTeam, teams, builtIn, tablist, Map.of());
    }

    /** Same as the full constructor with {@code tablist = null} and no scoreboards. */
    public ModeInfo(String id, String generators, String gamePhases, String shopGui, String upgradeGui,
                    int maxInTeam, int teams, boolean builtIn) {
        this(id, generators, gamePhases, shopGui, upgradeGui, maxInTeam, teams, builtIn, null, Map.of());
    }

    /**
     * Same as {@link #scoreboards()}.
     *
     * @since 2.9-beta
     */
    public Map<String, String> getScoreboards() {
        return scoreboards;
    }
}
