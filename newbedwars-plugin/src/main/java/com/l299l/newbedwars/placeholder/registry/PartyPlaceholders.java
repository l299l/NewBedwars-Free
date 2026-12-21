package com.l299l.newbedwars.placeholder.registry;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.parties.Party;
import com.l299l.newbedwars.parties.PartyManager;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.UUID;

public final class PartyPlaceholders {
    private PartyPlaceholders() {
    }

    public static void registerAll(PlaceholderRegistry r) {
        r.register("party_leader", PlaceholderScope.PLAYER, ctx -> {
            Party party = partyOf(ctx.subjectPlayer());
            return party == null ? Component.empty() : Component.text(manager().nameOf(party.getAdmin()));
        });
        r.register("party_size", PlaceholderScope.PLAYER, ctx -> {
            Party party = partyOf(ctx.subjectPlayer());
            return party == null ? "" : String.valueOf(party.size());
        });
        r.register("party_members", PlaceholderScope.PLAYER, ctx -> {
            Party party = partyOf(ctx.subjectPlayer());
            if (party == null) return Component.empty();
            PartyManager manager = manager();
            StringBuilder names = new StringBuilder();
            names.append(manager.nameOf(party.getAdmin()));
            for (UUID id : party.getMembers()) {
                if (id.equals(party.getAdmin())) continue;
                names.append(", ").append(manager.nameOf(id));
            }
            return Component.text(names.toString());
        });
    }

    private static PartyManager manager() {
        NewBedwars plugin = NewBedwars.plugin;
        return plugin == null ? null : plugin.getPartyManager();
    }

    private static Party partyOf(Player player) {
        PartyManager manager = manager();
        return player == null || manager == null ? null : manager.getParty(player);
    }
}
