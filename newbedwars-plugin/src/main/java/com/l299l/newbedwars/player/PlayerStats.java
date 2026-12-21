package com.l299l.newbedwars.player;

import java.util.List;

public record PlayerStats(int wins, int losses, int kills, int deaths, int finalKills, int bedsBroken, int gamesPlayed,
                          int winStreak, int bestWinStreak, long playtimeSeconds, long firstPlayed, long lastPlayed) {

    public static final List<String> COLUMNS = List.of("wins", "losses", "kills", "deaths", "final_kills", "beds_broken",
            "games_played", "win_streak", "best_win_streak", "playtime_seconds", "first_played", "last_played");

    public PlayerStats(int wins, int losses, int kills, int deaths, int finalKills, int bedsBroken, int gamesPlayed) {
        this(wins, losses, kills, deaths, finalKills, bedsBroken, gamesPlayed, 0, 0, 0L, 0L, 0L);
    }

    public static PlayerStats empty() {
        return new PlayerStats(0, 0, 0, 0, 0, 0, 0);
    }

    public static PlayerStats game(int kills, int deaths, int finalKills, int bedsBroken, boolean won,
                                   long playtimeSeconds, long now) {
        int win = won ? 1 : 0;
        return new PlayerStats(win, 1 - win, kills, deaths, finalKills, bedsBroken, 1, win, win,
                playtimeSeconds, now, now);
    }

    public PlayerStats plus(PlayerStats other) {
        int streak = lastPlayed > other.lastPlayed ? winStreak
                : other.lastPlayed > lastPlayed ? other.winStreak : Math.max(winStreak, other.winStreak);
        return sum(other, streak, Math.max(bestWinStreak, other.bestWinStreak),
                earliest(firstPlayed, other.firstPlayed));
    }

    public PlayerStats apply(PlayerStats delta) {
        int streak = delta.lastPlayed == 0 ? winStreak : delta.winStreak > 0 ? winStreak + delta.winStreak : 0;
        return sum(delta, streak, Math.max(bestWinStreak, Math.max(streak, delta.bestWinStreak)),
                firstPlayed != 0 ? firstPlayed : delta.firstPlayed);
    }

    private PlayerStats sum(PlayerStats other, int streak, int best, long first) {
        return new PlayerStats(wins + other.wins, losses + other.losses, kills + other.kills, deaths + other.deaths,
                finalKills + other.finalKills, bedsBroken + other.bedsBroken, gamesPlayed + other.gamesPlayed,
                streak, best, playtimeSeconds + other.playtimeSeconds, first, Math.max(lastPlayed, other.lastPlayed));
    }

    private static long earliest(long a, long b) {
        if (a == 0) return b;
        return b == 0 ? a : Math.min(a, b);
    }

    public static boolean fits(String column, long value) {
        if (value < 0 || !COLUMNS.contains(column)) return false;
        return isLong(column) || value <= Integer.MAX_VALUE;
    }

    public static boolean isLong(String column) {
        return column.equals("playtime_seconds") || column.equals("first_played") || column.equals("last_played");
    }

    public long get(String column) {
        return switch (column) {
            case "wins" -> wins;
            case "losses" -> losses;
            case "kills" -> kills;
            case "deaths" -> deaths;
            case "final_kills" -> finalKills;
            case "beds_broken" -> bedsBroken;
            case "games_played" -> gamesPlayed;
            case "win_streak" -> winStreak;
            case "best_win_streak" -> bestWinStreak;
            case "playtime_seconds" -> playtimeSeconds;
            case "first_played" -> firstPlayed;
            case "last_played" -> lastPlayed;
            default -> throw new IllegalArgumentException("Unknown stat " + column);
        };
    }

    public PlayerStats with(String column, long value) {
        if (!fits(column, value)) throw new IllegalArgumentException("Invalid value for " + column);
        long[] v = new long[COLUMNS.size()];
        for (int i = 0; i < v.length; i++) v[i] = get(COLUMNS.get(i));
        v[COLUMNS.indexOf(column)] = value;
        return new PlayerStats((int) v[0], (int) v[1], (int) v[2], (int) v[3], (int) v[4], (int) v[5], (int) v[6],
                (int) v[7], (int) v[8], v[9], v[10], v[11]);
    }
}
