package com.l299l.newbedwars.parties;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.party.PartyProvider;
import com.l299l.newbedwars.api.view.NetworkMode;
import com.l299l.newbedwars.api.view.PartyView;
import com.l299l.newbedwars.apiimpl.adapter.AddonGuard;
import com.l299l.newbedwars.network.NetworkManager;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

public final class PartyLookup {
    private static final List<Registration> PROVIDERS = new CopyOnWriteArrayList<>();

    private record Registration(Plugin owner, PartyProvider provider) {}

    private PartyLookup() {}

    public static Runnable register(Plugin owner, PartyProvider provider) {
        Registration registration = new Registration(owner, provider);
        PROVIDERS.add(registration);
        return () -> PROVIDERS.removeIf(r -> r == registration);
    }

    public static Party of(Player player) {
        Party own = NewBedwars.plugin.getPartyManager().getParty(player);
        if (PROVIDERS.isEmpty() || NetworkManager.mode() != NetworkMode.NONE) return own;
        Registration active = PROVIDERS.getLast();
        UUID id = player.getUniqueId();
        return AddonGuard.call(active.owner(), "party provider", () -> copy(active.provider().getParty(id), id), own);
    }

    private static Party copy(PartyView view, UUID player) {
        if (view == null) return null;
        UUID leader = view.getLeader();
        Party party = new Party(leader);
        for (UUID member : view.getMembers()) {
            if (member != null) party.addMember(member);
        }
        return party.contains(player) ? party : null;
    }
}
