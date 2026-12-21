package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.events.ArenaMessageEvent;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.config.Updater;
import com.l299l.newbedwars.config.properties.LangMessages;
import com.l299l.newbedwars.placeholder.registry.RegistryDefaults;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextOut;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.RegisteredListener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ArenaMessageEventTest {
    private MockedStatic<Bukkit> bukkit;
    private PluginManager pm;
    private IArena arena;
    private Messages messages;
    private RegisteredListener registered;
    private Consumer<ArenaMessageEvent> handler = e -> {};

    @BeforeEach
    void setUp() {
        RegistryDefaults.install();
        NewBedwars plugin = mock(NewBedwars.class);
        when(plugin.getLangMessages()).thenReturn(mock(LangMessages.class));
        NewBedwars.plugin = plugin;
        messages = new Messages(plugin, mock(Updater.class));
        bukkit = mockStatic(Bukkit.class);
        pm = mock(PluginManager.class);
        bukkit.when(Bukkit::getPluginManager).thenReturn(pm);
        arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn("A1");
        doAnswer(inv -> {
            if (inv.getArgument(0) instanceof ArenaMessageEvent event) handler.accept(event);
            return null;
        }).when(pm).callEvent(any());
    }

    @AfterEach
    void tearDown() {
        if (registered != null) ArenaMessageEvent.getHandlerList().unregister(registered);
        bukkit.close();
        NewBedwars.plugin = null;
    }

    private void listen() {
        registered = new RegisteredListener(new Listener() { }, (listener, event) -> { }, EventPriority.NORMAL,
                mock(Plugin.class), false);
        ArenaMessageEvent.getHandlerList().register(registered);
    }

    @Test
    void withoutListenersNoEventIsBuiltAndTheTextIsKept() {
        Component text = Component.text("hello");
        assertSame(text, ApiEvents.arenaMessage(arena, "PlayerDeath", mock(Player.class), text));
        verify(pm, never()).callEvent(any());
    }

    @Test
    void theEventCarriesKeyViewerAndText() {
        listen();
        Player viewer = mock(Player.class);
        ApiEvents.arenaMessage(arena, "BedDestroyed", viewer, Component.text("x"));
        ArgumentCaptor<ArenaMessageEvent> captor = ArgumentCaptor.forClass(ArenaMessageEvent.class);
        verify(pm).callEvent(captor.capture());
        assertEquals("BedDestroyed", captor.getValue().getMessageKey());
        assertSame(viewer, captor.getValue().getViewer());
        assertEquals("x", TextOut.plain(captor.getValue().getText()));
        assertEquals("A1", captor.getValue().getArena().getName());
    }

    @Test
    void aListenerCanReplaceTheTextAndCancelWhichHidesIt() {
        listen();
        handler = e -> e.setText(Component.text("changed"));
        assertEquals("changed", TextOut.plain(ApiEvents.arenaMessage(arena, "K", mock(Player.class), Component.text("x"))));
        handler = e -> e.setCancelled(true);
        assertNull(ApiEvents.arenaMessage(arena, "K", mock(Player.class), Component.text("x")));
    }

    @Test
    void eachViewerGetsHisOwnTextOrNothingThroughTheMessageSender() {
        listen();
        Player alice = mock(Player.class);
        Player bob = mock(Player.class);
        Player carol = mock(Player.class);
        handler = e -> {
            if (e.getViewer() == alice) e.setText(Component.text("hi Alice"));
            if (e.getViewer() == bob) e.setCancelled(true);
        };
        for (Player viewer : new Player[]{alice, bob, carol}) {
            messages.sendRaw(viewer, "plain", RenderContext.server(),
                    text -> ApiEvents.arenaMessage(arena, "Key", viewer, text));
        }
        ArgumentCaptor<Component> sent = ArgumentCaptor.forClass(Component.class);
        verify(alice).sendMessage(sent.capture());
        assertEquals("hi Alice", TextOut.plain(sent.getValue()));
        verify(bob, never()).sendMessage(any(Component.class));
        verify(carol).sendMessage(sent.capture());
        assertEquals("plain", TextOut.plain(sent.getValue()));
    }

    @Test
    void titlesAndActionBarsGoThroughTheSameFilter() {
        listen();
        Player alice = mock(Player.class);
        Player bob = mock(Player.class);
        handler = e -> {
            if (e.getViewer() == bob) e.setCancelled(true);
            else e.setText(Component.text("T!"));
        };
        messages.sendRaw(alice, "[actionbar]bar", RenderContext.server(), text -> ApiEvents.arenaMessage(arena, "K", alice, text));
        messages.sendRaw(bob, "[actionbar]bar", RenderContext.server(), text -> ApiEvents.arenaMessage(arena, "K", bob, text));
        ArgumentCaptor<Component> bar = ArgumentCaptor.forClass(Component.class);
        verify(alice).sendActionBar(bar.capture());
        assertEquals("T!", TextOut.plain(bar.getValue()));
        verify(bob, never()).sendActionBar(any(Component.class));
    }
}
