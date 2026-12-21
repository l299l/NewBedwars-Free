package com.l299l.newbedwars.apiimpl.view;

import com.l299l.newbedwars.api.view.PartyView;
import com.l299l.newbedwars.parties.Party;
import com.l299l.newbedwars.parties.PartyManager;
import com.l299l.newbedwars.utils.SafeRead;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class ApiParty implements PartyView {
    private final PartyManager manager;
    private final Party party;

    public ApiParty(PartyManager manager, Party party) {
        this.manager = manager;
        this.party = party;
    }

    @Override
    public UUID getLeader() {
        return party.getAdmin();
    }

    @Override
    public List<UUID> getMembers() {
        return SafeRead.copy(party.getMembers());
    }

    @Override
    public List<Player> getOnlineMembers() {
        if (manager == null) return List.of();
        List<Player> online = new ArrayList<>();
        for (UUID id : SafeRead.copy(party.getMembers())) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) online.add(player);
        }
        return online;
    }

    @Override
    public boolean contains(UUID player) {
        return player != null && SafeRead.retry(() -> party.contains(player), false);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ApiParty other && other.party == party;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(party);
    }
}
