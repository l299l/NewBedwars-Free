package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.NetworkArenaView;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;

/** Fired on a lobby server when the list of network arenas ({@code NewBedwarsAPI.getNetworkArenas()}) changes. */
public class NetworkArenasUpdateEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Collection<NetworkArenaView> arenas;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public NetworkArenasUpdateEvent(@NotNull Collection<NetworkArenaView> arenas) {
        this.arenas = arenas;
    }

    /** The new list. Unmodifiable. */
    public @NotNull Collection<NetworkArenaView> getArenas() {
        return arenas;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
