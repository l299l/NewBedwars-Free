package com.l299l.newbedwars.parties;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.config.Messages;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PartyManagerTest {
    private Messages messages;
    private PartyManager pm;

    @BeforeEach
    void setUp() {
        Plugin plugin = mock(Plugin.class);
        messages = mock(Messages.class);
        pm = spy(new PartyManager(plugin, messages));
        doNothing().when(pm).scheduleInviteExpiry(any(), any(), any());
    }

    private Player mockPlayer(String name) {
        Player p = mock(Player.class);
        when(p.getUniqueId()).thenReturn(UUID.randomUUID());
        when(p.getName()).thenReturn(name);
        when(p.isOnline()).thenReturn(true);
        return p;
    }

    @Test
    void createPartyAddsPlayerToMap() {
        Player p = mockPlayer("Alice");
        Party party = pm.createParty(p);
        assertTrue(pm.isPlayerInParty(p));
        assertEquals(party, pm.getParty(p));
    }

    @Test
    void hasPendingInviteFalseBeforeInvite() {
        Player p = mockPlayer("Bob");
        assertFalse(pm.hasPendingInvite(p));
    }

    @Test
    void sendInviteRegistersPendingInvite() {
        Player inviter = mockPlayer("Alice");
        Player invitee = mockPlayer("Bob");
        Party party = pm.createParty(inviter);
        pm.sendInvite(inviter, invitee, party);
        assertTrue(pm.hasPendingInvite(invitee));
        assertEquals(party, pm.getPendingInvite(invitee));
    }

    @Test
    void acceptInviteAddsPlayerToPartyAndClearsPending() {
        Player inviter = mockPlayer("Alice");
        Player invitee = mockPlayer("Bob");
        Party party = pm.createParty(inviter);
        pm.sendInvite(inviter, invitee, party);
        assertTrue(pm.acceptInvite(invitee));
        assertTrue(pm.isPlayerInParty(invitee));
        assertFalse(pm.hasPendingInvite(invitee));
        assertEquals(party, pm.getParty(invitee));
    }

    @Test
    void acceptInviteReturnsFalseWithNoPendingInvite() {
        Player p = mockPlayer("Carol");
        assertFalse(pm.acceptInvite(p));
    }

    @Test
    void declineInviteRemovesPendingInvite() {
        Player inviter = mockPlayer("Alice");
        Player invitee = mockPlayer("Bob");
        Party party = pm.createParty(inviter);
        pm.sendInvite(inviter, invitee, party);
        pm.declineInvite(invitee);
        assertFalse(pm.hasPendingInvite(invitee));
        assertFalse(pm.isPlayerInParty(invitee));
    }

    @Test
    void leavePartyRemovesNonAdminMember() {
        Player admin = mockPlayer("Alice");
        Player member = mockPlayer("Bob");
        Party party = pm.createParty(admin);
        pm.sendInvite(admin, member, party);
        pm.acceptInvite(member);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(admin.getUniqueId())).thenReturn(admin);
            pm.leaveParty(member);
        }
        assertFalse(pm.isPlayerInParty(member));
        assertTrue(pm.isPlayerInParty(admin));
    }

    @Test
    void leavePartyTransfersAdminToNextMember() {
        Player admin = mockPlayer("Alice");
        Player member = mockPlayer("Bob");
        Party party = pm.createParty(admin);
        pm.sendInvite(admin, member, party);
        pm.acceptInvite(member);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(member.getUniqueId())).thenReturn(member);
            pm.leaveParty(admin);
        }
        assertFalse(pm.isPlayerInParty(admin));
        assertEquals(member.getUniqueId(), party.getAdmin());
    }

    @Test
    void leavePartySkipsOfflineMembersForAdmin() {
        Player admin = mockPlayer("Alice");
        Player offline = mockPlayer("Bob");
        Player online = mockPlayer("Carl");
        Party party = pm.createParty(admin);
        pm.sendInvite(admin, offline, party);
        pm.acceptInvite(offline);
        pm.sendInvite(admin, online, party);
        pm.acceptInvite(online);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(online.getUniqueId())).thenReturn(online);
            pm.leaveParty(admin);
        }
        assertEquals(online.getUniqueId(), party.getAdmin());
    }

    @Test
    void leavePartyFallsBackToFirstMemberWhenAllOffline() {
        Player admin = mockPlayer("Alice");
        Player first = mockPlayer("Bob");
        Player second = mockPlayer("Carl");
        Party party = pm.createParty(admin);
        pm.sendInvite(admin, first, party);
        pm.acceptInvite(first);
        pm.sendInvite(admin, second, party);
        pm.acceptInvite(second);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            pm.leaveParty(admin);
        }
        assertEquals(first.getUniqueId(), party.getAdmin());
    }

    @Test
    void disbandPartyRemovesAllMembers() {
        Player admin = mockPlayer("Alice");
        Player member = mockPlayer("Bob");
        Party party = pm.createParty(admin);
        pm.sendInvite(admin, member, party);
        pm.acceptInvite(member);
        pm.disbandParty(party);
        assertFalse(pm.isPlayerInParty(admin));
        assertFalse(pm.isPlayerInParty(member));
    }

    @Test
    void kickFromPartyRemovesTargetOnly() {
        Player admin = mockPlayer("Alice");
        Player member = mockPlayer("Bob");
        Party party = pm.createParty(admin);
        pm.sendInvite(admin, member, party);
        pm.acceptInvite(member);
        pm.kickFromParty(party, member.getUniqueId());
        assertFalse(pm.isPlayerInParty(member));
        assertTrue(pm.isPlayerInParty(admin));
    }

    @Test
    void transferAdminUpdatesAdminField() {
        Player admin = mockPlayer("Alice");
        Player member = mockPlayer("Bob");
        Party party = pm.createParty(admin);
        pm.sendInvite(admin, member, party);
        pm.acceptInvite(member);
        pm.transferAdmin(party, member.getUniqueId());
        assertEquals(member.getUniqueId(), party.getAdmin());
    }

    @Test
    void getOnlineMembersExcludesOfflinePlayers() {
        Player admin = mockPlayer("Alice");
        Player member = mockPlayer("Bob");
        Party party = pm.createParty(admin);
        pm.sendInvite(admin, member, party);
        pm.acceptInvite(member);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(admin.getUniqueId())).thenReturn(admin);
            bukkit.when(() -> Bukkit.getPlayer(member.getUniqueId())).thenReturn(null);
            List<Player> online = pm.getOnlineMembers(party);
            assertEquals(1, online.size());
            assertTrue(online.contains(admin));
        }
    }

    @Test
    void cleanupOfflinePlayerRemovesPendingInvite() {
        Player inviter = mockPlayer("Alice");
        Player invitee = mockPlayer("Bob");
        Party party = pm.createParty(inviter);
        pm.sendInvite(inviter, invitee, party);
        pm.cleanupOfflinePlayer(invitee);
        assertFalse(pm.hasPendingInvite(invitee));
    }

    @Test
    void adminQuittingPassesAdminToOnlineMember() {
        Player admin = mockPlayer("Alice");
        Player member = mockPlayer("Bob");
        Party party = pm.createParty(admin);
        party.addMember(member.getUniqueId());
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(member.getUniqueId())).thenReturn(member);
            bukkit.when(() -> Bukkit.getPlayer(admin.getUniqueId())).thenReturn(admin);
            pm.cleanupOfflinePlayer(admin);
        }
        assertTrue(party.isAdmin(member.getUniqueId()));
        assertTrue(party.getMembers().contains(admin.getUniqueId()));
        verify(messages).send(member, Msg.PARTY_YOU_ARE_ADMIN);
    }

    @Test
    void partyDisbandsWhenNoOtherMemberIsOnline() {
        Player admin = mockPlayer("Alice");
        Player member = mockPlayer("Bob");
        Party party = pm.createParty(admin);
        party.addMember(member.getUniqueId());
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(member.getUniqueId())).thenReturn(null);
            pm.cleanupOfflinePlayer(admin);
        }
        assertFalse(pm.isPlayerInParty(admin));
    }

    @Test
    void nonAdminQuittingKeepsAdmin() {
        Player admin = mockPlayer("Alice");
        Player member = mockPlayer("Bob");
        Party party = pm.createParty(admin);
        party.addMember(member.getUniqueId());
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(admin.getUniqueId())).thenReturn(admin);
            pm.cleanupOfflinePlayer(member);
        }
        assertTrue(party.isAdmin(admin.getUniqueId()));
    }

    @Test
    void disbandPartyDropsPendingInvites() {
        Player admin = mockPlayer("Alice");
        Player invitee = mockPlayer("Bob");
        Party party = pm.createParty(admin);
        pm.sendInvite(admin, invitee, party);
        pm.disbandParty(party);
        assertFalse(pm.hasPendingInvite(invitee));
        assertFalse(pm.acceptInvite(invitee));
        assertFalse(pm.isPlayerInParty(invitee));
    }

    @Test
    void kickAndTransferIgnoreNonMembers() {
        Player admin = mockPlayer("Alice");
        Party party = pm.createParty(admin);
        UUID stranger = UUID.randomUUID();
        pm.kickFromParty(party, stranger);
        pm.transferAdmin(party, stranger);
        assertTrue(party.isAdmin(admin.getUniqueId()));
        assertEquals(1, party.size());
    }

    @Test
    void acceptInviteRejectedWhenAlreadyInAnotherParty() {
        Player admin = mockPlayer("Alice");
        Player other = mockPlayer("Dave");
        Player invitee = mockPlayer("Bob");
        Party first = pm.createParty(admin);
        Party second = pm.createParty(other);
        pm.sendInvite(admin, invitee, first);
        pm.acceptInvite(invitee);
        pm.sendInvite(other, invitee, second);
        assertFalse(pm.acceptInvite(invitee));
        assertEquals(first, pm.getParty(invitee));
        assertEquals(1, second.size());
        assertFalse(pm.hasPendingInvite(invitee));
    }

    @Test
    void acceptInviteRejectedWhenPartyIsEmpty() {
        Player admin = mockPlayer("Alice");
        Player invitee = mockPlayer("Bob");
        Party party = pm.createParty(admin);
        pm.sendInvite(admin, invitee, party);
        party.getMembers().clear();
        assertFalse(pm.acceptInvite(invitee));
        assertFalse(pm.isPlayerInParty(invitee));
    }

    @Test
    void pendingInvitesPerPartyAreCapped() {
        Player admin = mockPlayer("Alice");
        Party party = pm.createParty(admin);
        for (int i = 0; i < 10; i++) {
            assertTrue(pm.canSendInvite(party));
            pm.sendInvite(admin, mockPlayer("P" + i), party);
        }
        assertFalse(pm.canSendInvite(party));
    }
}
