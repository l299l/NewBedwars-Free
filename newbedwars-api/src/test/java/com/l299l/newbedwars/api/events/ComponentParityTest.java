package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.display.NametagVisibility;
import com.l299l.newbedwars.api.mode.ModeInfo;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ComponentParityTest {
    private static final String RED = "§c";

    @Test
    void scoreboardStringAndComponentConstructorsAgree() {
        ScoreboardUpdateEvent fromStrings = new ScoreboardUpdateEvent(null, null, "x", RED + "Title", List.of(RED + "left{right}" + RED + "right", "plain"));
        ScoreboardUpdateEvent fromComponents = new ScoreboardUpdateEvent(null, null, "x", Component.text("Title", NamedTextColor.RED),
                List.of(Component.text("left", NamedTextColor.RED), Component.text("plain")),
                Arrays.asList(Component.text("right", NamedTextColor.RED), null));
        assertEquals(fromStrings.getTitle(), fromComponents.getTitle());
        assertEquals(fromStrings.getLines(), fromComponents.getLines());
        assertEquals(List.of(RED + "left{right}" + RED + "right", "plain"), fromComponents.getLines());
        assertEquals(RED + "Title", fromComponents.getTitle());
        assertEquals(2, fromComponents.getRightComponents().size());
        assertNull(fromComponents.getRightComponents().get(1));
    }

    @Test
    void scoreboardSettersAgree() {
        ScoreboardUpdateEvent byString = new ScoreboardUpdateEvent(null, null, "x", "t", List.of("a"));
        ScoreboardUpdateEvent byComponent = new ScoreboardUpdateEvent(null, null, "x", "t", List.of("a"));
        byString.setTitle(RED + "T");
        byComponent.setTitle(Component.text("T", NamedTextColor.RED));
        assertEquals(byString.getTitle(), byComponent.getTitle());
        byString.setLines(List.of("&aone"));
        byComponent.setLineComponents(List.of(Component.text("one", NamedTextColor.GREEN)));
        assertEquals(byString.getLines(), byComponent.getLines());
        assertEquals(byString.getLineComponents(), byComponent.getLineComponents());
        assertEquals("§aone", byComponent.getLines().get(0));
        byComponent.setTitle((Component) null);
        assertEquals("", byComponent.getTitle());
        assertThrows(IllegalArgumentException.class, () -> byComponent.setLineComponents(Collections.nCopies(16, Component.empty())));
        assertThrows(IllegalArgumentException.class, () -> byComponent.setRows(List.of(Component.empty()), List.of()));
        List<Component> withNull = new ArrayList<>();
        withNull.add(null);
        assertThrows(IllegalArgumentException.class, () -> byComponent.setLineComponents(withNull));
    }

    @Test
    void tablistStringAndComponentAgree() {
        TablistUpdateEvent byString = new TablistUpdateEvent(null, null, "L", RED + "H", "F", null);
        TablistUpdateEvent byComponent = new TablistUpdateEvent(null, null, "L", Component.text("H", NamedTextColor.RED), Component.text("F"), null);
        assertEquals(byString.getHeader(), byComponent.getHeader());
        assertEquals(byString.getFooter(), byComponent.getFooter());
        assertNull(byComponent.getPlayerListName());
        assertNull(byComponent.getPlayerListNameComponent());
        byString.setPlayerListName(RED + "Name");
        byComponent.setPlayerListName(Component.text("Name", NamedTextColor.RED));
        assertEquals(byString.getPlayerListName(), byComponent.getPlayerListName());
        assertEquals(RED + "Name", byComponent.getPlayerListName());
        byString.setHeader((String) null);
        byComponent.setHeader((Component) null);
        assertEquals("", byString.getHeader());
        assertEquals(Component.empty(), byComponent.getHeaderComponent());
        byComponent.setFooter(Component.text("x"));
        assertEquals("x", byComponent.getFooter());
    }

    @Test
    void bossBarStringAndComponentAgree() {
        BossBarUpdateEvent byString = new BossBarUpdateEvent(null, "Bar", RED + "Text", BarColor.RED, BarStyle.SOLID);
        BossBarUpdateEvent byComponent = new BossBarUpdateEvent(null, "Bar", null, Component.text("Text", NamedTextColor.RED), BarColor.RED, BarStyle.SOLID);
        assertEquals(byString.getText(), byComponent.getText());
        assertNull(byString.getViewer());
        assertNull(byComponent.getViewer());
        byString.setText("&bnew");
        byComponent.setText(Component.text("new", NamedTextColor.AQUA));
        assertEquals(byString.getText(), byComponent.getText());
        assertEquals("§bnew", byComponent.getText());
        byComponent.setText((Component) null);
        assertEquals("", byComponent.getText());
    }

    @Test
    void arenaChatKeepsThePlainMessageAndOffersAComponent() {
        ArenaChatEvent old = new ArenaChatEvent(null, null, "gg", false, null);
        assertEquals("gg", old.getMessage());
        assertEquals(Component.text("gg"), old.getMessageComponent());
        Component styled = Component.text("gg", NamedTextColor.RED);
        ArenaChatEvent fresh = new ArenaChatEvent(null, null, "gg", styled, true, null);
        assertEquals("gg", fresh.getMessage());
        assertSame(styled, fresh.getMessageComponent());
        assertTrue(fresh.isTeamChat());
    }

    @Test
    void newEventsDefaultsAndCancellation() {
        NametagUpdateEvent tag = new NametagUpdateEvent(null, null, null, null, null, null);
        assertEquals(Component.empty(), tag.getPrefix());
        assertEquals(NametagVisibility.ALWAYS, tag.getVisibility());
        tag.setVisibility(null);
        assertEquals(NametagVisibility.ALWAYS, tag.getVisibility());
        tag.setVisibility(NametagVisibility.NEVER);
        assertEquals(NametagVisibility.NEVER, tag.getVisibility());
        tag.setCancelled(true);
        assertTrue(tag.isCancelled());
        assertTrue(tag.getArena().isEmpty());

        ChatFormatEvent chat = new ChatFormatEvent(null, null, null, null, true, Component.text("x"));
        assertTrue(chat.isTeamChat());
        chat.setFormat(null);
        assertEquals(Component.empty(), chat.getFormat());
        chat.setCancelled(true);
        assertTrue(chat.isCancelled());

        TablistSortEvent sort = new TablistSortEvent(null, null, null, "a");
        sort.setRankKey(null);
        assertEquals("", sort.getRankKey());
    }

    @Test
    void modeInfoKeepsScoreboardsAndOldConstructorsWork() {
        ModeInfo full = new ModeInfo("M", null, null, null, null, 0, 0, false, "T", Map.of("Waiting", "Lobby"));
        assertEquals(Map.of("Waiting", "Lobby"), full.getScoreboards());
        assertEquals(Map.of(), new ModeInfo("M", null, null, null, null, 0, 0, false, "T").scoreboards());
        assertEquals(Map.of(), new ModeInfo("M", null, null, null, null, 0, 0, false).scoreboards());
        assertEquals(Map.of(), new ModeInfo("M", null, null, null, null, 0, 0, false, null, null).scoreboards());
        assertThrows(UnsupportedOperationException.class, () -> full.scoreboards().put("x", "y"));
    }
}
