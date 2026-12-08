package com.l299l.newbedwars.config.properties;

import java.util.Map;

public record GameMode(String id, String generators, String gamePhases, String shopGui, String upgradeGui,
                       int maxInTeam, int teams, String tablist, Map<String, String> scoreboards) {
    public GameMode {
        scoreboards = scoreboards == null ? Map.of() : Map.copyOf(scoreboards);
    }

    public GameMode(String id, String generators, String gamePhases, String shopGui, String upgradeGui,
                    int maxInTeam, int teams, String tablist) {
        this(id, generators, gamePhases, shopGui, upgradeGui, maxInTeam, teams, tablist, Map.of());
    }

    public GameMode(String id, String generators, String gamePhases, String shopGui, String upgradeGui,
                    int maxInTeam, int teams) {
        this(id, generators, gamePhases, shopGui, upgradeGui, maxInTeam, teams, null, Map.of());
    }
}
