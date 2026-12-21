package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.TeamView;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Fired once for a player's arena or team chat message, <b>before</b> it is delivered: the recipients are
 * known and the per-reader {@link ChatFormatEvent}s are not fired yet. Cancelling it drops the message: nobody
 * receives it, the sender gets no message about it and the Bukkit chat event ends cancelled.
 *
 * @since 2.7-beta
 */
public class ArenaChatEvent extends CancellableArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final String message;
    private final Component messageComponent;
    private final boolean teamChat;
    private final TeamView team;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public ArenaChatEvent(@NotNull ArenaView arena,
                          @NotNull Player player,
                          @NotNull String message,
                          boolean teamChat,
                          @Nullable TeamView team) {
        super(arena);
        this.player = player;
        this.message = message;
        this.messageComponent = null;
        this.teamChat = teamChat;
        this.team = team;
    }

    /**
     * @param messageComponent the message as shown to the readers: formatted if the player may use colors
     * @since 2.9-beta
     * <p>
     * Not part of the API contract: only NewBedwars builds events, addons must not.
     */
    @ApiStatus.Internal
    public ArenaChatEvent(@NotNull ArenaView arena,
                          @NotNull Player player,
                          @NotNull String message,
                          @Nullable Component messageComponent,
                          boolean teamChat,
                          @Nullable TeamView team) {
        super(arena);
        this.player = player;
        this.message = message;
        this.messageComponent = messageComponent;
        this.teamChat = teamChat;
        this.team = team;
    }

    public @NotNull Player getPlayer() {
        return player;
    }

    /** The message without color codes. */
    public @NotNull String getMessage() {
        return message;
    }

    /**
     * The message as the readers saw it, with the colors and formatting the player was allowed to use.
     *
     * @since 2.9-beta
     */
    public @NotNull Component getMessageComponent() {
        return messageComponent != null ? messageComponent : Component.text(message);
    }

    /** {@code true} for team chat ({@code !message}), {@code false} for arena chat. */
    public boolean isTeamChat() {
        return teamChat;
    }

    /** The player's team, or {@code null} for spectators and in the waiting lobby. */
    public @Nullable TeamView getTeam() {
        return team;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
