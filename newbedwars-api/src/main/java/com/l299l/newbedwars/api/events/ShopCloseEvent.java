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
 * Fired after a player closed the item shop or the team upgrade shop, by themselves or because the server
 * closed it (death, teleport...). It can't be cancelled. Not fired when the menu is replaced by another
 * inventory, which includes switching to another category of the same shop, and not for other inventories.
 *
 * @since 3.0.0
 */
public class ShopCloseEvent extends ArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final ShopOpenEvent.Kind kind;
    private final TeamView team;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public ShopCloseEvent(@NotNull ArenaView arena, @NotNull Player player, @NotNull ShopOpenEvent.Kind kind,
                          @Nullable TeamView team) {
        super(arena);
        this.player = player;
        this.kind = kind;
        this.team = team;
    }

    public @NotNull Player getPlayer() {
        return player;
    }

    public @NotNull ShopOpenEvent.Kind getKind() {
        return kind;
    }

    /** The player's team; empty when they have none. */
    public @NotNull Optional<TeamView> getTeam() {
        return Optional.ofNullable(team);
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
