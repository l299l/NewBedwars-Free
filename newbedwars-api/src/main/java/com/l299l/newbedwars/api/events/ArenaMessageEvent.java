package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Fired for every message (and title) NewBedwars broadcasts to the players and spectators of an arena, once
 * <b>per viewer</b>, before that viewer receives it. It covers join/leave, kill, bed, team and win messages
 * and the broadcast titles, so cosmetics can reword or hide them without a dedicated event per message.
 * <p>
 * {@link #getText()} is the message already rendered in the viewer's language (for a title or an action bar
 * message: the main line; a subtitle is not part of the event and is shown unchanged). Change it with
 * {@link #setText(Component)}; cancel the event and that viewer does not get the message at all.
 * <p>
 * <b>Cost.</b> One event per viewer and message. NewBedwars builds it only while at least one listener is
 * registered, so there is no cost without one; keep the handler fast.
 * <p>
 * Messages sent to one player only (command feedback, errors, personal messages) are not broadcasts and do
 * not fire this event.
 *
 * @since 3.0.0
 */
public class ArenaMessageEvent extends CancellableArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final String messageKey;
    private final Player viewer;
    private Component text;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public ArenaMessageEvent(@NotNull ArenaView arena, @NotNull String messageKey, @NotNull Player viewer,
                             @NotNull Component text) {
        super(arena);
        this.messageKey = messageKey;
        this.viewer = viewer;
        this.text = text;
    }

    /** The key of the message in the language files, e.g. {@code PlayerDeath}, {@code BedDestroyed}. */
    public @NotNull String getMessageKey() {
        return messageKey;
    }

    /** The player who would receive the message. */
    public @NotNull Player getViewer() {
        return viewer;
    }

    /** The text this viewer is about to get (the current value, after earlier handlers). */
    public @NotNull Component getText() {
        return text;
    }

    /** Replaces the text this viewer gets. */
    public void setText(@NotNull Component text) {
        this.text = text;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
