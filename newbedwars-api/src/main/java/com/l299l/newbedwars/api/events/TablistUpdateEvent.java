package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.text.TextBridge;
import com.l299l.newbedwars.api.view.ArenaView;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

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

    public TablistUpdateEvent(Player player, ArenaView arena, String layout, String header, String footer, String playerListName) {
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
     */
    public TablistUpdateEvent(Player player, ArenaView arena, String layout, Component header, Component footer,
                              Component playerListName) {
        this.player = player;
        this.arena = arena;
        this.layout = layout;
        this.header = header == null ? Component.empty() : header;
        this.footer = footer == null ? Component.empty() : footer;
        this.playerListName = playerListName;
    }

    /** The player whose tab list changes. */
    public Player getPlayer() {
        return player;
    }

    /** The arena the player plays or spectates in, empty in the lobby. */
    public Optional<ArenaView> getArena() {
        return Optional.ofNullable(arena);
    }

    /** The layout used, or {@code null} for the lobby tab list. */
    public String getLayout() {
        return layout;
    }

    /** The header, lines joined by {@code \n}, with {@code §} colors. Empty for none. */
    public String getHeader() {
        return TextBridge.legacy(header);
    }

    /** {@code null} counts as empty. The text is parsed: MiniMessage, {@code &} codes and {@code §} codes can be mixed. */
    public void setHeader(String header) {
        this.header = TextBridge.parse(header);
    }

    /** The header, lines joined by newlines. Empty for none. @since 2.9-beta */
    public Component getHeaderComponent() {
        return header;
    }

    /** {@code null} counts as empty. @since 2.9-beta */
    public void setHeader(Component header) {
        this.header = header == null ? Component.empty() : header;
    }

    /** The footer, lines joined by {@code \n}, with {@code §} colors. Empty for none. */
    public String getFooter() {
        return TextBridge.legacy(footer);
    }

    /** {@code null} counts as empty. The text is parsed like {@link #setHeader(String)}. */
    public void setFooter(String footer) {
        this.footer = TextBridge.parse(footer);
    }

    /** The footer, lines joined by newlines. Empty for none. @since 2.9-beta */
    public Component getFooterComponent() {
        return footer;
    }

    /** {@code null} counts as empty. @since 2.9-beta */
    public void setFooter(Component footer) {
        this.footer = footer == null ? Component.empty() : footer;
    }

    /** The name shown in the player list, or {@code null} when the layout sets no {@code PlayerFormat}. */
    public String getPlayerListName() {
        return playerListName == null ? null : TextBridge.legacy(playerListName);
    }

    /** {@code null} shows the vanilla name. The text is parsed like {@link #setHeader(String)}. */
    public void setPlayerListName(String playerListName) {
        this.playerListName = playerListName == null ? null : TextBridge.parse(playerListName);
    }

    /** The name shown in the player list, or {@code null} when the layout sets no {@code PlayerFormat}. @since 2.9-beta */
    public Component getPlayerListNameComponent() {
        return playerListName;
    }

    /** {@code null} shows the vanilla name. @since 2.9-beta */
    public void setPlayerListName(Component playerListName) {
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
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
