package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.display.NametagVisibility;
import com.l299l.newbedwars.api.view.ArenaView;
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
 * Fired when the name tag of {@code target} as {@code viewer} sees it is about to change: the prefix, the suffix or
 * the visibility. Addon settings from {@link com.l299l.newbedwars.api.display.NametagService} are already
 * included; change the values with the setters and whatever is set afterwards is applied. Cancelling it gives the
 * target a plain tag (no prefix, no suffix, no team color) for this viewer.
 * <p>
 * It is fired for every viewer and target (viewers see each other through own scoreboards), but only when the
 * values NewBedwars computed changed since the last time, so a listener runs once per change and not once per
 * refresh. To force a new run, change what the plugin computes (for example through the
 * {@link com.l299l.newbedwars.api.display.NametagService}). Keep listeners fast: with many players this event
 * fires for every pair.
 *
 * @since 2.9-beta
 */
public class NametagUpdateEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player viewer;
    private final Player target;
    private final ArenaView arena;
    private Component prefix;
    private Component suffix;
    private NametagVisibility visibility;
    private boolean cancelled;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public NametagUpdateEvent(@NotNull Player viewer,
                              @NotNull Player target,
                              @Nullable ArenaView arena,
                              @Nullable Component prefix,
                              @Nullable Component suffix,
                              @Nullable NametagVisibility visibility) {
        this.viewer = viewer;
        this.target = target;
        this.arena = arena;
        this.prefix = prefix == null ? Component.empty() : prefix;
        this.suffix = suffix == null ? Component.empty() : suffix;
        this.visibility = visibility == null ? NametagVisibility.ALWAYS : visibility;
    }

    /** The player who sees the tag. */
    public @NotNull Player getViewer() {
        return viewer;
    }

    /** The player the tag belongs to. */
    public @NotNull Player getTarget() {
        return target;
    }

    /** The arena of the viewer, empty in the lobby. */
    public @NotNull Optional<ArenaView> getArena() {
        return Optional.ofNullable(arena);
    }

    public @NotNull Component getPrefix() {
        return prefix;
    }

    /** {@code null} counts as empty. */
    public void setPrefix(@Nullable Component prefix) {
        this.prefix = prefix == null ? Component.empty() : prefix;
    }

    public @NotNull Component getSuffix() {
        return suffix;
    }

    /** {@code null} counts as empty. */
    public void setSuffix(@Nullable Component suffix) {
        this.suffix = suffix == null ? Component.empty() : suffix;
    }

    public @NotNull NametagVisibility getVisibility() {
        return visibility;
    }

    /** {@code null} is ignored. */
    public void setVisibility(@Nullable NametagVisibility visibility) {
        if (visibility != null) this.visibility = visibility;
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
