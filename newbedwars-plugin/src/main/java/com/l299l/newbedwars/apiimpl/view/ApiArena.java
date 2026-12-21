package com.l299l.newbedwars.apiimpl.view;

import com.l299l.newbedwars.apiimpl.ApiPersistence;
import com.l299l.newbedwars.api.view.ArenaState;
import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.ExtraData;
import com.l299l.newbedwars.api.mode.PhaseInfo;
import com.l299l.newbedwars.api.view.Gamerule;
import com.l299l.newbedwars.api.view.GeneratorView;
import com.l299l.newbedwars.api.view.Region;
import com.l299l.newbedwars.api.view.GamePlayerView;
import com.l299l.newbedwars.api.view.TeamView;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.BuildRules;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.gamerules.Gamerules;
import com.l299l.newbedwars.arena.phases.Phase;
import com.l299l.newbedwars.apiimpl.ApiPhases;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.utils.MainThread;
import com.l299l.newbedwars.utils.SafeRead;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
        for (UUID id : SafeRead.copy(arena.getPlayersOnSetup())) {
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
        for (UUID id : SafeRead.copy(arena.getPlayers())) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) result.add(player);
        }
        return result;
    }

    @Override
    public List<Player> getSpectators() {
        return SafeRead.copy(arena.getSpectators());
    }

    @Override
    public List<TeamView> getTeams() {
        List<TeamView> result = new ArrayList<>();
        for (Team team : SafeRead.copy(arena.getTeams().values())) result.add(new ApiTeam(team));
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
        return gamePlayer == null ? Optional.empty() : Optional.of(new ApiGamePlayer(arena, gamePlayer));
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
        for (var generator : SafeRead.copy(arena.getGenerators())) result.add(new ApiGenerator(generator));
        return result;
    }

    @Override
    public List<String> getLoadProblems() {
        return List.copyOf(SafeRead.copy(arena.getLoadProblems()));
    }

    @Override
    public int getMaxPlayers() {
        return arena.getMaxPlayers();
    }

    @Override
    public Optional<TeamView> getTeam(Player player) {
        if (player == null) return Optional.empty();
        return getGamePlayer(player.getUniqueId()).flatMap(GamePlayerView::getTeam);
    }

    @Override
    public boolean isSpectator(Player player) {
        return player != null && SafeRead.retry(() -> arena.getSpectators().contains(player), false);
    }

    @Override
    public List<String> getCustomGeneratorIds() {
        if (arena.getGeneratorsLeveling() == null) return List.of();
        List<String> ids = new ArrayList<>();
        for (var custom : SafeRead.copy(arena.getGeneratorsLeveling().getCustomGenerators().values())) ids.add(custom.id());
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
    public boolean isValid() {
        return ArenaRegistry.byName(arena.getArenaName()) == arena;
    }

    @Override
    public boolean isPlacedBlock(Location location) {
        return arena.isPlacedBlock(location);
    }

    @Override
    public void markPlacedBlock(Location location) {
        MainThread.require("ArenaView.markPlacedBlock");
        arena.addPlacedBlock(location);
    }

    @Override
    public void unmarkPlacedBlock(Location location) {
        MainThread.require("ArenaView.unmarkPlacedBlock");
        arena.removePlacedBlock(location);
    }

    @Override
    public boolean isInTeamBase(Location location) {
        return SafeRead.retry(() -> arena.isInTeamBase(location), false);
    }

    @Override
    public boolean isNearGenerator(Location location) {
        return SafeRead.retry(() -> arena.isNearIslandGenerator(location), false);
    }

    @Override
    public boolean canBuild(Player player, Location location) {
        return SafeRead.retry(() -> BuildRules.canBuild(arena, player, location), false);
    }

    @Override
    public boolean isStatsRecorded() {
        return arena.isStatsRecorded();
    }

    @Override
    public void setStatsRecorded(Plugin owner, boolean recorded) {
        MainThread.require("ArenaView.setStatsRecorded");
        arena.setStatsRecorded(owner, recorded);
    }

    @Override
    public boolean getGamerule(Gamerule rule) {
        Gamerules rules = arena.getGamerules();
        Boolean value = rules == null || rule == null ? null : rules.get(rule.getKey());
        return value != null && value;
    }

    @Override
    public Map<Gamerule, Boolean> getGamerules() {
        Map<Gamerule, Boolean> result = new EnumMap<>(Gamerule.class);
        for (Gamerule rule : Gamerule.values()) result.put(rule, getGamerule(rule));
        return result;
    }

    @Override
    public int getCountdown() {
        if (arena.status() != GameStatus.starting) return -1;
        return Math.max(0, arena.getPhaseTime());
    }

    @Override
    public Optional<Location> getWaitingSpawn() {
        Location spawn = arena.getWaitingSpawn();
        return spawn == null ? Optional.empty() : Optional.of(spawn.clone());
    }

    @Override
    public Optional<Region> getWaitingRegion() {
        Location first = arena.getWaitingPos1();
        Location second = arena.getWaitingPos2();
        return first == null || second == null ? Optional.empty() : Optional.of(new Region(first, second));
    }

    @Override
    public int getWaitingTime() {
        return arena.getWaitingTime();
    }

    @Override
    public int getRespawnTime() {
        return arena.getRespawnTime();
    }

    @Override
    public int getPhaseDuration() {
        String current = arena.getCurrentGamePhase();
        if (arena.status() != GameStatus.playing || current == null || current.isEmpty()) return -1;
        return arena.getPhaseDuration();
    }

    @Override
    public List<PhaseInfo> getUpcomingPhases() {
        List<Phase> phases = SafeRead.copy(arena.getPhaseList());
        int from = arena.status() == GameStatus.waiting || arena.status() == GameStatus.starting
                || arena.status() == GameStatus.restarting ? 0 : arena.getCurrentPhaseIndex() + 1;
        List<PhaseInfo> result = new ArrayList<>();
        for (int i = Math.max(0, from); i < phases.size(); i++) result.add(ApiPhases.info(phases.get(i)));
        return result;
    }

    @Override
    public long getGameStartMillis() {
        return arena.getGameStartMillis();
    }

    @Override
    public Map<String, String> getScoreboardIds() {
        Map<String, String> ids = arena.getScoreboardIds();
        return ids == null ? Map.of() : SafeRead.retry(() -> Map.copyOf(ids), Map.of());
    }

    @Override
    public List<UUID> getRejoinPlayers() {
        Map<UUID, Long> slots = arena.getRejoinSlots();
        return slots == null ? List.of() : SafeRead.retry(() -> List.copyOf(slots.keySet()), List.of());
    }

    @Override
    public List<GamePlayerView> getGamePlayers() {
        Map<UUID, GamePlayerView> result = new LinkedHashMap<>();
        for (UUID id : SafeRead.copy(arena.getPlayers())) {
            GamePlayer gamePlayer = arena.getPlayer(id);
            if (gamePlayer != null) result.put(id, new ApiGamePlayer(arena, gamePlayer));
        }
        Collection<GamePlayer> finished = arena.getFinishedPlayers();
        for (GamePlayer gamePlayer : SafeRead.copy(finished == null ? List.<GamePlayer>of() : finished)) {
            result.putIfAbsent(gamePlayer.getPlayer().getUniqueId(), new ApiGamePlayer(arena, gamePlayer));
        }
        return new ArrayList<>(result.values());
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ApiArena other && other.arena.getArenaName().equals(arena.getArenaName());
    }

    @Override
    public int hashCode() {
        return arena.getArenaName().hashCode();
    }

    @Override
    public String toString() {
        return "ArenaView[" + arena.getArenaName() + "]";
    }
}
