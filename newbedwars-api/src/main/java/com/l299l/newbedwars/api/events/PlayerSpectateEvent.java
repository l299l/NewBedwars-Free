package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Fired before a player who is not playing starts spectating a running game ({@code /bw spectate}, the spectate menu,
 * {@link com.l299l.newbedwars.api.NewBedwarsAPI#spectate}). Cancelling it keeps the player out.
 * Players who die and wait for their respawn, or who are out of the game, don't fire it.
 *
 * @since 2.8-beta
 */
public class PlayerSpectateEvent extends CancellableArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public PlayerSpectateEvent(@NotNull ArenaView arena, @NotNull Player player) {
        super(arena);
        this.player = player;
    }

    public @NotNull Player getPlayer() {
        return player;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
