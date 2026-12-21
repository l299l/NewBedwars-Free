package com.l299l.newbedwars.placeholder.registry;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.parties.Party;
import com.l299l.newbedwars.parties.PartyManager;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextOut;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PartyPlaceholdersTest {
    private PartyManager manager;
    private Player player;
    private UUID leader;
    private UUID member;

    @BeforeEach
    void setUp() {
        RegistryDefaults.install();
        NewBedwars.plugin = mock(NewBedwars.class);
        manager = mock(PartyManager.class);
        when(NewBedwars.plugin.getPartyManager()).thenReturn(manager);
        player = mock(Player.class);
        leader = UUID.randomUUID();
        member = UUID.randomUUID();
        when(manager.nameOf(leader)).thenReturn("Alex");
        when(manager.nameOf(member)).thenReturn("Sam");
    }

    @AfterEach
    void tearDown() {
        NewBedwars.plugin = null;
    }

    private String value(String name) {
        return TextOut.plain(PlaceholderRegistry.get().resolve(name, RenderContext.of(player)).orElseThrow());
    }

    @Test
    void emptyWithoutAParty() {
        when(manager.getParty(player)).thenReturn(null);
        assertEquals("", value("party_leader"));
        assertEquals("", value("party_size"));
        assertEquals("", value("party_members"));
    }

    @Test
    void filledInsideAParty() {
        Party party = new Party(leader);
        party.addMember(member);
        when(manager.getParty(player)).thenReturn(party);
        assertEquals("Alex", value("party_leader"));
        assertEquals("2", value("party_size"));
        assertEquals("Alex, Sam", value("party_members"));
    }

    @Test
    void emptyWithoutPartyManager() {
        when(NewBedwars.plugin.getPartyManager()).thenReturn(null);
        assertEquals("", value("party_leader"));
    }

    @Test
    void emptyWithoutPlugin() {
        NewBedwars.plugin = null;
        assertEquals("", value("party_size"));
    }

    @Test
    void playerNamesAreNeverParsedAsMiniMessage() {
        when(manager.nameOf(leader)).thenReturn("<red>Evil");
        when(manager.nameOf(member)).thenReturn("<bold>Bad");
        Party party = new Party(leader);
        party.addMember(member);
        when(manager.getParty(player)).thenReturn(party);
        assertEquals(Component.text("<red>Evil"),
                PlaceholderRegistry.get().resolve("party_leader", RenderContext.of(player)).orElseThrow());
        assertEquals(Component.text("<red>Evil, <bold>Bad"),
                PlaceholderRegistry.get().resolve("party_members", RenderContext.of(player)).orElseThrow());
    }
}
