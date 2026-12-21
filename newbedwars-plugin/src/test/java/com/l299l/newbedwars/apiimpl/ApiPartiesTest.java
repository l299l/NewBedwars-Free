package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.party.PartyProvider;
import com.l299l.newbedwars.api.party.PartyResult;
import com.l299l.newbedwars.api.party.PartyService;
import com.l299l.newbedwars.api.view.PartyView;
import com.l299l.newbedwars.apiimpl.adapter.AddonGuard;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.parties.Party;
import com.l299l.newbedwars.parties.PartyLookup;
import com.l299l.newbedwars.parties.PartyManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ApiPartiesTest {
    private MockedStatic<Bukkit> bukkit;
    private PartyManager manager;
    private Messages messages;
    private final PartyService service = new ApiParties();
    private Player alice;
    private Player bob;

    @BeforeEach
    void setUp() {
        bukkit = mockStatic(Bukkit.class);
        bukkit.when(Bukkit::isPrimaryThread).thenReturn(true);
        messages = mock(Messages.class);
        manager = new PartyManager(mock(Plugin.class), messages) {
            @Override
            protected void scheduleInviteExpiry(Player inviter, Player invitee, Party party) {
            }
        };
        NewBedwars.plugin = mock(NewBedwars.class);
        when(NewBedwars.plugin.getPartyManager()).thenReturn(manager);
        when(NewBedwars.plugin.getMessages()).thenReturn(messages);
        alice = player("Alice");
        bob = player("Bob");
    }

    @AfterEach
    void tearDown() {
        NewBedwars.plugin = null;
        AddonGuard.reset();
        bukkit.close();
    }

    private Player player(String name) {
        Player player = mock(Player.class);
        UUID id = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(id);
        when(player.getName()).thenReturn(name);
        when(player.isOnline()).thenReturn(true);
        bukkit.when(() -> Bukkit.getPlayer(id)).thenReturn(player);
        return player;
    }

    @Test
    void createInviteAcceptTransferKickAndDisband() {
        assertEquals(PartyResult.SUCCESS, service.createParty(alice));
        assertEquals(PartyResult.ALREADY_IN_PARTY, service.createParty(alice));
        assertEquals(PartyResult.SELF, service.invite(alice, alice));
        assertEquals(PartyResult.SUCCESS, service.invite(alice, bob));
        verify(messages).send(eq(bob), eq(Msg.PARTY_INVITE_RECEIVED), any());
        assertEquals(PartyResult.NO_INVITE, service.accept(bob, player("Eve")));
        assertEquals(PartyResult.SUCCESS, service.accept(bob, alice));
        assertEquals(PartyResult.NOT_LEADER, service.kick(bob, alice));
        assertEquals(PartyResult.SELF, service.kick(alice, alice));
        assertEquals(PartyResult.SELF, service.transferLeader(alice, alice));
        assertEquals(PartyResult.SUCCESS, service.transferLeader(alice, bob));
        assertEquals(PartyResult.SUCCESS, service.kick(bob, alice));
        assertEquals(PartyResult.NOT_MEMBER, service.kick(bob, alice));
        assertEquals(PartyResult.SUCCESS, service.disband(bob));
        verify(messages).send(bob, Msg.PARTY_DISBANDED);
        assertEquals(PartyResult.NOT_IN_PARTY, service.disband(bob));
        assertEquals(PartyResult.NOT_IN_PARTY, service.leave(bob));
    }

    @Test
    void leavingAPartyOfTwoDisbandsIt() {
        service.invite(alice, bob);
        service.accept(bob, alice);
        assertEquals(PartyResult.SUCCESS, service.leave(bob));
        assertNull(manager.getParty(alice));
    }

    @Test
    void offlineTargetsAndNullPlayersAreRefused() {
        when(bob.isOnline()).thenReturn(false);
        assertEquals(PartyResult.TARGET_OFFLINE, service.invite(alice, bob));
        assertNull(manager.getParty(alice));
        assertThrows(IllegalArgumentException.class, () -> service.leave(null));
    }

    private static PartyView view(UUID leader, List<UUID> members) {
        PartyView view = mock(PartyView.class);
        when(view.getLeader()).thenReturn(leader);
        when(view.getMembers()).thenReturn(members);
        return view;
    }

    @Test
    void theLastProviderWinsAndRemovingItRestoresThePreviousOne() {
        Plugin first = mock(Plugin.class);
        Plugin second = mock(Plugin.class);
        NewBedwarsApiImpl api = new NewBedwarsApiImpl();
        manager.createParty(alice);
        Party own = manager.getParty(alice);
        assertSame(own, PartyLookup.of(alice));
        api.registerPartyProvider(first, id -> view(bob.getUniqueId(), List.of(bob.getUniqueId(), id)));
        api.registerPartyProvider(second, id -> null);
        try {
            assertNull(PartyLookup.of(alice));
            assertTrue(api.unregisterPartyProvider(second));
            Party provided = PartyLookup.of(alice);
            assertNotNull(provided);
            assertEquals(bob.getUniqueId(), provided.getAdmin());
            assertEquals(2, provided.size());
        } finally {
            api.unregisterAll(first);
            api.unregisterAll(second);
        }
        assertSame(own, PartyLookup.of(alice));
    }

    @Test
    void aBrokenProviderOrOneWithoutThePlayerIsHandled() {
        Plugin owner = mock(Plugin.class);
        NewBedwarsApiImpl api = new NewBedwarsApiImpl();
        PartyProvider broken = id -> {
            throw new IllegalStateException("boom");
        };
        api.registerPartyProvider(owner, broken);
        try {
            assertNull(PartyLookup.of(alice));
            api.registerPartyProvider(owner, id -> view(bob.getUniqueId(), List.of(bob.getUniqueId())));
            assertNull(PartyLookup.of(alice));
        } finally {
            api.unregisterAll(owner);
        }
        assertThrows(IllegalArgumentException.class, () -> api.registerPartyProvider(owner, null));
    }
}
