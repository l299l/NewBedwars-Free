package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Fired before a player joins or rejoins an arena. Cancelling it keeps them out. */
public class PlayerJoinArenaEvent extends CancellableArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final boolean rejoin;
    private Component cancelMessage;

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

    /**
     * The message the player gets when this event is cancelled, instead of the generic refusal ("arena is full"
     * or "rejoin failed"). {@code null} (the default) keeps the generic refusal. Has no effect unless the event is
     * cancelled. When a party joins, each refused member gets their own message.
     *
     * @since 3.0.0
     */
    public void setCancelMessage(@Nullable Component message) {
        this.cancelMessage = message;
    }

    /**
     * The message set with {@link #setCancelMessage}, {@code null} for the generic refusal.
     *
     * @since 3.0.0
     */
    public @Nullable Component getCancelMessage() {
        return cancelMessage;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
