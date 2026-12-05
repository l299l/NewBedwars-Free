package com.l299l.newbedwars.scoreboard;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.display.TeamStyles;
import com.l299l.newbedwars.placeholder.registry.RegistryDefaults;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.text.TextParser;
import com.l299l.newbedwars.utils.TeamColorId;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ScoreboardTeamRowsTest {
    private static final Map<String, String> RAW = Map.of(
            "ScoreboardTeamFormat", "/color//initial/ &f/name/",
            "ScoreboardBedAlive", "&a✔",
            "ScoreboardTeamOut", "&c✗",
            "ScoreboardBedGone", "&e/count/",
            "ScoreboardYou", "YOU",
            "ScoreboardYouFormat", "&7/you/");

    private Player viewer;
    private ScoreboardManager manager;

    @BeforeEach
    void setUp() {
        RegistryDefaults.install();
        viewer = mock(Player.class);
        NewBedwars plugin = mock(NewBedwars.class);
        Messages messages = mock(Messages.class);
        when(plugin.getMessages()).thenReturn(messages);
        when(plugin.getLogger()).thenReturn(Logger.getAnonymousLogger());
        when(messages.rawText(any(), any(), anyString())).thenAnswer(inv -> RAW.getOrDefault((String) inv.getArgument(2), ""));
        NewBedwars.plugin = plugin;
    }

    @AfterEach
    void tearDown() {
        NewBedwars.plugin = null;
        TeamStyles.reset();
    }

    private void lines(String... lines) {
        YamlConfiguration conf = new YamlConfiguration();
        conf.set("Scoreboards.Test.Enabled", true);
        conf.set("Scoreboards.Test.Lines", List.of(lines));
        manager = new ScoreboardManager(conf);
        manager.loadScoreboards();
    }

    private static Team team(TeamColorId color, String name, boolean bedGone, int alive) {
        Team team = mock(Team.class);
        when(team.getColor()).thenReturn(color);
        when(team.getDisplayName()).thenReturn(name);
        when(team.isBedDestroyed()).thenReturn(bedGone);
        ArrayList<Player> players = new ArrayList<>();
        for (int i = 0; i < alive; i++) players.add(mock(Player.class));
        when(team.getPlayers()).thenReturn(players);
        return team;
    }

    private IArena arena(Player own, Team... teams) {
        IArena arena = mock(IArena.class);
        Map<String, Team> map = new LinkedHashMap<>();
        for (int i = 0; i < teams.length; i++) {
            map.put("t" + i, teams[i]);
            when(arena.getTeam("t" + i)).thenReturn(teams[i]);
        }
        when(arena.getTeams()).thenReturn(map);
        if (own != null) when(arena.getTeam(own)).thenReturn(teams[0]);
        return arena;
    }

    private List<SidebarRow> rows(IArena arena) {
        return manager.render("Test", arena, viewer);
    }

    private static String legacy(SidebarRow row) {
        return styled(row.left());
    }

    private static String old(String markup) {
        return styled(TextParser.parse(markup));
    }

    private static String styled(Component component) {
        StringBuilder out = new StringBuilder();
        styled(component, NamedTextColor.WHITE, out);
        return out.toString();
    }

    private static void styled(Component component, TextColor inherited, StringBuilder out) {
        TextColor color = component.color() != null ? component.color() : inherited;
        if (component instanceof TextComponent text) {
            for (char c : text.content().toCharArray()) {
                if (c == ' ') out.append(' ');
                else out.append('[').append(color.asHexString()).append(']').append(c);
            }
        }
        for (Component child : component.children()) styled(child, color, out);
    }

    @Test
    void normalTeamAliveBed() {
        lines("/teams/: /bed/ /yourteam/");
        List<SidebarRow> rows = rows(arena(null, team(TeamColorId.RED, "Red", false, 2)));
        assertEquals(1, rows.size());
        assertEquals(old("<red>R &fRed: &a✔ "), legacy(rows.get(0)));
    }

    @Test
    void bedGoneShowsCountAndOutShowsCross() {
        lines("/teams/: /bed/");
        List<SidebarRow> rows = rows(arena(null, team(TeamColorId.BLUE, "Blue", true, 3), team(TeamColorId.GREEN, "Green", true, 0)));
        assertEquals(old("<blue>B &fBlue: &e3"), legacy(rows.get(0)));
        assertEquals(old("<green>G &fGreen: &c✗"), legacy(rows.get(1)));
    }

    @Test
    void ownTeamShowsYou() {
        lines("/teams/: /bed/ /yourteam/");
        List<SidebarRow> rows = rows(arena(viewer, team(TeamColorId.RED, "Red", false, 1), team(TeamColorId.BLUE, "Blue", false, 1)));
        assertEquals(old("<red>R &fRed: &a✔ &7YOU"), legacy(rows.get(0)));
        assertEquals(old("<blue>B &fBlue: &a✔ "), legacy(rows.get(1)));
    }

    @Test
    void curlyTokensWorkToo() {
        lines("{teams}: {bed} {yourteam}");
        List<SidebarRow> rows = rows(arena(viewer, team(TeamColorId.RED, "Red", false, 1)));
        assertEquals(old("<red>R &fRed: &a✔ &7YOU"), legacy(rows.get(0)));
    }

    @Test
    void gradientTeamKeepsPlainColourTag() {
        YamlConfiguration teams = YamlConfiguration.loadConfiguration(new StringReader(
                "Teams:\n  RED:\n    Color: '#FF5555'\n    Gradient: '<gradient:#ff0000:#ffff00>'\n"));
        TeamStyles.load(teams, null);
        lines("/teams/");
        List<SidebarRow> rows = rows(arena(null, team(TeamColorId.RED, "Red", false, 1)));
        assertEquals(old("<#ff5555>R &fRed"), legacy(rows.get(0)));
    }

    @Test
    void displayNameMarkupIsShownLiterally() {
        lines("/teams/");
        List<SidebarRow> rows = rows(arena(null, team(TeamColorId.RED, "<green>X&c", false, 1)));
        assertEquals("<green>X&c", TextOut.plain(rows.get(0).left()).substring(2));
    }

    @Test
    void optionalLineHiddenWhileYourTeamEmpty() {
        lines("?/teams/ /yourteam/");
        List<SidebarRow> rows = rows(arena(viewer, team(TeamColorId.RED, "Red", false, 1), team(TeamColorId.BLUE, "Blue", false, 1)));
        assertEquals(1, rows.size());
        assertTrue(TextOut.plain(rows.get(0).left()).contains("YOU"));
    }
}
