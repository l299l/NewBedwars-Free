package com.l299l.newbedwars.arena;

import com.l299l.newbedwars.api.events.GameEndEvent;
import com.l299l.newbedwars.api.events.GameStartingEvent;
import com.l299l.newbedwars.api.events.LeaveReason;
import com.l299l.newbedwars.arena.team.TeamPicks;
import com.l299l.newbedwars.config.lang.MessageKey;
import com.google.gson.JsonObject;
import com.l299l.newbedwars.arena.gamerules.Gamerules;
import com.l299l.newbedwars.arena.generators.Generator;
import com.l299l.newbedwars.arena.generators.GeneratorType;
import com.l299l.newbedwars.arena.generators.leveling.GeneratorLeveling;
import com.l299l.newbedwars.arena.phases.GamePhases;
import com.l299l.newbedwars.arena.phases.Phase;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.arena.setup.Setup;
import com.l299l.newbedwars.arena.shops.TeamShop;
import com.l299l.newbedwars.arena.shops.TeamUpgrades;
import com.l299l.newbedwars.arena.team.Team;
import net.kyori.adventure.text.Component;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.utils.TeamColorId;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.*;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public interface IArena {
    void start();
    void setArenaStarting();
    boolean vetoStart(boolean forced, GameStartingEvent.Stage stage);
    boolean setCountdown(int seconds);
    boolean setPhaseTimeLeft(int seconds);
    boolean hasPhaseTimer();
    List<Phase> getPhaseList();
    int getCurrentPhaseIndex();
    void endGameWithWinner(Team winner);
    boolean movePlayerToTeam(Player player, Team team);
    boolean eliminatePlayer(UUID player);
    boolean respawnNow(Player player);
    boolean forfeitRejoinSlot(UUID player);
    default Collection<GamePlayer> getFinishedPlayers() {
        return List.of();
    }
    void stop();

    void discardDisplay();
    void forceShutdown();
    boolean rollback();
    List<String> getLoadProblems();
    JsonObject getExtra();
    void setExtra(JsonObject extra);
    JsonObject getUnknownFields();
    void setUnknownFields(JsonObject unknownFields);
    void setUnresolvedIds(String gamePhasesId, String generatorsLevelingId);
    int getGameTime();
    void upgradeGenerators(GeneratorType type, Integer level);
    boolean join(Player player);
    boolean joinParty(List<Player> partyMembers);
    boolean rejoin(Player player);
    void leave(Player player, LeaveReason reason);

    default void leave(Player player) {
        leave(player, LeaveReason.OTHER);
    }
    boolean isPlayerInArena(Player player);
    Set<UUID> getPlayers();
    int getActivePlayerCount();
    GamePlayer getPlayer(UUID player);
    void killPlayer(Player player);

    boolean ensureRespawning(Player player);
    void cancelStart();
    boolean forfeitRejoin(Player player);
    void broadcast(String message);
    void broadcast(MessageKey key, Function<Player, RenderContext> context);
    default void broadcast(MessageKey key) {
        broadcast(key.name());
    }
    void broadcastTitle(String title, String subtitle, Integer fadeIn, Integer stay, Integer fadeOut);
    World getArenaWorld();
    void enable();
    void disable();
    void setGamePhases(GamePhases gamePhases);

    default void refreshScoreboard(Player player) {
    }

    default String getCurrentScoreboardId(Player player) {
        return null;
    }

    default Map<String, String> getScoreboardIds() {
        return Map.of();
    }

    default void setScoreboardIds(Map<String, String> ids) {
    }

    default String getTablistId() {
        return null;
    }

    default void setTablistId(String id) {
    }

    default String getGamePhasesId() {
        return null;
    }

    default String getGeneratorsLevelingId() {
        return getGeneratorsLeveling() != null ? getGeneratorsLeveling().getId() : null;
    }
    String getNextGamePhase();
    String getCurrentGamePhase();
    void nextPhase();
    void advancePhase();
    int getPhaseTime();
    default int getPhaseDuration() {
        return 0;
    }
    default long getGameStartMillis() {
        return 0;
    }
    void setPhaseTime(int time);
    boolean isEnabled();
    boolean canBeEnabled();
    GameStatus status();
    int getMinPlayers();
    Gamerules getGamerules();

    TeamPicks getTeamPicks();

    List<Player> pickGroup(Player picker);

    void onTeamPicksChanged();
    GeneratorLeveling getGeneratorsLeveling();
    void setGeneratorsLeveling(GeneratorLeveling generatorLeveling);
    void setGamerules(Gamerules gamerules);
    Map<String, Team> getTeams();
    int getMaxInTeam();
    default int getMaxPlayers() {
        return getTeams().size() * getMaxInTeam();
    }
    List<Generator> getGenerators();
    void addGenerator(Generator generator);
    Generator removeGenerator(int index);
    boolean removeTeam(String name);
    ArrayList<Player> getSpectators();
    void addSpectator(Player player, boolean canExit);
    boolean joinAsSpectator(Player player);
    void createTeam(String name, TeamColorId color);
    Team getTeam(String name);
    Team getTeam(Player player);
    default Component coloredName(Player player) {
        Team team = getTeam(player);
        return team == null ? Component.text(player.getName()) : team.coloredName(player.getName());
    }
    List<TeamShop> getTeamShops();
    List<TeamUpgrades> getTeamUpgrades();
    Team getTeamByBed(Location bed);
    void changeSetup(Setup setup);
    Setup getSetupMode();
    default Map<UUID, Long> getRejoinSlots() {
        return Map.of();
    }
    ArrayList<UUID> getPlayersOnSetup();

    default Location getSetupSpawn() {
        return new Location(getArenaWorld(), 0, 100, 0);
    }
    String getArenaName();
    void setMaxInTeam(int max);
    void setMinPlayers(int min);
    void setWaitingPos1(Location waitingPos1);
    void setWaitingPos2(Location waitingPos2);
    void setWaitingSpawn(Location waitingSpawn);
    void setWaitingTime(int time);
    void setRespawnTime(int time);
    Location getWaitingSpawn();
    int getWaitingTime();
    Location getWaitingPos1();
    Location getWaitingPos2();
    void setQuickVoidY(int y);

    default void clearQuickVoidY() {}
    Integer getQuickVoidY();
    void bedDestruction();
    boolean destroyBed(Team team);
    boolean eliminateTeam(Team team);
    void endGame(String criteria);
    void endGameByAdmin();
    void abortGame(GameEndEvent.Reason reason);
    boolean isStatsRecorded();
    void setStatsRecorded(Plugin owner, boolean recorded);
    void releaseStatsOptOut(Plugin owner);
    int getRespawnTime();
    boolean isInTeamBase(Location loc);
    boolean isNearIslandGenerator(Location loc);
    void removePlacedBlock(Location loc);
    void enderDragonEnd();
    void enderDragonStart();
    void disableRegeneration();
    void disableTeamsForge();
    void addPlacedBlock(Location loc);
    boolean isPlacedBlock(Location loc);
    void clearPlacedBlocks();
    void addBlastProtBlock(Location loc);
    boolean isBlastProtBlock(Location loc);
    void removeBlastProtBlock(Location loc);
    String toJson();
    String getResourcePackUrl();
    void setResourcePackUrl(String url);
    String getResourcePackHash();
    void setResourcePackHash(String hash);
    String getShopGuiId();
    void setShopGuiId(String id);
    String getUpgradeGuiId();
    void setUpgradeGuiId(String id);
}
