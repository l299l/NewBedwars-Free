package com.l299l.newbedwars.api.game;

import com.l299l.newbedwars.api.maintenance.MaintenanceResult;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Controls games like {@code /bw game}. Get it with {@code NewBedwarsAPI.getGameControl()}.
 * <p>
 * Every method can be called from any thread. The work runs on the server thread and the future completes
 * there. An action the arena's state doesn't allow completes with {@link MaintenanceResult.Code#NOT_READY},
 * an unknown arena with {@link MaintenanceResult.Code#NOT_FOUND}. {@code actor} is the name players see,
 * e.g. {@code "Panel: Alex"}.
 *
 * @since 2.7-beta
 */
public interface GameControl {
    /** Starts the countdown of a waiting arena. */
    @NotNull CompletableFuture<MaintenanceResult> start(@NotNull String arena, @NotNull String actor);

    /** Starts the game now, skipping the countdown. The arena must be waiting or counting down. */
    @NotNull CompletableFuture<MaintenanceResult> forceStart(@NotNull String arena, @NotNull String actor);

    /** Ends a running game as a draw. Stats are saved. */
    @NotNull CompletableFuture<MaintenanceResult> stop(@NotNull String arena, @NotNull String actor);

    /** Stops the arena at once, in any state, and resets it. */
    @NotNull CompletableFuture<MaintenanceResult> forceStop(@NotNull String arena, @NotNull String actor);

    /** Skips to the next phase of a running game. */
    @NotNull CompletableFuture<MaintenanceResult> nextPhase(@NotNull String arena, @NotNull String actor);

    /**
     * Sends a highlighted chat message to every player and spectator of the arena. {@code &} color codes
     * work.
     *
     * @param message 1 to 256 characters, otherwise the result is {@link MaintenanceResult.Code#INVALID_NAME}
     */
    @NotNull CompletableFuture<MaintenanceResult> broadcast(@NotNull String arena, @NotNull String actor, @NotNull String message);

    /**
     * Destroys the bed of a team in a running game, as if an enemy broke it: the team can't respawn any more.
     * {@link com.l299l.newbedwars.api.events.BedBreakEvent} is fired with a null breaker and can cancel it.
     * A team whose bed is already gone completes with {@link MaintenanceResult.Code#ALREADY_DONE}, an unknown
     * team with {@link MaintenanceResult.Code#NOT_FOUND}.
     *
     * @since 2.8-beta
     */
    @NotNull CompletableFuture<MaintenanceResult> destroyBed(@NotNull String arena, @NotNull String team, @NotNull String actor);

    /**
     * Puts a team out of a running game: its bed is destroyed and its players become spectators, then the win
     * check runs (the game ends when only one team is left). A team that is already out completes with
     * {@link MaintenanceResult.Code#ALREADY_DONE}.
     *
     * @since 2.8-beta
     */
    @NotNull CompletableFuture<MaintenanceResult> eliminateTeam(@NotNull String arena, @NotNull String team, @NotNull String actor);

    /**
     * Sets the level of a team upgrade or the number of a trap in a running game, without a price. Raising an
     * upgrade applies each level like a purchase; an upgrade can't be lowered (its effects can't be taken back),
     * only traps can. {@link com.l299l.newbedwars.api.events.TeamUpgradeEvent} is not fired.
     *
     * @param upgrade an upgrade name such as {@code SHARPNESS} or the name of an addon upgrade
     * @param level 0 to the upgrade's highest level; otherwise the result is {@link MaintenanceResult.Code#INVALID_NAME}
     * @since 2.8-beta
     */
    @NotNull CompletableFuture<MaintenanceResult> setUpgradeLevel(@NotNull String arena, @NotNull String team, @NotNull String upgrade, int level, @NotNull String actor);

    /**
     * Gives a team an armor trim in a running game, replacing the {@code Trim} of its color in
     * {@code teams.yml}. The armor the team's living players wear gets it at once, and so does every piece
     * they receive later (respawn, purchase). The override lasts until {@link #clearArmorTrim} or until the
     * arena resets; {@code teams.yml} is not changed.
     *
     * @param trim the trim to apply; {@code null} completes with {@link MaintenanceResult.Code#INVALID_NAME}
     * @since 2.9-beta
     */
    @NotNull CompletableFuture<MaintenanceResult> setArmorTrim(@NotNull String arena, @NotNull String team, @Nullable ArmorTrim trim, @NotNull String actor);

    /**
     * Removes the override of {@link #setArmorTrim}: the team goes back to the {@code Trim} of its color in
     * {@code teams.yml} (or to no trim). The worn armor is updated at once.
     *
     * @since 2.9-beta
     */
    @NotNull CompletableFuture<MaintenanceResult> clearArmorTrim(@NotNull String arena, @NotNull String team, @NotNull String actor);

    /**
     * Ends a running game now with a winner or as a draw, through the normal end of a game: stats are saved,
     * {@link com.l299l.newbedwars.api.events.GameEndEvent} is fired and the win (or draw) is announced.
     * With a {@code winnerTeam} the reason is {@code WIN} and the team's players (those who didn't leave) get the
     * win in their stats, even when the team was already eliminated. With {@code null} it is a draw with reason
     * {@code FORCE_STOP}, exactly like {@link #stop}. An unknown team completes with
     * {@link MaintenanceResult.Code#NOT_FOUND}.
     *
     * @param winnerTeam the name of the winning team (case does not matter), {@code null} for a draw
     * @since 3.0.0
     */
    @NotNull CompletableFuture<MaintenanceResult> endGame(@NotNull String arena, @Nullable String winnerTeam, @NotNull String actor);

    /**
     * Moves a player of a running game to another team. Only while the arena is {@code PLAYING} (before the start
     * teams are not assigned yet). A living player is teleported to the new team's spawn and gets a fresh
     * kit, a player who waits for the respawn comes back in the new team; the team size limit is not checked.
     * The old team is eliminated if this was its last player. The target team must still be in the game
     * ({@link MaintenanceResult.Code#NOT_READY} otherwise). A player who isn't in this arena completes with
     * {@link MaintenanceResult.Code#NOT_FOUND}, one who is out of the game already (or disconnected) with
     * {@link MaintenanceResult.Code#NOT_READY}, one who already is in that team with
     * {@link MaintenanceResult.Code#ALREADY_DONE}.
     *
     * @param team the target team's name
     * @since 3.0.0
     */
    @NotNull CompletableFuture<MaintenanceResult> setTeam(@NotNull String arena, @NotNull UUID player, @NotNull String team, @NotNull String actor);

    /**
     * Puts a player out of a running game as if they had died without a bed (their team stays in the game if it
     * has other players): they become a spectator, the win check runs. {@code PlayerSpectateEvent} fires with
     * reason {@code ELIMINATED}. A player who disconnected and could still rejoin loses that chance. A player who
     * is already out completes with {@link MaintenanceResult.Code#ALREADY_DONE}, one who isn't in the game with
     * {@link MaintenanceResult.Code#NOT_FOUND}.
     *
     * @since 3.0.0
     */
    @NotNull CompletableFuture<MaintenanceResult> eliminatePlayer(@NotNull String arena, @NotNull UUID player, @NotNull String actor);

    /**
     * Respawns a player who died and waits for the respawn countdown, now. Anyone else completes with
     * {@link MaintenanceResult.Code#NOT_READY} (alive players, and players who are out of the game can't be
     * respawned) or {@link MaintenanceResult.Code#NOT_FOUND}.
     *
     * @since 3.0.0
     */
    @NotNull CompletableFuture<MaintenanceResult> respawnPlayer(@NotNull String arena, @NotNull UUID player, @NotNull String actor);

    /**
     * Sets the seconds left of the running phase; when they run out the next phase starts. Only while the
     * arena is {@code PLAYING} and the current phase has a timer, otherwise {@link MaintenanceResult.Code#ALREADY_DONE}
     * (last phase) or {@link MaintenanceResult.Code#NOT_READY}.
     *
     * @param seconds 1 to 86400, otherwise {@link MaintenanceResult.Code#INVALID_NAME}
     * @since 3.0.0
     */
    @NotNull CompletableFuture<MaintenanceResult> setPhaseTime(@NotNull String arena, int seconds, @NotNull String actor);

    /**
     * Sets the seconds left of the start countdown. Only while the arena is {@code STARTING}, otherwise
     * {@link MaintenanceResult.Code#NOT_READY}.
     *
     * @param seconds 1 to 3600, otherwise {@link MaintenanceResult.Code#INVALID_NAME}
     * @since 3.0.0
     */
    @NotNull CompletableFuture<MaintenanceResult> setCountdown(@NotNull String arena, int seconds, @NotNull String actor);

    /**
     * Ends the rejoin chance of a player who left a running game: they are out of the game now. A player who
     * has no rejoin slot in this arena completes with {@link MaintenanceResult.Code#NOT_FOUND}.
     *
     * @since 3.0.0
     */
    @NotNull CompletableFuture<MaintenanceResult> forfeitRejoin(@NotNull String arena, @NotNull UUID player, @NotNull String actor);
}
