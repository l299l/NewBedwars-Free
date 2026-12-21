package com.l299l.newbedwars.api.party;

import com.l299l.newbedwars.api.view.PartyView;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Lets a party plugin decide who joins and plays together. Register it with
 * {@link com.l299l.newbedwars.api.NewBedwarsAPI#registerPartyProvider}.
 * <p>
 * While a provider is active its answer replaces NewBedwars' own {@code /party} parties for joining arenas, keeping
 * members in one team, team selection and moving together after a map vote. It is not used on network servers.
 *
 * @since 3.0.0
 */
@FunctionalInterface
public interface PartyProvider {
    /**
     * The party of a player, or {@code null} when they are in none. Called on the server main thread. NewBedwars
     * reads {@link PartyView#getLeader()} and {@link PartyView#getMembers()}; a party whose members don't include
     * the player counts as no party. When this throws, the player's NewBedwars party is used.
     */
    @Nullable PartyView getParty(@NotNull UUID player);
}
