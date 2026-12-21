package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.TeamView;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/** Fired before a team upgrade or trap is bought. Cancelling it stops the purchase and nothing is charged. */
public class TeamUpgradeEvent extends CancellableArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final TeamView team;
    private final String upgrade;
    private final int newLevel;
    private final Player buyer;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public TeamUpgradeEvent(@NotNull ArenaView arena,
                            @NotNull TeamView team,
                            @NotNull String upgrade,
                            int newLevel,
                            @NotNull Player buyer) {
        super(arena);
        this.team = team;
        this.upgrade = upgrade;
        this.newLevel = newLevel;
        this.buyer = buyer;
    }

    public @NotNull TeamView getTeam() {
        return team;
    }

    /** For example {@code SHARPNESS} or {@code ALARMTRAP}. */
    public @NotNull String getUpgrade() {
        return upgrade;
    }

    public int getNewLevel() {
        return newLevel;
    }

    public @NotNull Player getBuyer() {
        return buyer;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
