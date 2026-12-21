package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.TeamView;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Fired before the item shop or the team upgrade shop opens for a player in a running game: when the player
 * clicks a shop NPC and when an addon calls {@code NewBedwarsAPI#openShop} / {@code openUpgrades}. Cancelling
 * it keeps the menu closed; the player gets no message.
 *
 * @since 3.0.0
 */
public class ShopOpenEvent extends CancellableArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final Kind kind;
    private final TeamView team;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public ShopOpenEvent(@NotNull ArenaView arena, @NotNull Player player, @NotNull Kind kind, @Nullable TeamView team) {
        super(arena);
        this.player = player;
        this.kind = kind;
        this.team = team;
    }

    public @NotNull Player getPlayer() {
        return player;
    }

    public @NotNull Kind getKind() {
        return kind;
    }

    /** The player's team; empty when they have none. */
    public @NotNull Optional<TeamView> getTeam() {
        return Optional.ofNullable(team);
    }

    /** Which menu. */
    public enum Kind {
        /** The item shop. */
        SHOP,
        /** The team upgrade shop. */
        UPGRADES
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
