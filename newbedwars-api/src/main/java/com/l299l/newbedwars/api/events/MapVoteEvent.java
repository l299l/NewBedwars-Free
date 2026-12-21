package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.NetworkArenaView;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Fired when a player votes for the next map during the after-game time of {@link #getArena()}. Cancelling it
 * ignores the vote.
 */
public class MapVoteEvent extends CancellableArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final ArenaView voted;
    private final NetworkArenaView votedNetwork;
    private int weight = 1;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public MapVoteEvent(@NotNull ArenaView arena, @NotNull Player player, @Nullable ArenaView voted) {
        this(arena, player, voted, null);
    }

    /**
     * Creates the event.
     *
     * @param votedNetwork the voted arena when it is on another game server, {@code voted} is then {@code null}
     * <p>
     * Not part of the API contract: only NewBedwars builds events, addons must not.
     */
    @ApiStatus.Internal
    public MapVoteEvent(@NotNull ArenaView arena,
                        @NotNull Player player,
                        @Nullable ArenaView voted,
                        @Nullable NetworkArenaView votedNetwork) {
        super(arena);
        this.player = player;
        this.voted = voted;
        this.votedNetwork = votedNetwork;
    }

    public @NotNull Player getPlayer() {
        return player;
    }

    /** The voted arena when it is on another game server. {@link #getVotedArena()} is {@code null} then. */
    public @NotNull Optional<NetworkArenaView> getVotedNetworkArena() {
        return Optional.ofNullable(votedNetwork);
    }

    /** The voted arena on this server, or {@code null} when it is on another server. */
    public @Nullable ArenaView getVotedArena() {
        return voted;
    }

    /**
     * How many votes this vote counts as, 1 unless a listener changed it.
     *
     * @since 3.0.0
     */
    public int getWeight() {
        return weight;
    }

    /**
     * Makes this vote count as several, e.g. a double vote perk.
     *
     * @param weight clamped to 1..100
     * @since 3.0.0
     */
    public void setWeight(int weight) {
        this.weight = Math.max(1, Math.min(100, weight));
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
