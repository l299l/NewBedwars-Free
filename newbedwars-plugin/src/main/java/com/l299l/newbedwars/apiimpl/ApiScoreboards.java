package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.utils.SafeRead;
import com.l299l.newbedwars.utils.MainThread;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.scoreboard.ScoreboardService;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.scoreboard.ScoreboardManager;
import com.l299l.newbedwars.scoreboard.ScoreboardOverrides;
import com.l299l.newbedwars.apiimpl.adapter.ApiRegistrations;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class ApiScoreboards implements ScoreboardService {
    private final ApiRegistrations registrations;
    private final Set<Plugin> tracked = new HashSet<>();

    public ApiScoreboards(ApiRegistrations registrations) {
        this.registrations = registrations;
    }

    private void track(Plugin owner) {
        boolean first;
        synchronized (tracked) {
            first = tracked.add(owner);
        }
        if (first) {
            registrations.add(owner, () -> {
                synchronized (tracked) {
                    tracked.remove(owner);
                }
                for (UUID id : ScoreboardOverrides.releaseOwner(owner)) {
                    Player player = Bukkit.getPlayer(id);
                    if (player != null) refreshNow(player);
                }
            });
        }
    }

    private static void requireOwner(Plugin owner) {
        if (owner == null) throw new IllegalArgumentException("owner is null");
    }

    private static ScoreboardManager manager() {
        return NewBedwars.plugin == null ? null : NewBedwars.plugin.getScoreboardManager();
    }

    private static IArena membership(Player player) {
        IArena arena = ArenaRegistry.byWorld(player.getWorld());
        if (arena == null) return null;
        return SafeRead.retry(() -> arena.getSpectators().contains(player) || arena.getPlayers().contains(player.getUniqueId()), false) ? arena : null;
    }

    private static void refreshNow(Player player) {
        IArena arena = membership(player);
        if (arena != null) arena.refreshScoreboard(player);
    }

    @Override
    public List<String> getScoreboards() {
        ScoreboardManager manager = manager();
        return manager == null ? List.of() : SafeRead.retry(manager::getIds, List.<String>of());
    }

    @Override
    public boolean isEnabled(String id) {
        ScoreboardManager manager = manager();
        return manager != null && manager.isEnabled(id);
    }

    @Override
    public String getCurrentScoreboard(Player player) {
        if (player == null) return null;
        IArena arena = membership(player);
        return arena == null ? null : arena.getCurrentScoreboardId(player);
    }

    @Override
    public void setPlayerScoreboard(Plugin owner, Player player, String id) {
        MainThread.require("ScoreboardService.setPlayerScoreboard");
        requireOwner(owner);
        if (player == null) throw new IllegalArgumentException("player is null");
        ScoreboardManager manager = manager();
        String found = manager == null ? null : manager.find(id);
        if (found == null) throw new IllegalArgumentException("there is no scoreboard " + id);
        IArena arena = membership(player);
        track(owner);
        ScoreboardOverrides.set(owner, player, found, arena == null ? null : arena.getArenaName());
        refreshNow(player);
    }

    @Override
    public void clearPlayerScoreboard(Plugin owner, Player player) {
        MainThread.require("ScoreboardService.clearPlayerScoreboard");
        requireOwner(owner);
        if (player != null && ScoreboardOverrides.clear(owner, player)) refreshNow(player);
    }

    @Override
    public void hide(Plugin owner, Player player) {
        MainThread.require("ScoreboardService.hide");
        requireOwner(owner);
        if (player == null) return;
        track(owner);
        ScoreboardOverrides.hide(owner, player);
        refreshNow(player);
    }

    @Override
    public void show(Plugin owner, Player player) {
        MainThread.require("ScoreboardService.show");
        requireOwner(owner);
        if (player != null && ScoreboardOverrides.unhide(owner, player)) refreshNow(player);
    }

    @Override
    public void refresh(Player player) {
        MainThread.require("ScoreboardService.refresh");
        if (player != null) refreshNow(player);
    }
}
