package com.l299l.newbedwars.npc;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextOut;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import java.util.List;

import static com.l299l.newbedwars.npc.NpcTestArenas.arena;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

class NpcHologramTextTest {
    @BeforeEach
    void setUp() {
        NewBedwars plugin = Mockito.mock(NewBedwars.class);
        Messages messages = Mockito.mock(Messages.class);
        when(messages.getRaw(ArgumentMatchers.isNull(), ArgumentMatchers.anyString()))
                .thenAnswer(inv -> "T:" + inv.getArgument(1));
        when(plugin.getMessages()).thenReturn(messages);
        NewBedwars.plugin = plugin;
    }

    @AfterEach
    void tearDown() {
        NewBedwars.plugin = null;
    }

    private static String text(RenderContext ctx, String name) {
        return TextOut.plain((Component) ctx.values().get(name));
    }

    @Test
    void groupCountsOnlyMatchingEnabledArenas() {
        IArena w1 = arena("solo_1", GameStatus.waiting, 4, 1, 2);
        IArena w2 = arena("solo_2", GameStatus.starting, 4, 1, 4);
        IArena p1 = arena("solo_3", GameStatus.playing, 4, 1, 3);
        IArena off = arena("solo_4", GameStatus.waiting, 4, 1, 1);
        when(off.isEnabled()).thenReturn(false);
        IArena other = arena("duo_1", GameStatus.playing, 4, 2, 7);

        RenderContext r = NpcHologramText.replacements(JoinNpcAction.parse("GROUP", "solo_*"), List.of(w1, w2, p1, off, other));

        assertEquals("solo_*", text(r, "group"));
        assertEquals("3", text(r, "playing"));
        assertEquals("6", text(r, "waiting"));
        assertEquals("1", text(r, "arenasfree"));
        assertEquals("solo_1", text(r, "arena"), "best = fullest arena that still has room");
        assertEquals("2", text(r, "players"));
        assertEquals("4", text(r, "max"));
    }

    @Test
    void arenaShowsItsOwnStatus() {
        IArena a = arena("castle", GameStatus.playing, 2, 4, 6);
        RenderContext r = NpcHologramText.replacements(JoinNpcAction.parse("ARENA", "castle"), List.of(a));
        assertEquals("castle", text(r, "arena"));
        assertEquals("6", text(r, "players"));
        assertEquals("8", text(r, "max"));
        assertEquals("T:GuiStatusPlaying", text(r, "status"));

        when(a.isEnabled()).thenReturn(false);
        assertEquals("T:GuiStatusDisabled", text(NpcHologramText.replacements(JoinNpcAction.parse("ARENA", "castle"), List.of(a)), "status"));
    }

    @Test
    void missingArenaUsesFallbacks() {
        RenderContext r = NpcHologramText.replacements(JoinNpcAction.parse("ARENA", "ghost"), List.of());
        assertEquals("ghost", text(r, "arena"));
        assertEquals("0", text(r, "players"));
        assertEquals("-", text(r, "status"));

        RenderContext s = NpcHologramText.replacements(JoinNpcAction.parse("SELECTOR", null), List.of());
        assertEquals("*", text(s, "group"));
        assertEquals("-", text(s, "arena"));
        assertEquals("0", text(s, "arenasfree"));
    }
}
