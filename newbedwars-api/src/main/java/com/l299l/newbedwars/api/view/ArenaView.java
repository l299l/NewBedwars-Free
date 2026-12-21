package com.l299l.newbedwars.api.view;

import com.l299l.newbedwars.api.edit.ArenaEditor;
import com.l299l.newbedwars.api.NewBedwarsAPI;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import com.l299l.newbedwars.api.mode.PhaseInfo;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * A view of an arena. Get one from {@link NewBedwarsAPI} or from an event.
 * <p>
 * <b>Lifetime.</b> A view is a live proxy: it reads the arena when you call a getter, it is not a snapshot. Views
 * are created again for every call and every event, so never compare them with {@code ==}; use
 * {@link #equals(Object)}: two views are equal when they have the same {@link #getName() name}. After the arena was
 * deleted or unloaded, or replaced by {@code /bw reload}, a view you kept is stale: {@link #isValid()} returns
 * {@code false} and the other methods describe a dead arena (or throw). Don't keep views across a
 * {@link com.l299l.newbedwars.api.events.NewBedwarsReloadEvent}; look the arena up again by name. A map reset
 * ({@link com.l299l.newbedwars.api.events.ArenaResetEvent}) keeps the view valid, but replaces the world.
 * <p>
 * <b>Threads.</b> Methods that only read are safe from any thread: they never throw because of the thread, return
 * copies, and may be momentarily stale. The methods that change something ({@link #markPlacedBlock},
 * {@link #unmarkPlacedBlock}, {@link #setStatsRecorded}) must be called on the server main thread and throw
 * {@link IllegalStateException} otherwise.
 */
public interface ArenaView {
    /**
     * Whether this view still describes the arena NewBedwars has loaded under its name: {@code false} after the
     * arena was deleted, unloaded, or replaced by a reload.
     *
     * @since 3.0.0
     */
    boolean isValid();

    @NotNull String getName();

    @NotNull ArenaState getState();

    boolean isEnabled();

    /** The arena's world. It is replaced after every map reset, so don't keep a reference to it. */
    @NotNull World getWorld();

    int getMinPlayers();

    int getMaxInTeam();

    /** Players taking part, without spectators. */
    @NotNull List<Player> getPlayers();

    @NotNull List<Player> getSpectators();

    @NotNull List<TeamView> getTeams();

    @NotNull Optional<TeamView> getTeam(@NotNull String name);

    /**
     * A player who is still in the game (including one who is dead and waiting to respawn, or waiting to rejoin).
     * Empty for a player who is out of the game and for spectators; {@link #getGamePlayers()} also lists those who
     * are out.
     */
    @NotNull Optional<GamePlayerView> getGamePlayer(@NotNull UUID player);

    /** The current phase's name, or {@code null} when no game is running. */
    @Nullable String getCurrentPhase();

    /** Seconds since the game started, 0 when no game is running. */
    int getGameTime();

    /**
     * The next phase's name, or {@code null} when there is none.
     *
     * @since 2.7-beta
     */
    @Nullable String getNextPhase();

    /**
     * Seconds until the current phase ends, or -1 when no phase timer runs.
     *
     * @since 2.7-beta
     */
    int getPhaseTimeLeft();

    /**
     * Id of the GUI the item shop opens, or {@code null} when the arena has none set.
     *
     * @since 2.7-beta
     */
    @Nullable String getShopGui();

    /**
     * Id of the GUI the team upgrade shop opens, or {@code null} when the arena has none set.
     *
     * @since 2.7-beta
     */
    @Nullable String getUpgradeGui();

    /**
     * The Y level below which players die instantly, or {@code null} while it isn't set.
     *
     * @since 2.7-beta
     */
    @Nullable Integer getQuickVoidY();

    /**
     * Online players who are setting this arena up in setup mode.
     *
     * @since 2.7-beta
     */
    @NotNull List<Player> getSetupPlayers();

    /** Diamond and emerald generators, in the order {@link ArenaEditor#removeGenerator} uses. */
    @NotNull List<GeneratorView> getGenerators();

    /** Why the arena was loaded disabled, e.g. broken or missing settings. Empty when it loaded fine. */
    @NotNull List<String> getLoadProblems();

    /**
     * The most players the arena takes: teams times {@link #getMaxInTeam()}.
     *
     * @since 2.8-beta
     */
    default int getMaxPlayers() {
        return getTeams().size() * getMaxInTeam();
    }

    /**
     * The team of a player of this arena; empty for spectators who don't play, for players not in this arena and
     * before the teams are assigned at the game start.
     *
     * @since 2.8-beta
     */
    default @NotNull Optional<TeamView> getTeam(@Nullable Player player) {
        if (player == null) return Optional.empty();
        return getGamePlayer(player.getUniqueId()).flatMap(GamePlayerView::getTeam);
    }

    /**
     * Whether the player is a spectator of this arena: someone who joined to watch, a player who is out of the
     * game, or a player waiting for their respawn.
     *
     * @since 2.8-beta
     */
    default boolean isSpectator(@Nullable Player player) {
        return player != null && getSpectators().contains(player);
    }

    /**
     * The ids of the custom generators the arena's generator file defines ({@code CustomGenerators}), for
     * {@link ArenaEditor#addCustomGenerator}.
     *
     * @since 2.8-beta
     */
    @NotNull List<String> getCustomGeneratorIds();

    /**
     * Id of the generator config ({@code generators/*.yml}) the arena uses, or {@code null} if none is set.
     *
     * @since 2.8-beta
     */
    @Nullable String getGeneratorConfig();

    /**
     * Id of the phase list ({@code GamePhases} in {@code modes.yml}) the arena uses, or {@code null} if none is set.
     *
     * @since 2.8-beta
     */
    @Nullable String getGamePhases();

    /**
     * Id of the tab list layout ({@code tablists.yml}) set on this arena, or {@code null} for the server default
     * ({@link com.l299l.newbedwars.api.tablist.TablistService#getDefaultLayout()}).
     *
     * @since 2.8-beta
     */
    @Nullable String getTablist();

    /** Data {@code owner} keeps on this arena, saved with the arena file. */
    @NotNull ExtraData getExtra(@NotNull Plugin owner);

    /**
     * Whether a player (or an addon through {@link #markPlacedBlock}) placed the block at {@code location} in the
     * running game. Only such blocks can be broken by players and destroyed by explosions; every other block is
     * part of the map. The block coordinates are used. The marks are cleared when the arena is reset.
     *
     * @since 3.0.0
     */
    boolean isPlacedBlock(@NotNull Location location);

    /**
     * Marks the block at {@code location} as placed by a player. Call it for blocks your addon sets (a rescue
     * platform, a bridge), otherwise players can't break them and explosions leave them standing.
     *
     * @since 3.0.0
     */
    void markPlacedBlock(@NotNull Location location);

    /**
     * Removes the mark set by {@link #markPlacedBlock} or by a player placing the block. Does nothing for an
     * unmarked block.
     *
     * @since 3.0.0
     */
    void unmarkPlacedBlock(@NotNull Location location);

    /**
     * Whether the location is inside the build protection area of any team of this arena, where no one can
     * place blocks during a game. It is the area set with {@link TeamView#getBuildProtection()}.
     *
     * @since 3.0.0
     */
    boolean isInTeamBase(@NotNull Location location);

    /**
     * Whether the location is within 2 blocks (on every axis) of a diamond, emerald or custom generator, where no
     * one can place blocks during a game. The generators of the teams' islands are not counted.
     *
     * @since 3.0.0
     */
    boolean isNearGenerator(@NotNull Location location);

    /**
     * Whether NewBedwars lets {@code player} place a block at {@code location} right now: the arena is
     * {@link ArenaState#PLAYING}, the player plays (is not a spectator) and the location is neither
     * {@link #isInTeamBase in a team base} nor {@link #isNearGenerator near a generator}. These are the rules of the
     * block place listener; other plugins that cancel the event are not asked.
     *
     * @since 3.0.0
     */
    boolean canBuild(@NotNull Player player, @NotNull Location location);

    /**
     * Whether the results of the running game are saved to the players' stats. {@code true} unless an addon
     * turned it off with {@link #setStatsRecorded}.
     *
     * @since 3.0.0
     */
    boolean isStatsRecorded();

    /**
     * Turns saving the stats of this game on or off, for game modes that don't want to count (practice, event
     * modes). Read when the game ends, before {@link com.l299l.newbedwars.api.events.GameEndEvent}; when
     * {@code false}, kills, deaths, wins and games played of this game are not saved. It goes back to {@code true}
     * when the arena resets after the game, and when {@code owner} is disabled.
     *
     * @param owner the addon that decides; recorded for the server log
     * @since 3.0.0
     */
    void setStatsRecorded(@NotNull Plugin owner, boolean recorded);

    /**
     * The value of a game rule. A rule the arena has no value for reads as {@code false}.
     *
     * @since 3.0.0
     */
    boolean getGamerule(@NotNull Gamerule rule);

    /**
     * All game rules with their values, a copy.
     *
     * @since 3.0.0
     */
    @NotNull Map<Gamerule, Boolean> getGamerules();

    /**
     * Seconds until the game starts while the arena is {@code STARTING}, {@code -1} in every other state.
     *
     * @since 3.0.0
     */
    int getCountdown();

    /**
     * The spawn point of the waiting lobby (where players wait and spectators watch from), empty until set. A copy.
     *
     * @since 3.0.0
     */
    @NotNull Optional<Location> getWaitingSpawn();

    /**
     * The waiting lobby box ({@code setWaitingPos1/2}); it is cleared when the game starts. Empty until both corners are set.
     *
     * @since 3.0.0
     */
    @NotNull Optional<Region> getWaitingRegion();

    /**
     * The length of the start countdown in seconds, as configured.
     *
     * @since 3.0.0
     */
    int getWaitingTime();

    /**
     * Seconds a player who died with a bed waits before respawning, as configured. A
     * {@link com.l299l.newbedwars.api.events.PlayerDeathArenaEvent} can change it for one death.
     *
     * @since 3.0.0
     */
    int getRespawnTime();

    /**
     * The configured length in seconds of the current phase while the game is {@code PLAYING}; {@code 0} when it
     * is the last phase (no timer) and {@code -1} when there is no phase (not playing, or the arena has no phase
     * list). {@link #getPhaseTimeLeft()} counts down from it; an admin can shorten or stretch the running phase
     * ({@code GameControl.setPhaseTime}), this value does not change then.
     *
     * @since 3.0.0
     */
    int getPhaseDuration();

    /**
     * The phases that follow the current one, in order, as a copy. While the arena isn't playing, all phases of
     * its phase list (none has started). Empty when the arena has no phase list or the current phase is the last.
     *
     * @since 3.0.0
     */
    @NotNull List<PhaseInfo> getUpcomingPhases();

    /**
     * When the game started, in milliseconds since the epoch ({@code System.currentTimeMillis()}); {@code 0} while
     * no game has started since the last reset.
     *
     * @since 3.0.0
     */
    long getGameStartMillis();

    /**
     * The scoreboard layout ids the arena overrides, by scoreboard kind (key: {@code WaitingScoreboard},
     * {@code InGameScoreboard} or {@code EndingScoreboard}; value: the layout id). A copy; empty when the arena
     * uses the defaults everywhere.
     *
     * @since 3.0.0
     */
    @NotNull Map<String, String> getScoreboardIds();

    /**
     * Players who left a running game and can still come back ({@code /bw rejoin}), in no particular order.
     * Their {@link GamePlayerView#getState() state} is {@code REJOIN_WAITING}.
     *
     * @since 3.0.0
     */
    @NotNull List<UUID> getRejoinPlayers();

    /**
     * Everyone who takes part in the current game: the players still in it ({@link #getGamePlayer}) and those who
     * are out of it already (final death, team eliminated, ran out of rejoin time, left without rejoin). Use
     * it for scoreboards and stats of the whole game. Reset with the arena.
     *
     * @since 3.0.0
     */
    @NotNull List<GamePlayerView> getGamePlayers();
}
