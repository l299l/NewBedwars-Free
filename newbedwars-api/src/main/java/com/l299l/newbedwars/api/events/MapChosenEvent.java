package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaGroupView;
import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.NetworkArenaView;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Fired when the after-game time of {@link #getArena()} is over and a map won the next-map vote. The arena
 * then stops and everyone still in it joins the winner.
 */
public class MapChosenEvent extends ArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final ArenaGroupView group;
    private final ArenaView chosen;
    private final NetworkArenaView chosenNetwork;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public MapChosenEvent(@NotNull ArenaView arena, @NotNull ArenaGroupView group, @Nullable ArenaView chosen) {
        this(arena, group, chosen, null);
    }

    /**
     * Creates the event.
     *
     * @param chosenNetwork the winner when it is on another game server, {@code chosen} is then {@code null}
     * <p>
     * Not part of the API contract: only NewBedwars builds events, addons must not.
     */
    @ApiStatus.Internal
    public MapChosenEvent(@NotNull ArenaView arena,
                          @NotNull ArenaGroupView group,
                          @Nullable ArenaView chosen,
                          @Nullable NetworkArenaView chosenNetwork) {
        super(arena);
        this.group = group;
        this.chosen = chosen;
        this.chosenNetwork = chosenNetwork;
    }

    /** The winner when it is on another game server. {@link #getChosenArena()} is {@code null} then. */
    public @NotNull Optional<NetworkArenaView> getChosenNetworkArena() {
        return Optional.ofNullable(chosenNetwork);
    }

    public @NotNull ArenaGroupView getGroup() {
        return group;
    }

    /** The winner on this server, or {@code null} when it is on another server. */
    public @Nullable ArenaView getChosenArena() {
        return chosen;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
