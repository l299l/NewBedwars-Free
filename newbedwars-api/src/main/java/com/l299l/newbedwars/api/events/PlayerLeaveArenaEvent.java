package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a player or spectator leaves an arena, before they are sent to the lobby. The player is still in
 * the arena's players (or spectators) and in their team while the event is handled; they are removed right after
 * it. Not fired for a player who isn't in the arena.
 */
public class PlayerLeaveArenaEvent extends ArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final LeaveReason reason;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public PlayerLeaveArenaEvent(@NotNull ArenaView arena, @NotNull Player player, @NotNull LeaveReason reason) {
        super(arena);
        this.player = player;
        this.reason = reason;
    }

    public @NotNull Player getPlayer() {
        return player;
    }

    public @NotNull LeaveReason getReason() {
        return reason;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
