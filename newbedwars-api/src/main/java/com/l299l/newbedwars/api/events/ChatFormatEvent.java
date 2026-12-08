package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.TeamView;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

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

    public ChatFormatEvent(ArenaView arena, Player sender, Player reader, TeamView team, boolean teamChat, Component format) {
        this.arena = arena;
        this.sender = sender;
        this.reader = reader;
        this.team = team;
        this.teamChat = teamChat;
        this.format = format == null ? Component.empty() : format;
    }

    /** The arena of the message, empty for the lobby chat. */
    public Optional<ArenaView> getArena() {
        return Optional.ofNullable(arena);
    }

    public Player getSender() {
        return sender;
    }

    /** The player who gets this line. {@code null} for readers that are not players (the console). */
    public Player getReader() {
        return reader;
    }

    /** The sender's team, or {@code null} for spectators, in the waiting lobby and in the lobby chat. */
    public TeamView getTeam() {
        return team;
    }

    /** {@code true} for team chat ({@code !message}). */
    public boolean isTeamChat() {
        return teamChat;
    }

    /** The finished chat line as this reader would get it. */
    public Component getFormat() {
        return format;
    }

    /** {@code null} counts as empty. */
    public void setFormat(Component format) {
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
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
