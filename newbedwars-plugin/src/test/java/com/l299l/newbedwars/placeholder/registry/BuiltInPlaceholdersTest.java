package com.l299l.newbedwars.placeholder.registry;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.display.TeamStyles;
import com.l299l.newbedwars.testsupport.TabText;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.text.TextRenderer;
import org.bukkit.Bukkit;
import com.l299l.newbedwars.utils.TeamColorId;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class BuiltInPlaceholdersTest {
    private String savedServerName;
    private Player viewer;
    private Player target;
    private IArena arena;
    private Team team;
    private Messages messages;

    @BeforeEach
    void setUp() {
        RegistryDefaults.install();
        savedServerName = Properties.ServerName;
        Properties.ServerName = "MyNet";
        viewer = mock(Player.class);
        when(viewer.getName()).thenReturn("Viewer");
        target = mock(Player.class);
        UUID id = UUID.randomUUID();
        when(target.getUniqueId()).thenReturn(id);
        when(target.getName()).thenReturn("Alex");
        when(target.getPing()).thenReturn(42);
        when(target.getHealth()).thenReturn(17.6);
        arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn("castle");
        when(arena.getActivePlayerCount()).thenReturn(5);
        when(arena.getMaxPlayers()).thenReturn(8);
        when(arena.getMinPlayers()).thenReturn(2);
        when(arena.getNextGamePhase()).thenReturn("Bed Gone");
        when(arena.getCurrentGamePhase()).thenReturn("Diamond II");
        when(arena.getPhaseTime()).thenReturn(75);
        when(arena.getGameTime()).thenReturn(30);
        when(arena.status()).thenReturn(GameStatus.starting);
        GamePlayer gp = mock(GamePlayer.class);
        when(gp.getKills()).thenReturn(4);
        when(gp.getFinalKills()).thenReturn(2);
        when(gp.getBedsBroken()).thenReturn(1);
        when(arena.getPlayer(id)).thenReturn(gp);
        team = mock(Team.class);
        when(team.getColor()).thenReturn(TeamColorId.BLUE);
        when(team.getDisplayName()).thenReturn("blue");
        ArrayList<Player> members = new ArrayList<>(List.of(target, viewer));
        when(team.getPlayers()).thenReturn(members);
        when(arena.getTeam(target)).thenReturn(team);
        NewBedwars plugin = mock(NewBedwars.class);
        messages = mock(Messages.class);
        when(plugin.getMessages()).thenReturn(messages);
        when(messages.languageCode(any())).thenReturn("pl");
        NewBedwars.plugin = plugin;
    }

    @AfterEach
    void tearDown() {
        Properties.ServerName = savedServerName;
        NewBedwars.plugin = null;
    }

    private RenderContext ctx() {
        return RenderContext.about(viewer, target).arena(arena);
    }

    private void sameAsTablist(String template) {
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn(List.of(viewer, target));
            assertEquals(TabText.render(template, viewer, arena, target), TextRenderer.renderLegacy(template, ctx()), template);
        }
    }

    @Test
    void tablistTokensRenderTheSameAsTheOldTokenMap() {
        sameAsTablist("{arena} {players}/{maxPlayers} min {minPlayers} {phase} {phaseTime} {gameTime}");
        sameAsTablist("{teamColor}[{teamShort}] {teamName} {player}");
        sameAsTablist("K{kills} F{finalKills} B{bedsBroken} {server}");
        sameAsTablist("{online} online");
        sameAsTablist("&a{player} &7- {unknown}");
    }

    @Test
    void serverGroup() {
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn(List.of(viewer, target, viewer));
            assertEquals("MyNet MyNet MyNet 3", TextOut.plain(TextRenderer.render("/server/ /servername/ /server_name/ /online/", ctx())));
        }
        String dt = TextOut.plain(TextRenderer.render("/datetime/|/date/", RenderContext.server()));
        assertTrue(dt.matches("\\d\\d/\\d\\d/\\d\\d \\d\\d:\\d\\d:\\d\\d\\|\\d+/\\d+/\\d+"), dt);
    }

    @Test
    void serverNameKeepsLegacyColors() {
        Properties.ServerName = "&6Net";
        assertEquals("§6Net", TextRenderer.renderLegacy("/servername/", RenderContext.server()));
    }

    @Test
    void playerGroup() {
        assertEquals("Alex 42 18 pl", TextOut.plain(TextRenderer.render("/player/ /ping/ /health/ /language/", ctx())));
        assertEquals("4 2 1", TextOut.plain(TextRenderer.render("/player.stats.kills/ /player.stats.final_kills/ /player.stats.beds_broken/", ctx())));
        assertEquals("0 0 0", TextOut.plain(TextRenderer.render("/player.stats.kills/ /kills/ /bedsbroken/", RenderContext.about(viewer, viewer).arena(arena))));
        assertEquals("", TextOut.plain(TextRenderer.render("/player/", RenderContext.server())));
    }

    @Test
    void arenaGroup() {
        assertEquals("castle castle castle 5/8 min 2 Bed Gone Diamond II 1m 15s 30s",
                TextOut.plain(TextRenderer.render("/arena/ /map/ /arena_name/ /players/\\/8 min /minplayers/ /phase/ /currentphase/ /phaseTime/ /gameTime/", ctx())
                        .replaceText(b -> b.matchLiteral("\\/").replacement("/"))));
        assertEquals("", TextOut.plain(TextRenderer.render("/arena/", RenderContext.of(viewer))));
    }

    @Test
    void statusRendersTheLanguageTextWithTheTimeToken() {
        when(messages.rawText(any(), any(), eq(Msg.SCOREBOARD_STATUS_STARTING.name()))).thenReturn("&eStarting in /time/");
        assertEquals("§eStarting in 1m 15s", TextRenderer.renderLegacy("/status/", ctx()));
    }

    @Test
    void teamGroup() {
        assertEquals("§9[B] blue", TextRenderer.renderLegacy("/teamColor/[/teamShort/] /teamName/", ctx()));
        assertEquals("#5555FF 2", TextOut.plain(TextRenderer.render("/team_hex/ /team_players/", ctx())));
        assertEquals("", TextOut.plain(TextRenderer.render("/teamName/", RenderContext.of(viewer).arena(arena))));
        assertEquals("blue", TextOut.plain(TextRenderer.render("/teamName/", RenderContext.of(viewer).team(team))));
    }

    @Test
    void teamStylePlaceholdersFollowTeamsYml() {
        TeamStyles.load(YamlConfiguration.loadConfiguration(new StringReader("""
                Teams:
                  BLUE:
                    Name: "Ocean"
                    Short: "OC"
                    Color: "#1E3A8A"
                    Gradient: "<gradient:#1E3A8A:#3B82F6>"
                """)), null);
        try {
            assertEquals("#1E3A8A", TextOut.plain(TextRenderer.render("/team_hex/", ctx())));
            assertEquals("OC blue", TextOut.plain(TextRenderer.render("/teamShort/ /teamName/", ctx())));
            assertEquals("Ocean", TextOut.plain(TextRenderer.render("/teamGlobalName/", ctx())));
            assertEquals("blue", TextOut.plain(TextRenderer.render("/team_colored/", ctx())));
            assertEquals("\u00a7x\u00a71\u00a7e\u00a73\u00a7a\u00a78\u00a7a[OC]", TextRenderer.renderLegacy("/teamColor/[/teamShort/]", ctx()));
            assertTrue(TextRenderer.renderLegacy("/teamColored/", ctx()).contains("\u00a7x"));
        } finally {
            TeamStyles.reset();
        }
    }

    @Test
    void teamNamePlaceholdersAreTheSameWithAndWithoutUnderscores() {
        assertEquals("blue", TextOut.plain(TextRenderer.render("/team_name/", ctx())));
        assertEquals("\u00a79blue", TextRenderer.renderLegacy("/teamColored/", ctx()).replace("\u00a7r", ""));
    }

    @Test
    void nextAndCurrentPhaseHaveClearNames() {
        assertEquals("Bed Gone Diamond II Bed Gone", TextOut.plain(TextRenderer.render("/phase/ /current_phase/ /next_phase/", ctx())));
    }

    @Test
    void startInShowsOnlyWhileStarting() {
        assertEquals("75 1m 15s", TextOut.plain(TextRenderer.render("/start_in/ /start_in_formatted/", ctx())));
        when(arena.status()).thenReturn(GameStatus.playing);
        assertEquals("", TextOut.plain(TextRenderer.render("/start_in/", ctx())));
        assertEquals("", TextOut.plain(TextRenderer.render("/start_in_formatted/", ctx())));
        assertEquals("", TextOut.plain(TextRenderer.render("/start_in/", RenderContext.of(viewer))));
    }

    @Test
    void bedsAliveCountsTeamsWithABed() {
        Team gone = mock(Team.class);
        when(gone.isAlive()).thenReturn(true);
        when(gone.isBedDestroyed()).thenReturn(true);
        Team out = mock(Team.class);
        when(out.isAlive()).thenReturn(false);
        Team fine = mock(Team.class);
        when(fine.isAlive()).thenReturn(true);
        Map<String, Team> teams = new LinkedHashMap<>();
        teams.put("a", gone);
        teams.put("b", out);
        teams.put("c", fine);
        teams.put("d", team);
        when(team.isAlive()).thenReturn(true);
        when(arena.getTeams()).thenReturn(teams);
        assertEquals("", TextOut.plain(TextRenderer.render("/beds_alive/", ctx())));
        when(arena.status()).thenReturn(GameStatus.playing);
        assertEquals("2", TextOut.plain(TextRenderer.render("/beds_alive/", ctx())));
        assertEquals("", TextOut.plain(TextRenderer.render("/beds_alive/", RenderContext.of(viewer))));
    }

    @Test
    void teamPlayersAliveSkipsSpectators() {
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(viewer)));
        assertEquals("2 1", TextOut.plain(TextRenderer.render("/team_players/ /team_players_alive/", ctx())));
        assertEquals("", TextOut.plain(TextRenderer.render("/team_players_alive/", RenderContext.of(viewer).arena(arena))));
    }
}
