package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.TeamView;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Fired for every reader of a chat message NewBedwars formats (arena chat, team chat and, when it is enabled, the
 * lobby chat), before the message is sent. Replace the finished line with {@link #setFormat(Component)}; cancelling
 * it hides the message from this reader only.
 * <p>
 * It is fired on the server thread, once per reader and message, while NewBedwars plans the message. Keep
 * listeners fast.
 *
 * @since 2.9-beta
 */
public class ChatFormatEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private final ArenaView arena;
    private final Player sender;
    private final Player reader;
    private final TeamView team;
    private final boolean teamChat;
    private Component format;
    private boolean cancelled;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public ChatFormatEvent(@Nullable ArenaView arena,
                           @NotNull Player sender,
                           @Nullable Player reader,
                           @Nullable TeamView team,
                           boolean teamChat,
                           @Nullable Component format) {
        this.arena = arena;
        this.sender = sender;
        this.reader = reader;
        this.team = team;
        this.teamChat = teamChat;
        this.format = format == null ? Component.empty() : format;
    }

    /** The arena of the message, empty for the lobby chat. */
    public @NotNull Optional<ArenaView> getArena() {
        return Optional.ofNullable(arena);
    }

    public @NotNull Player getSender() {
        return sender;
    }

    /** The player who gets this line. {@code null} for readers that are not players (the console). */
    public @Nullable Player getReader() {
        return reader;
    }

    /** The sender's team, or {@code null} for spectators, in the waiting lobby and in the lobby chat. */
    public @Nullable TeamView getTeam() {
        return team;
    }

    /** {@code true} for team chat ({@code !message}). */
    public boolean isTeamChat() {
        return teamChat;
    }

    /** The finished chat line as this reader would get it. */
    public @NotNull Component getFormat() {
        return format;
    }

    /** {@code null} counts as empty. */
    public void setFormat(@Nullable Component format) {
        this.format = format == null ? Component.empty() : format;
    }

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
