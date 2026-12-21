package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/** Fired before a player joins or rejoins an arena. Cancelling it keeps them out. */
public class PlayerJoinArenaEvent extends CancellableArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final boolean rejoin;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public PlayerJoinArenaEvent(@NotNull ArenaView arena, @NotNull Player player, boolean rejoin) {
        super(arena);
        this.player = player;
        this.rejoin = rejoin;
    }

    public @NotNull Player getPlayer() {
        return player;
    }

    /** Whether the player is coming back to a game they left. */
    public boolean isRejoin() {
        return rejoin;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
