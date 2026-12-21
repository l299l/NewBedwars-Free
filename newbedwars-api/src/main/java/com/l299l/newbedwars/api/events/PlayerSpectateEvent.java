package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Fired before a player becomes a spectator of an arena, for every way that can happen; {@link #getReason()} tells
 * which. Only {@link Reason#JOIN_AS_SPECTATOR} (someone who isn't playing starts watching a running game:
 * {@code /bw spectate}, the spectate menu, {@link com.l299l.newbedwars.api.NewBedwarsAPI#spectate}) can be
 * cancelled; for the other reasons the player is a spectator by the rules of the game, the event only announces it
 * and {@link #setCancelled} has no effect.
 *
 * @since 2.8-beta
 */
public class PlayerSpectateEvent extends CancellableArenaEvent {
    /** Why the player becomes a spectator. */
    public enum Reason {
        /** Someone who isn't playing joins to watch. The only cancellable reason. */
        JOIN_AS_SPECTATOR,
        /** The player died and waits for the respawn (the bed is still there). */
        DEATH,
        /** The player died without a bed and is out of the game. */
        FINAL_DEATH,
        /** The player's team was eliminated by an admin or the API. */
        ELIMINATED,
        /** The game ended and the players watch the end. */
        GAME_END
    }

    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final Reason reason;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public PlayerSpectateEvent(@NotNull ArenaView arena, @NotNull Player player, @NotNull Reason reason) {
        super(arena);
        this.player = player;
        this.reason = reason;
    }

    public @NotNull Player getPlayer() {
        return player;
    }

    /**
     * Why the player becomes a spectator.
     *
     * @since 3.0.0
     */
    public @NotNull Reason getReason() {
        return reason;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        super.setCancelled(cancelled && reason == Reason.JOIN_AS_SPECTATOR);
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
