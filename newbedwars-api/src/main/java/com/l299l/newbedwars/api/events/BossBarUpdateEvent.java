package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.text.TextBridge;
import com.l299l.newbedwars.api.view.ArenaView;
import net.kyori.adventure.text.Component;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Fired when a boss bar of {@code bossBars.yml} switches to a new text: a step of its {@code Texts} cycle, or when
 * an arena starts showing it (the phase changes). It is not fired for bars shown by addons, nor for the
 * every-second refresh of the same text. Change the display with the setters. A text you change stays as it is
 * (it is no longer refreshed) until the next step. Cancelling it keeps the previous display for this step; the
 * first display of a bar (it has no previous one) is shown as configured.
 * <p>
 * A bar shared by all players fires the event once per step and {@link #getViewer()} is {@code null}. When
 * PlaceholderAPI is installed and a text of the bar contains {@code %}, each player gets an own bar (its text can
 * differ per player): since 2.9-beta the event is then fired once per step for each viewer, with that viewer's
 * resolved text, and what you change applies to this viewer only.
 *
 * @since 2.8-beta
 */
public class BossBarUpdateEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private final ArenaView arena;
    private final String bossBar;
    private final Player viewer;
    private Component text;
    private BarColor color;
    private BarStyle style;
    private boolean cancelled;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public BossBarUpdateEvent(@Nullable ArenaView arena,
                              @NotNull String bossBar,
                              @Nullable String text,
                              @NotNull BarColor color,
                              @NotNull BarStyle style) {
        this.arena = arena;
        this.bossBar = bossBar;
        this.viewer = null;
        this.text = TextBridge.parse(text);
        this.color = color;
        this.style = style;
    }

    /**
     * @param viewer the player of a per-player bar, {@code null} for a bar all players share
     * @since 2.9-beta
     * <p>
     * Not part of the API contract: only NewBedwars builds events, addons must not.
     */
    @ApiStatus.Internal
    public BossBarUpdateEvent(@Nullable ArenaView arena,
                              @NotNull String bossBar,
                              @Nullable Player viewer,
                              @Nullable Component text,
                              @NotNull BarColor color,
                              @NotNull BarStyle style) {
        this.arena = arena;
        this.bossBar = bossBar;
        this.viewer = viewer;
        this.text = text == null ? Component.empty() : text;
        this.color = color;
        this.style = style;
    }

    /**
     * The player this bar is for when every player has an own bar, {@code null} for a bar all players share.
     *
     * @since 2.9-beta
     */
    public @Nullable Player getViewer() {
        return viewer;
    }

    /** The arena the bar belongs to, empty for the lobby bar ({@code MainLobby}). */
    public @NotNull Optional<ArenaView> getArena() {
        return arena == null ? Optional.empty() : Optional.of(arena);
    }

    /** The id of the boss bar in {@code bossBars.yml}. */
    public @NotNull String getBossBar() {
        return bossBar;
    }

    /** The text with the placeholders resolved, with {@code §} colors. {@link #getTextComponent()} keeps RGB colors and gradients. */
    public @NotNull String getText() {
        return TextBridge.legacy(text);
    }

    /** {@code null} counts as empty. The text is parsed: MiniMessage, {@code &} codes and {@code §} codes can be mixed. */
    public void setText(@Nullable String text) {
        this.text = TextBridge.parse(text);
    }

    /** @since 2.9-beta */
    public @NotNull Component getTextComponent() {
        return text;
    }

    /** {@code null} counts as empty. @since 2.9-beta */
    public void setText(@Nullable Component text) {
        this.text = text == null ? Component.empty() : text;
    }

    public @NotNull BarColor getColor() {
        return color;
    }

    /** {@code null} is ignored. */
    public void setColor(@NotNull BarColor color) {
        if (color != null) this.color = color;
    }

    public @NotNull BarStyle getStyle() {
        return style;
    }

    /** {@code null} is ignored. */
    public void setStyle(@NotNull BarStyle style) {
        if (style != null) this.style = style;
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
