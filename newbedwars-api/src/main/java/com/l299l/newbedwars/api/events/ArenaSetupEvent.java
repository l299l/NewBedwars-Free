package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Fired after a player entered or left the setup mode of an arena ({@code /bw arena setup}, {@code /bw arena create},
 * {@code /bw leave}). It can't be cancelled. A player who disconnects stays in setup mode, so no
 * {@link Stage#FINISH} is fired for that; it is fired when a reload or a server shutdown ends the setup of an online
 * player.
 *
 * @since 3.0.0
 */
public class ArenaSetupEvent extends ArenaEvent {
    /**
     * Whether setup mode was entered or left.
     *
     * @since 3.0.0
     */
    public enum Stage {
        START,
        FINISH
    }

    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final Stage stage;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public ArenaSetupEvent(@NotNull ArenaView arena, @NotNull Player player, @NotNull Stage stage) {
        super(arena);
        this.player = player;
        this.stage = stage;
    }

    public @NotNull Player getPlayer() {
        return player;
    }

    public @NotNull Stage getStage() {
        return stage;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
