package com.l299l.newbedwars.apiimpl.view;

import com.l299l.newbedwars.apiimpl.ApiPersistence;
import com.l299l.newbedwars.api.view.ArenaState;
import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.ExtraData;
import com.l299l.newbedwars.api.view.GeneratorView;
import com.l299l.newbedwars.api.view.GamePlayerView;
import com.l299l.newbedwars.api.view.TeamView;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.arena.team.Team;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class ApiArena implements ArenaView {
    private final IArena arena;

    public ApiArena(IArena arena) {
        this.arena = arena;
    }

    @Override
    public String getName() {
        return arena.getArenaName();
    }

    @Override
    public Integer getQuickVoidY() {
        return arena.getQuickVoidY();
    }

    @Override
    public List<Player> getSetupPlayers() {
        List<Player> result = new ArrayList<>();
        for (UUID id : arena.getPlayersOnSetup()) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) result.add(player);
        }
        return result;
    }

    @Override
    public ArenaState getState() {
        return switch (arena.status()) {
            case waiting -> ArenaState.WAITING;
            case starting -> ArenaState.STARTING;
            case playing -> ArenaState.PLAYING;
            case ending -> ArenaState.ENDING;
            case restarting -> ArenaState.RESTARTING;
        };
    }

    @Override
    public boolean isEnabled() {
        return arena.isEnabled();
    }

    @Override
    public World getWorld() {
        return arena.getArenaWorld();
    }

    @Override
    public int getMinPlayers() {
        return arena.getMinPlayers();
    }

    @Override
    public int getMaxInTeam() {
        return arena.getMaxInTeam();
    }

    @Override
    public List<Player> getPlayers() {
        List<Player> result = new ArrayList<>();
        for (UUID id : arena.getPlayers()) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) result.add(player);
        }
        return result;
    }

    @Override
    public List<Player> getSpectators() {
        return new ArrayList<>(arena.getSpectators());
    }

    @Override
    public List<TeamView> getTeams() {
        List<TeamView> result = new ArrayList<>();
        for (Team team : arena.getTeams().values()) result.add(new ApiTeam(team));
        return result;
    }

    @Override
    public Optional<TeamView> getTeam(String name) {
        Team team = arena.getTeam(name);
        return team == null ? Optional.empty() : Optional.of(new ApiTeam(team));
    }

    @Override
    public Optional<GamePlayerView> getGamePlayer(UUID player) {
        GamePlayer gamePlayer = arena.getPlayer(player);
        return gamePlayer == null ? Optional.empty() : Optional.of(new ApiGamePlayer(gamePlayer));
    }

    @Override
    public String getCurrentPhase() {
        String current = arena.getCurrentGamePhase();
        return current == null || current.isEmpty() ? null : current;
    }

    @Override
    public int getGameTime() {
        return arena.getGameTime();
    }

    @Override
    public String getNextPhase() {
        String next = arena.getNextGamePhase();
        return next == null || next.isEmpty() ? null : next;
    }

    @Override
    public int getPhaseTimeLeft() {
        String current = arena.getCurrentGamePhase();
        if (arena.status() != GameStatus.playing || current == null || current.isEmpty()) return -1;
        return Math.max(0, arena.getPhaseTime());
    }

    @Override
    public String getShopGui() {
        return arena.getShopGuiId();
    }

    @Override
    public String getUpgradeGui() {
        return arena.getUpgradeGuiId();
    }

    @Override
    public List<GeneratorView> getGenerators() {
        List<GeneratorView> result = new ArrayList<>();
        for (var generator : arena.getGenerators()) result.add(new ApiGenerator(generator));
        return result;
    }

    @Override
    public List<String> getLoadProblems() {
        return List.copyOf(arena.getLoadProblems());
    }

    @Override
    public int getMaxPlayers() {
        return arena.getMaxPlayers();
    }

    @Override
    public boolean isSpectator(Player player) {
        return player != null && arena.getSpectators().contains(player);
    }

    @Override
    public List<String> getCustomGeneratorIds() {
        if (arena.getGeneratorsLeveling() == null) return List.of();
        List<String> ids = new ArrayList<>();
        for (var custom : arena.getGeneratorsLeveling().getCustomGenerators().values()) ids.add(custom.id());
        return ids;
    }

    @Override
    public String getGeneratorConfig() {
        return arena.getGeneratorsLevelingId();
    }

    @Override
    public String getTablist() {
        return arena.getTablistId();
    }

    @Override
    public String getGamePhases() {
        return arena.getGamePhasesId();
    }

    @Override
    public ExtraData getExtra(Plugin owner) {
        return new ApiExtra(arena::getExtra, owner.getName(), () -> ApiPersistence.requestSave(arena));
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ApiArena other && other.arena == arena;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(arena);
    }
}
