package com.l299l.newbedwars.api.view;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.UUID;

/**
 * A player taking part in an arena. Like every view it is live and its getters are safe from any thread; the
 * {@link Player} it returns is a live Bukkit object (see {@link ArenaView}).
 */
public interface GamePlayerView {
    /** What a {@link GamePlayerView} player is doing in the game right now. */
    enum State {
        /** Playing, or waiting in the lobby before the start. */
        ALIVE,
        /** Dead, the bed is still there: waiting for the respawn countdown. */
        RESPAWNING,
        /** Still in the game's player list but watching: after the game ended. */
        SPECTATOR,
        /** Out of the game (final death, team eliminated, rejoin time over, or left). */
        ELIMINATED,
        /** Disconnected or left, and can still come back with {@code /bw rejoin}. */
        REJOIN_WAITING
    }

    /**
     * The player. For a player who left the server this is the object from when they were online.
     */
    @NotNull Player getPlayer();

    /**
     * The player's name.
     *
     * @since 3.0.0
     */
    @NotNull String getName();

    /**
     * The player's unique id; use it instead of {@link #getPlayer()} for players who may be offline.
     *
     * @since 3.0.0
     */
    @NotNull UUID getUuid();

    /** Empty while the arena is waiting, since teams are assigned when the game starts. */
    @NotNull Optional<TeamView> getTeam();

    int getKills();

    int getFinalKills();

    int getDeaths();

    int getBedsBroken();

    /**
     * What the player is doing now. Momentarily stale like every read.
     *
     * @since 3.0.0
     */
    @NotNull State getState();

    /**
     * Seconds until the player respawns while {@link State#RESPAWNING}, {@code 0} otherwise.
     *
     * @since 3.0.0
     */
    int getRespawnSecondsLeft();

    /**
     * Who hit this player last, if it was within the last 10 seconds (the one who gets the kill if the player
     * dies now). Empty when nobody did. It is the player also when their golem or other mob did the hit.
     *
     * @since 3.0.0
     */
    @NotNull Optional<UUID> getLastAttacker();

    /**
     * Data an addon keeps on this player for the current game only; nothing is saved to disk. It lives from the
     * moment the player joins the arena until the arena resets (and is dropped when the player leaves the arena
     * before the game starts). Namespaced per addon like {@link ArenaView#getExtra}. Reads are safe from any
     * thread, {@code set} and {@code remove} need the main thread.
     *
     * @since 3.0.0
     */
    @NotNull ExtraData getExtra(@NotNull Plugin owner);
}
