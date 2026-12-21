package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.TeamView;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Fired when a player picks a team in the waiting lobby of {@link #getArena()}, or clears the pick. Cancelling it
 * ignores the pick.
 *
 * @since 2.8-beta
 */
public class TeamPickEvent extends CancellableArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final TeamView team;
    private final TeamView previousTeam;
    private final List<Player> movedPlayers;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public TeamPickEvent(@NotNull ArenaView arena,
                         @NotNull Player player,
                         @Nullable TeamView team,
                         @Nullable TeamView previousTeam,
                         @NotNull List<Player> movedPlayers) {
        super(arena);
        this.player = player;
        this.team = team;
        this.previousTeam = previousTeam;
        this.movedPlayers = Collections.unmodifiableList(new ArrayList<>(movedPlayers));
    }

    public @NotNull Player getPlayer() {
        return player;
    }

    /** The picked team, or empty when the pick is cleared and the team is chosen automatically at the start. */
    public @NotNull Optional<TeamView> getTeam() {
        return Optional.ofNullable(team);
    }

    /** The team the player was picked into before, if any. */
    public @NotNull Optional<TeamView> getPreviousTeam() {
        return Optional.ofNullable(previousTeam);
    }

    /** Every player this pick applies to: the picker, plus the whole party when the party leader picks. */
    public @NotNull List<Player> getMovedPlayers() {
        return movedPlayers;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
