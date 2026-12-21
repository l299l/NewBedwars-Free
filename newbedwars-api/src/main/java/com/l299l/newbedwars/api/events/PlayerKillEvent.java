package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.TeamView;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Fired when a player dies in a running game, before they are turned into a spectator to wait for their
 * respawn or, after a final kill, for good.
 */
public class PlayerKillEvent extends ArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player victim;
    private final Player killer;
    private final boolean finalKill;
    private final DamageCause cause;
    private final TeamView dragonTeam;
    private final Location victimLocation;
    private final ItemStack weapon;
    private final boolean voidDeath;
    private final List<Player> assisters;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public PlayerKillEvent(@NotNull ArenaView arena,
                           @NotNull Player victim,
                           @Nullable Player killer,
                           boolean finalKill,
                           @NotNull DamageCause cause,
                           @Nullable TeamView dragonTeam,
                           @NotNull Location victimLocation,
                           @Nullable ItemStack weapon,
                           boolean voidDeath,
                           @NotNull List<Player> assisters) {
        super(arena);
        this.victim = victim;
        this.killer = killer;
        this.finalKill = finalKill;
        this.cause = cause;
        this.dragonTeam = dragonTeam;
        this.victimLocation = victimLocation.clone();
        this.weapon = weapon == null ? null : weapon.clone();
        this.voidDeath = voidDeath;
        this.assisters = List.copyOf(assisters);
    }

    public @NotNull Player getVictim() {
        return victim;
    }

    /**
     * The player credited with the kill, or {@code null} when nobody gets it (fall damage, lava, a dragon...).
     * A player who hit the victim shortly before a fall or void death still gets the kill.
     */
    public @Nullable Player getKiller() {
        return killer;
    }

    /** Whether the victim's bed was already gone, so they won't respawn. */
    public boolean isFinalKill() {
        return finalKill;
    }

    /**
     * What killed the victim. Every death in the void is {@code VOID}, including the arena's quick void and
     * being knocked off by a player. {@code CUSTOM} means the server reported no cause.
     */
    public @NotNull DamageCause getCause() {
        return cause;
    }

    /** The team whose dragon killed the victim. Empty when it wasn't a dragon. */
    public @NotNull Optional<TeamView> getDragonTeam() {
        return Optional.ofNullable(dragonTeam);
    }

    /**
     * A copy of where the victim died. After a fall into the void this is below the world (the position when the
     * death was handled), not the spot they fell from.
     *
     * @since 3.0.0
     */
    public @NotNull Location getVictimLocation() {
        return victimLocation.clone();
    }

    /**
     * A copy of the item the killer held in the main hand when the victim died, or {@code null} when there is no
     * killer or the hand was empty. It is what the killer held at that moment, not necessarily what dealt the
     * last damage (a bow shot, a fireball or TNT can have been fired earlier).
     *
     * @since 3.0.0
     */
    public @Nullable ItemStack getWeapon() {
        return weapon == null ? null : weapon.clone();
    }

    /**
     * Whether the victim died in the void ({@code getCause() == VOID}), including the arena's quick void and
     * being knocked off by a player.
     *
     * @since 3.0.0
     */
    public boolean isVoid() {
        return voidDeath;
    }

    /**
     * The players who damaged the victim in the last 10 seconds before the death, except the killer and the
     * victim, most recent first. Only players who are still in the arena are listed. The window is fixed and
     * not configurable; only damage by enemies counts (damage by players of the victim's own team does not). An
     * unmodifiable snapshot, never {@code null}.
     *
     * @since 3.0.0
     */
    public @NotNull List<Player> getAssisters() {
        return assisters;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
