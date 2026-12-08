package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.api.NewBedwarsAPI;
import com.l299l.newbedwars.api.events.BossBarUpdateEvent;
import com.l299l.newbedwars.api.events.ScoreboardUpdateEvent;
import com.l299l.newbedwars.api.events.TablistUpdateEvent;
import com.l299l.newbedwars.apiimpl.adapter.ApiRegistrations;
import com.l299l.newbedwars.text.TextOut;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.plugin.ServicesManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class TextBridgeServiceTest {
    private MockedStatic<Bukkit> bukkit;

    @BeforeEach
    void setUp() {
        bukkit = mockStatic(Bukkit.class);
        NewBedwarsAPI api = mock(NewBedwarsAPI.class);
        when(api.getText()).thenReturn(new ApiText(new ApiRegistrations(), new ApiMessages()));
        ServicesManager services = mock(ServicesManager.class);
        when(services.load(NewBedwarsAPI.class)).thenReturn(api);
        bukkit.when(Bukkit::getServicesManager).thenReturn(services);
    }

    @AfterEach
    void tearDown() {
        bukkit.close();
    }

    @Test
    void stringSettersAreParsedWithThePluginParserAndMixFormats() {
        TablistUpdateEvent tab = new TablistUpdateEvent(null, null, "L", "h", "f", null);
        tab.setHeader("<red>a</red>&bb&#FF8800c");
        Component header = tab.getHeaderComponent();
        assertEquals("abc", TextOut.plain(header));
        assertEquals(TextColor.color(0xFF8800), header.children().get(header.children().size() - 1).color());
        assertEquals(TextOut.legacy(header), tab.getHeader());
    }

    @Test
    void gettersReturnTheSameLegacyTextTheOldApiDid() {
        Component title = Component.text("Title", NamedTextColor.GOLD);
        ScoreboardUpdateEvent board = new ScoreboardUpdateEvent(null, null, "S", title, List.of(title), null);
        assertEquals(TextOut.legacy(title), board.getTitle());
        assertEquals(List.of(TextOut.legacy(title)), board.getLines());
        BossBarUpdateEvent bar = new BossBarUpdateEvent(null, "B", null, title, BarColor.RED, BarStyle.SOLID);
        assertEquals("§6Title", bar.getText());
        bar.setText("&aNew");
        assertEquals("New", TextOut.plain(bar.getTextComponent()));
        assertEquals(NamedTextColor.GREEN, bar.getTextComponent().color() != null ? bar.getTextComponent().color()
                : bar.getTextComponent().children().get(0).color());
    }

    @Test
    void stringConstructorsGoThroughTheSameParser() {
        ScoreboardUpdateEvent board = new ScoreboardUpdateEvent(null, null, "S", "<red>T", List.of("l{right}<blue>r"));
        assertEquals("T", TextOut.plain(board.getTitleComponent()));
        assertEquals("l", TextOut.plain(board.getLineComponents().get(0)));
        assertEquals("r", TextOut.plain(board.getRightComponents().get(0)));
        assertEquals(List.of("l{right}§9r"), board.getLines());
    }
}
