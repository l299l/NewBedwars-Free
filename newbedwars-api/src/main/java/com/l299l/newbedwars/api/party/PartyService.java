package com.l299l.newbedwars.api.party;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Changes NewBedwars' own parties like the {@code /party} command: the same checks, messages to the players and
 * {@link com.l299l.newbedwars.api.events.PartyChangeEvent}s. Permissions are not checked. It does not change the
 * parties of a {@link PartyProvider}. On a network server every method returns {@link PartyResult#UNAVAILABLE}.
 * Every method must be called on the server main thread and throws {@link IllegalStateException} otherwise; a
 * {@code null} player throws {@link IllegalArgumentException}.
 *
 * @since 3.0.0
 */
public interface PartyService {
    /** Creates a party led by the player. */
    @NotNull PartyResult createParty(@NotNull Player leader);

    /** Invites the target, creating the party of {@code leader} first when they have none. */
    @NotNull PartyResult invite(@NotNull Player leader, @NotNull Player target);

    /** Accepts the pending invite of the party led by {@code leader}. */
    @NotNull PartyResult accept(@NotNull Player target, @NotNull Player leader);

    /** Leaves the party. A party with one member left is disbanded. */
    @NotNull PartyResult leave(@NotNull Player player);

    @NotNull PartyResult kick(@NotNull Player leader, @NotNull Player target);

    /** Disbands the party and tells its online members. */
    @NotNull PartyResult disband(@NotNull Player leader);

    @NotNull PartyResult transferLeader(@NotNull Player leader, @NotNull Player target);
}
