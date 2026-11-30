package com.l299l.newbedwars.display;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class PlayerBoards {
    private static final Map<UUID, PlayerBoard> BOARDS = new HashMap<>();

    private PlayerBoards() {
    }

    public static PlayerBoard acquire(Player player, String holder) {
        PlayerBoard board = BOARDS.get(player.getUniqueId());
        if (board == null) {
            ScoreboardManager manager = Bukkit.getScoreboardManager();
            if (manager == null) return null;
            Scoreboard previous = player.getScoreboard();
            board = new PlayerBoard(player, manager.getNewScoreboard(), previous);
            BOARDS.put(player.getUniqueId(), board);
        }
        board.hold(holder);
        if (player.getScoreboard() != board.scoreboard()) player.setScoreboard(board.scoreboard());
        return board;
    }

    public static PlayerBoard get(Player player) {
        return BOARDS.get(player.getUniqueId());
    }

    public static void release(Player player, String holder) {
        PlayerBoard board = BOARDS.get(player.getUniqueId());
        if (board == null) return;
        if (board.release(holder)) {
            BOARDS.remove(player.getUniqueId());
            board.restore();
        }
    }

    public static void prune() {
        Iterator<Map.Entry<UUID, PlayerBoard>> it = BOARDS.entrySet().iterator();
        while (it.hasNext()) {
            if (!it.next().getValue().player().isOnline()) it.remove();
        }
    }

    public static void clear() {
        BOARDS.clear();
    }
}
