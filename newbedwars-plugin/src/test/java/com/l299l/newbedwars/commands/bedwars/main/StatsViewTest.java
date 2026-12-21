package com.l299l.newbedwars.commands.bedwars.main;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.gui.GUIManager;
import com.l299l.newbedwars.gui.configuration.game.guis.ProfileGUI;
import com.l299l.newbedwars.player.PlayerManager;
import com.l299l.newbedwars.player.PlayerStats;
import com.l299l.newbedwars.testsupport.MockServerExtension;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.text.TextRenderer;
import com.l299l.newbedwars.utils.TimeUtils;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockServerExtension.class)
class StatsViewTest {
    private static final PlayerStats STATS = new PlayerStats(5, 2, 0, 0, 0, 0, 7, 3, 4, 43_500L, 0L, 0L);

    private Messages messages;
    private PlayerManager players;
    private Player player;

    @BeforeEach
    void setUp() {
        YamlConfiguration english = YamlConfiguration.loadConfiguration(new InputStreamReader(
                StatsViewTest.class.getResourceAsStream("/language/en.yml"), StandardCharsets.UTF_8));
        messages = mock(Messages.class);
        when(messages.rawText(any(), any(), anyString())).thenAnswer(call -> english.getString(call.getArgument(2)));
        players = mock(PlayerManager.class);
        NewBedwars plugin = mock(NewBedwars.class);
        NewBedwars.plugin = plugin;
        when(plugin.getMessages()).thenReturn(messages);
        when(plugin.getPlayerManager()).thenReturn(players);
        player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getName()).thenReturn("Steve");
    }

    @AfterEach
    void tearDown() {
        NewBedwars.plugin = null;
    }

    private String sent(MessageKey key) {
        ArgumentCaptor<RenderContext> context = ArgumentCaptor.forClass(RenderContext.class);
        verify(messages).send(eq(player), eq(key), context.capture());
        return TextOut.plain(TextRenderer.render(key, context.getValue()));
    }

    private String playtime(long seconds) {
        return TextOut.plain(TimeUtils.formatPlaytime(player, seconds));
    }

    @Test
    void playtimeIsShownInHoursAndMinutes() {
        assertEquals("0m", playtime(0));
        assertEquals("0m", playtime(59));
        assertEquals("5m", playtime(300));
        assertEquals("59m", playtime(3599));
        assertEquals("1h 00m", playtime(3600));
        assertEquals("12h 05m", playtime(43_500));
    }

    @Test
    void chatShowsStreaksAndPlaytime() {
        StatsCommand.sendStatsChat(player, "Steve", STATS, null);

        assertEquals("Win Streak: 3  Best: 4", sent(Msg.STATS_WIN_STREAK));
        assertEquals("Playtime: 12h 05m", sent(Msg.STATS_PLAYTIME));
    }

    @Test
    void chatShowsZeroForMissingData() {
        StatsCommand.sendStatsChat(player, "Steve", PlayerStats.empty(), null);

        assertEquals("Win Streak: 0  Best: 0", sent(Msg.STATS_WIN_STREAK));
        assertEquals("Playtime: 0m", sent(Msg.STATS_PLAYTIME));
    }

    @Test
    void profileShowsStreaksAndPlaytime() {
        when(players.getStats("Steve")).thenReturn(STATS);

        ItemStack item = new ProfileGUI(mock(GUIManager.class), player, player).getInventory().getItem(24);

        assertEquals(Material.CLOCK, item.getType());
        assertEquals("Streaks & Playtime", TextOut.plain(item.getItemMeta().displayName()));
        List<String> lore = item.getItemMeta().lore().stream().map(TextOut::plain).toList();
        assertEquals(List.of("Win Streak: 3", "Best Win Streak: 4", "Playtime: 12h 05m"), lore);
    }
}
