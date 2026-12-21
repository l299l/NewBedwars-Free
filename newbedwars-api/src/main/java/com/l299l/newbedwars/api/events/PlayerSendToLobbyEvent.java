package com.l299l.newbedwars.api.events;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Fired whenever NewBedwars sends a player to the lobby. Change the target, or cancel it and handle the
 * player yourself, e.g. send them to a lobby server of a network.
 */
public class PlayerSendToLobbyEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final Reason reason;
    private Location target;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public PlayerSendToLobbyEvent(@NotNull Player player, @NotNull Reason reason, @Nullable Location target) {
        this.player = player;
        this.reason = reason;
        this.target = target;
    }

    public @NotNull Player getPlayer() {
        return player;
    }

    public @NotNull Reason getReason() {
        return reason;
    }

    /** Where the player will be teleported. */
    public @Nullable Location getTarget() {
        return target;
    }

    public void setTarget(@Nullable Location target) {
        this.target = target;
    }

    public enum Reason {
        /** Left an arena or was sent out of one, including after the game. */
        LEFT_ARENA,
        /** Used {@code /bw lobby} or {@code /lobby}. */
        LOBBY_COMMAND,
        /** Joined the server inside an arena world. */
        JOINED_IN_ARENA_WORLD,
        /** Was in an arena world when its map was reset. */
        MAP_RESET,
        /** Was in an arena world when the arena was unloaded. */
        ARENA_UNLOADED,
        /** Was in an arena world when the arena was deleted. */
        ARENA_DELETED,
        /** Left setup mode. */
        SETUP_ENDED,
        /** The server is stopping. */
        SERVER_SHUTDOWN,
        /** {@code /bw reload} sent players in setup mode out. */
        RELOAD,
        /**
         * An addon called {@link com.l299l.newbedwars.api.NewBedwarsAPI#sendToLobby}.
         *
         * @since 2.8-beta
         */
        ADDON
    }

    private boolean cancelled;

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
