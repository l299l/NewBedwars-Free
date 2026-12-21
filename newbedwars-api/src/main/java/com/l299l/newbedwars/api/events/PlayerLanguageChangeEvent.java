package com.l299l.newbedwars.api.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Fired after the language of an online player changed ({@code /bw lang} or
 * {@link com.l299l.newbedwars.api.NewBedwarsAPI#setLanguage}). Not fired for the first language a player gets when
 * joining, nor when stored data is loaded from the database. It can't be cancelled.
 *
 * @since 3.0.0
 */
public class PlayerLanguageChangeEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final String oldLanguage;
    private final String newLanguage;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public PlayerLanguageChangeEvent(@NotNull Player player, @NotNull String oldLanguage, @NotNull String newLanguage) {
        this.player = player;
        this.oldLanguage = oldLanguage;
        this.newLanguage = newLanguage;
    }

    public @NotNull Player getPlayer() {
        return player;
    }

    public @NotNull String getOldLanguage() {
        return oldLanguage;
    }

    public @NotNull String getNewLanguage() {
        return newLanguage;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
