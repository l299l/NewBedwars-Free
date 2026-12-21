package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.TeamView;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Fired when a player who plays in a running game is about to die, before anything is decided: the killer is
 * known, but no resources were handed over, no kill or death was counted, and the player is not a spectator yet.
 * {@link PlayerKillEvent} follows only when this event is not cancelled.
 * <p>
 * Change {@link #setRespawnDelay respawn delay} and {@link #setKeepResources keepResources} to change what
 * happens, or cancel the event so the player survives.
 * <p>
 * <b>Cancelling.</b> The player lives on: NewBedwars sets their health back to full and puts out fire, resets the
 * fall distance, hands no resources to the killer, counts no kill and no death and fires no
 * {@link PlayerKillEvent}. NewBedwars does <i>not</i> move the player; if they died in the void or are in danger,
 * the handler has to teleport them (for example to the team spawn) in the same handler.
 */
public class PlayerDeathArenaEvent extends CancellableArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player victim;
    private final Player killer;
    private final DamageCause cause;
    private final boolean finalDeath;
    private final TeamView dragonTeam;
    private final List<ItemStack> drops;
    private int respawnDelay;
    private boolean keepResources;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public PlayerDeathArenaEvent(@NotNull ArenaView arena,
                                 @NotNull Player victim,
                                 @Nullable Player killer,
                                 @NotNull DamageCause cause,
                                 boolean finalDeath,
                                 @Nullable TeamView dragonTeam,
                                 int respawnDelay,
                                 @NotNull List<ItemStack> drops) {
        super(arena);
        this.victim = victim;
        this.killer = killer;
        this.cause = cause;
        this.finalDeath = finalDeath;
        this.dragonTeam = dragonTeam;
        this.respawnDelay = Math.max(0, respawnDelay);
        List<ItemStack> copy = new ArrayList<>(drops.size());
        for (ItemStack drop : drops) copy.add(drop.clone());
        this.drops = Collections.unmodifiableList(copy);
    }

    public @NotNull Player getVictim() {
        return victim;
    }

    /** The player credited with the kill, or {@code null} when nobody gets it. Same rules as {@link PlayerKillEvent#getKiller()}. */
    public @Nullable Player getKiller() {
        return killer;
    }

    /** What killed the victim. Same values as {@link PlayerKillEvent#getCause()}. */
    public @NotNull DamageCause getCause() {
        return cause;
    }

    /** Whether the victim's bed is already gone, so they won't respawn but become a spectator for good. */
    public boolean isFinalDeath() {
        return finalDeath;
    }

    /** The team whose dragon is killing the victim. Empty when it isn't a dragon. */
    public @NotNull Optional<TeamView> getDragonTeam() {
        return Optional.ofNullable(dragonTeam);
    }

    /**
     * Seconds the victim waits as a spectator before they respawn. Starts as the arena's respawn time. Values
     * below 1 respawn the player on the next tick. Ignored when {@link #isFinalDeath()}.
     */
    public int getRespawnDelay() {
        return respawnDelay;
    }

    /**
     * @param seconds 0 or more
     * @throws IllegalArgumentException when {@code seconds} is negative
     */
    public void setRespawnDelay(int seconds) {
        if (seconds < 0) throw new IllegalArgumentException("respawn delay must not be negative: " + seconds);
        this.respawnDelay = seconds;
    }

    /**
     * Whether the victim keeps their iron, gold, diamonds and emeralds: they are not given to the killer or
     * dropped, and come back with the victim when they respawn. {@code false} by default. Ignored when
     * {@link #isFinalDeath()}.
     */
    public boolean isKeepResources() {
        return keepResources;
    }

    public void setKeepResources(boolean keepResources) {
        this.keepResources = keepResources;
    }

    /**
     * Copies of the victim's iron, gold, diamond and emerald stacks, the resources that go to the killer. The list
     * is unmodifiable and changing the stacks changes nothing.
     */
    public @NotNull List<ItemStack> getDrops() {
        return drops;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
