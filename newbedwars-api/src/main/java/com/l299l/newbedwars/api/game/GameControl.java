package com.l299l.newbedwars.api.game;

import com.l299l.newbedwars.api.maintenance.MaintenanceResult;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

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
}
