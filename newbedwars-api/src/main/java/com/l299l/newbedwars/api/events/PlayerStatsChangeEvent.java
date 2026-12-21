package com.l299l.newbedwars.api.events;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Fired on the main thread after a saved stat of a player changed (a game result, {@code addStat}, {@code setStat}
 * or {@code resetStats}), once per changed stat. Not fired when stats are loaded. With MySQL it is fired after the
 * database was written, also for players who are offline, and only for changes made on this server. It can't be
 * cancelled.
 *
 * @since 3.0.0
 */
public class PlayerStatsChangeEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final UUID playerId;
    private final String stat;
    private final long oldValue;
    private final long newValue;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public PlayerStatsChangeEvent(@NotNull UUID playerId, @NotNull String stat, long oldValue, long newValue) {
        this.playerId = playerId;
        this.stat = stat;
        this.oldValue = oldValue;
        this.newValue = newValue;
    }

    public @NotNull UUID getPlayerId() {
        return playerId;
    }

    /** The stat name, as taken by {@link com.l299l.newbedwars.api.NewBedwarsAPI#setStat}. */
    public @NotNull String getStat() {
        return stat;
    }

    public long getOldValue() {
        return oldValue;
    }

    public long getNewValue() {
        return newValue;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
