package com.l299l.newbedwars.display;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;

import java.util.HashSet;
import java.util.Set;

public final class PlayerBoard {
    private final Player player;
    private final Scoreboard scoreboard;
    private final Scoreboard previous;
    private final Set<String> holders = new HashSet<>();

    PlayerBoard(Player player, Scoreboard scoreboard, Scoreboard previous) {
        this.player = player;
        this.scoreboard = scoreboard;
        this.previous = previous;
    }

    public Player player() {
        return player;
    }

    public Scoreboard scoreboard() {
        return scoreboard;
    }

    public Scoreboard previous() {
        return previous;
    }

    boolean hold(String holder) {
        return holders.add(holder);
    }

    boolean release(String holder) {
        holders.remove(holder);
        return holders.isEmpty();
    }

    public boolean holds(String holder) {
        return holders.contains(holder);
    }

    void restore() {
        if (!player.isOnline() || player.getScoreboard() != scoreboard) return;
        Scoreboard target = previous;
        if (target == null && Bukkit.getScoreboardManager() != null) target = Bukkit.getScoreboardManager().getMainScoreboard();
        if (target != null) player.setScoreboard(target);
    }
}
