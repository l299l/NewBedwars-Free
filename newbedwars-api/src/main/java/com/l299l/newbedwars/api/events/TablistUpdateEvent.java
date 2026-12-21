package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.text.TextBridge;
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
 * Fired just before NewBedwars sends a changed tab list (header, footer or list name) to a player. It is not fired
 * while nothing changed. Change the texts with the setters; whatever is set afterwards is sent. Cancelling it sends
 * nothing for this change; the next change fires it again, or use
 * {@link com.l299l.newbedwars.api.tablist.TablistService#refresh(Player)}.
 *
 * @since 2.8-beta
 */
public class TablistUpdateEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final ArenaView arena;
    private final String layout;
    private Component header;
    private Component footer;
    private Component playerListName;
    private boolean cancelled;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public TablistUpdateEvent(@NotNull Player player,
                              @Nullable ArenaView arena,
                              @Nullable String layout,
                              @Nullable String header,
                              @Nullable String footer,
                              @Nullable String playerListName) {
        this.player = player;
        this.arena = arena;
        this.layout = layout;
        this.header = TextBridge.parse(header);
        this.footer = TextBridge.parse(footer);
        this.playerListName = playerListName == null ? null : TextBridge.parse(playerListName);
    }

    /**
     * @param playerListName {@code null} when the layout sets no {@code PlayerFormat}
     * @since 2.9-beta
     * <p>
     * Not part of the API contract: only NewBedwars builds events, addons must not.
     */
    @ApiStatus.Internal
    public TablistUpdateEvent(@NotNull Player player,
                              @Nullable ArenaView arena,
                              @Nullable String layout,
                              @Nullable Component header,
                              @Nullable Component footer,
                              @Nullable Component playerListName) {
        this.player = player;
        this.arena = arena;
        this.layout = layout;
        this.header = header == null ? Component.empty() : header;
        this.footer = footer == null ? Component.empty() : footer;
        this.playerListName = playerListName;
    }

    /** The player whose tab list changes. */
    public @NotNull Player getPlayer() {
        return player;
    }

    /** The arena the player plays or spectates in, empty in the lobby. */
    public @NotNull Optional<ArenaView> getArena() {
        return Optional.ofNullable(arena);
    }

    /** The layout used, or {@code null} for the lobby tab list. */
    public @Nullable String getLayout() {
        return layout;
    }

    /** The header, lines joined by {@code \n}, with {@code §} colors. Empty for none. */
    public @NotNull String getHeader() {
        return TextBridge.legacy(header);
    }

    /** {@code null} counts as empty. The text is parsed: MiniMessage, {@code &} codes and {@code §} codes can be mixed. */
    public void setHeader(@Nullable String header) {
        this.header = TextBridge.parse(header);
    }

    /** The header, lines joined by newlines. Empty for none. @since 2.9-beta */
    public @NotNull Component getHeaderComponent() {
        return header;
    }

    /** {@code null} counts as empty. @since 2.9-beta */
    public void setHeader(@Nullable Component header) {
        this.header = header == null ? Component.empty() : header;
    }

    /** The footer, lines joined by {@code \n}, with {@code §} colors. Empty for none. */
    public @NotNull String getFooter() {
        return TextBridge.legacy(footer);
    }

    /** {@code null} counts as empty. The text is parsed like {@link #setHeader(String)}. */
    public void setFooter(@Nullable String footer) {
        this.footer = TextBridge.parse(footer);
    }

    /** The footer, lines joined by newlines. Empty for none. @since 2.9-beta */
    public @NotNull Component getFooterComponent() {
        return footer;
    }

    /** {@code null} counts as empty. @since 2.9-beta */
    public void setFooter(@Nullable Component footer) {
        this.footer = footer == null ? Component.empty() : footer;
    }

    /** The name shown in the player list, or {@code null} when the layout sets no {@code PlayerFormat}. */
    public @Nullable String getPlayerListName() {
        return playerListName == null ? null : TextBridge.legacy(playerListName);
    }

    /** {@code null} shows the vanilla name. The text is parsed like {@link #setHeader(String)}. */
    public void setPlayerListName(@Nullable String playerListName) {
        this.playerListName = playerListName == null ? null : TextBridge.parse(playerListName);
    }

    /** The name shown in the player list, or {@code null} when the layout sets no {@code PlayerFormat}. @since 2.9-beta */
    public @Nullable Component getPlayerListNameComponent() {
        return playerListName;
    }

    /** {@code null} shows the vanilla name. @since 2.9-beta */
    public void setPlayerListName(@Nullable Component playerListName) {
        this.playerListName = playerListName;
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
