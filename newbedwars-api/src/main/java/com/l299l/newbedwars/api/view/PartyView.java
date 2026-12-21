package com.l299l.newbedwars.api.view;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A read-only view of a party. It shows the live party: calling the getters later returns the current members.
 *
 * @since 2.8-beta
 */
public interface PartyView {
    /** The party leader. */
    @NotNull UUID getLeader();

    /** Every member including the leader, online or not. Empty once the party is disbanded. */
    @NotNull List<UUID> getMembers();

    /** The members who are online on this server. */
    default @NotNull List<Player> getOnlineMembers() {
        List<Player> online = new ArrayList<>();
        for (UUID id : getMembers()) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) online.add(player);
        }
        return online;
    }

    /** Whether the player is a member of this party. */
    default boolean contains(@NotNull UUID player) {
        return getMembers().contains(player);
    }

    /** The number of members. */
    default int size() {
        return getMembers().size();
    }
}
