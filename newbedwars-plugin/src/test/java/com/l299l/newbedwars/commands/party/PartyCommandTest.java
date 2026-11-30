package com.l299l.newbedwars.commands.party;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.parties.Party;
import com.l299l.newbedwars.parties.PartyManager;
import com.l299l.newbedwars.text.RenderContext;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class PartyCommandTest {
    private Messages mockMessages;
    private PartyManager pm;
    private PartyCommand cmd;
    private Player p1, p2;

    @BeforeEach
    void setUp() {
        mockMessages = mock(Messages.class);
        when(mockMessages.getMsg(any(Player.class), anyString())).thenAnswer(inv -> inv.getArgument(1));
        Plugin plugin = mock(Plugin.class);

        pm = new PartyManager(plugin, mockMessages) {
            @Override
            protected void scheduleInviteExpiry(Player inviter, Player invitee, Party party) {

            }
        };

        NewBedwars mockPlugin = mock(NewBedwars.class);
        NewBedwars.plugin = mockPlugin;
        when(mockPlugin.getMessages()).thenReturn(mockMessages);
        when(mockPlugin.getPartyManager()).thenReturn(pm);

        p1 = mockPlayer("Alice");
        p2 = mockPlayer("Bob");

        cmd = new PartyCommand();
    }

    @AfterEach
    void tearDown() {
        NewBedwars.plugin = null;
    }

    private Player mockPlayer(String name) {
        Player p = mock(Player.class);
        when(p.getUniqueId()).thenReturn(UUID.randomUUID());
        when(p.getName()).thenReturn(name);
        when(p.hasPermission("newbedwars.party")).thenReturn(true);
        return p;
    }

    @Test
    void noArgs_outputsHelpLines() {
        cmd.onCommand(p1, null, "party", new String[]{});
        verify(mockMessages).render(eq(p1), eq(Msg.PARTY_HELP), any(RenderContext.class));
    }

    @Test
    void inviteSelf_sendsError() {
        cmd.onCommand(p1, null, "party", new String[]{"invite", "Alice"});
        verify(mockMessages).send(p1, Msg.PARTY_CANT_INVITE_SELF);
    }

    @Test
    void inviteOfflinePlayer_sendsPlayerNotFound() {
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer("Nobody")).thenReturn(null);
            cmd.onCommand(p1, null, "party", new String[]{"invite", "Nobody"});
        }
        verify(mockMessages).send(eq(p1), eq(Msg.PARTY_PLAYER_NOT_FOUND), any(RenderContext.class));
    }

    @Test
    void inviteOnlinePlayer_createsPartyAndRegistersInvite() {
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer("Bob")).thenReturn(p2);
            cmd.onCommand(p1, null, "party", new String[]{"invite", "Bob"});
        }
        verify(mockMessages).send(eq(p1), eq(Msg.PARTY_INVITE_SENT), any(RenderContext.class));
        verify(mockMessages).send(eq(p2), eq(Msg.PARTY_INVITE_RECEIVED), any(RenderContext.class));
        assertTrue(pm.hasPendingInvite(p2));
        assertTrue(pm.isPlayerInParty(p1));
    }

    @Test
    void acceptWithNoPendingInvite_sendsError() {
        cmd.onCommand(p2, null, "party", new String[]{"accept"});
        verify(mockMessages).send(p2, Msg.PARTY_NO_PENDING_INVITE);
    }

    @Test
    void acceptInvite_addsToPartyAndNotifiesMembers() {
        Party party = pm.createParty(p1);
        pm.sendInvite(p1, p2, party);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(p1.getUniqueId())).thenReturn(p1);
            cmd.onCommand(p2, null, "party", new String[]{"accept"});
        }

        verify(mockMessages).send(eq(p2), eq(Msg.PARTY_ACCEPTED), any(RenderContext.class));
        verify(mockMessages).send(eq(p1), eq(Msg.PARTY_MEMBER_JOINED), any(RenderContext.class));
        assertTrue(pm.isPlayerInParty(p2));
    }

    @Test
    void denyWithNoPendingInvite_sendsError() {
        cmd.onCommand(p2, null, "party", new String[]{"deny"});
        verify(mockMessages).send(p2, Msg.PARTY_NO_PENDING_INVITE);
    }

    @Test
    void denyInvite_removesInviteAndNotifiesAdmin() {
        Party party = pm.createParty(p1);
        pm.sendInvite(p1, p2, party);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(p1.getUniqueId())).thenReturn(p1);
            cmd.onCommand(p2, null, "party", new String[]{"deny"});
        }

        assertFalse(pm.hasPendingInvite(p2));
        assertFalse(pm.isPlayerInParty(p2));
        verify(mockMessages).send(eq(p2), eq(Msg.PARTY_DENIED), any(RenderContext.class));
        verify(mockMessages).send(eq(p1), eq(Msg.PARTY_MEMBER_DENIED), any(RenderContext.class));
    }

    @Test
    void leaveWithNoParty_sendsError() {
        cmd.onCommand(p1, null, "party", new String[]{"leave"});
        verify(mockMessages).send(p1, Msg.PARTY_NO_PARTY);
    }

    @Test
    void kickAsNonAdmin_sendsNotAdminError() {
        Party party = pm.createParty(p1);
        pm.sendInvite(p1, p2, party);
        pm.acceptInvite(p2);

        cmd.onCommand(p2, null, "party", new String[]{"kick", "Alice"});
        verify(mockMessages).send(p2, Msg.PARTY_NOT_ADMIN);
    }

    @Test
    void adminTransferAsNonAdmin_sendsNotAdminError() {
        Party party = pm.createParty(p1);
        pm.sendInvite(p1, p2, party);
        pm.acceptInvite(p2);
        cmd.onCommand(p2, null, "party", new String[]{"admin", "Alice"});
        verify(mockMessages).send(p2, Msg.PARTY_NOT_ADMIN);
    }

    @Test
    void acceptWhileAlreadyInPartyIsRejected() {
        Party mine = pm.createParty(p2);
        Player p3 = mockPlayer("Carol");
        Party theirs = pm.createParty(p3);
        pm.sendInvite(p3, p2, theirs);

        cmd.onCommand(p2, null, "party", new String[]{"accept"});

        verify(mockMessages).send(p2, Msg.PARTY_ALREADY_IN_PARTY);
        verify(mockMessages, never()).send(eq(p2), eq(Msg.PARTY_ACCEPTED), any(RenderContext.class));
        assertEquals(mine, pm.getParty(p2));
        assertEquals(1, theirs.size());
    }

    @Test
    void acceptOfEmptyPartyReportsNoInviteInsteadOfAccepted() {
        Party party = pm.createParty(p1);
        pm.sendInvite(p1, p2, party);
        party.getMembers().clear();

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            cmd.onCommand(p2, null, "party", new String[]{"accept"});
        }

        verify(mockMessages).send(p2, Msg.PARTY_NO_PENDING_INVITE);
        verify(mockMessages, never()).send(eq(p2), eq(Msg.PARTY_ACCEPTED), any(RenderContext.class));
        assertFalse(pm.isPlayerInParty(p2));
    }

    @Test
    void inviteBeyondTheLimitIsRejected() {
        Party party = pm.createParty(p1);
        for (int i = 0; i < 10; i++) pm.sendInvite(p1, mockPlayer("P" + i), party);
        Player extra = mockPlayer("Extra");
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer("Extra")).thenReturn(extra);
            cmd.onCommand(p1, null, "party", new String[]{"invite", "Extra"});
        }
        verify(mockMessages).send(p1, Msg.PARTY_TOO_MANY_INVITES);
        assertFalse(pm.hasPendingInvite(extra));
    }
}
