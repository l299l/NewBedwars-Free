package com.l299l.newbedwars;

import com.l299l.newbedwars.common.protocol.payload.PartySync;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.parties.Party;
import com.l299l.newbedwars.parties.PartyManager;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class PartyReloadTest {

    private static Player player() {
        Player p = mock(Player.class);
        when(p.getUniqueId()).thenReturn(UUID.randomUUID());
        return p;
    }

    @Test
    void reloadKeepsTheExistingParties() {
        Plugin plugin = mock(Plugin.class);
        Messages messages = mock(Messages.class);
        PartyManager first = NewBedwars.keepParties(null, plugin, messages);
        assertNotNull(first);
        assertSame(first, NewBedwars.keepParties(first, plugin, messages));
    }

    @Test
    void networkPartiesAreDroppedWhenNetworkModeIsGone() {
        PartyManager parties = new PartyManager(mock(Plugin.class), mock(Messages.class));
        Player networkPlayer = player();
        PartySync sync = new PartySync();
        sync.partyId = "p1";
        sync.admin = networkPlayer.getUniqueId();
        sync.members = List.of(new PartySync.Member(networkPlayer.getUniqueId(), "Net"));
        parties.applyNetworkSync(sync);
        assertTrue(parties.isPlayerInParty(networkPlayer));

        parties.forgetNetworkParties();

        assertFalse(parties.isPlayerInParty(networkPlayer));
    }
}
