package com.l299l.newbedwars.display;

import com.google.gson.Gson;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.utils.TeamColor;
import com.l299l.newbedwars.utils.TeamColorId;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class TeamStylesTest {
    private static final Map<TeamColorId, String> LEGACY_HEX = Map.ofEntries(
            Map.entry(TeamColorId.BLACK, "#000000"), Map.entry(TeamColorId.DARK_BLUE, "#0000AA"),
            Map.entry(TeamColorId.DARK_GREEN, "#00AA00"), Map.entry(TeamColorId.DARK_AQUA, "#00AAAA"),
            Map.entry(TeamColorId.DARK_RED, "#AA0000"), Map.entry(TeamColorId.DARK_PURPLE, "#AA00AA"),
            Map.entry(TeamColorId.GOLD, "#FFAA00"), Map.entry(TeamColorId.GRAY, "#AAAAAA"),
            Map.entry(TeamColorId.DARK_GRAY, "#555555"), Map.entry(TeamColorId.BLUE, "#5555FF"),
            Map.entry(TeamColorId.GREEN, "#55FF55"), Map.entry(TeamColorId.AQUA, "#55FFFF"),
            Map.entry(TeamColorId.RED, "#FF5555"), Map.entry(TeamColorId.LIGHT_PURPLE, "#FF55FF"),
            Map.entry(TeamColorId.YELLOW, "#FFFF55"), Map.entry(TeamColorId.WHITE, "#FFFFFF"));

    @AfterEach
    void tearDown() {
        TeamStyles.reset();
    }

    private static YamlConfiguration yaml(String text) {
        return YamlConfiguration.loadConfiguration(new StringReader(text));
    }

    private static YamlConfiguration bundled() throws Exception {
        try (InputStream in = TeamStylesTest.class.getClassLoader().getResourceAsStream("teams.yml")) {
            assertNotNull(in);
            return YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
    }

    private static Team team(TeamColorId color, String name) {
        return new Team(color, name, mock(IArena.class));
    }

    @Test
    void defaultsReproduceTheVanillaLookForEveryColour() {
        for (TeamColorId id : TeamColorId.values()) {
            TeamStyle style = TeamStyles.of(id);
            assertEquals(id.vanilla(), style.text(), id.name());
            assertEquals(id.vanilla(), style.nameColor(), id.name());
            assertEquals(LEGACY_HEX.get(id), style.hex(), id.name());
            assertFalse(style.hasGradient(), id.name());
            assertEquals("{lang:TeamName-" + id.name() + "}", style.nameTemplate());
        }
    }

    @Test
    void bundledTeamsYmlLoadsToTheSameAsTheDefaults() throws Exception {
        YamlConfiguration conf = bundled();
        List<String> warnings = new ArrayList<>();
        TeamStyles.load(conf, capture(warnings));
        assertTrue(warnings.isEmpty(), warnings.toString());
        for (TeamColorId id : TeamColorId.values()) {
            assertTrue(conf.contains("Teams." + TeamColor.dye(id).name()), id.name());
            TeamStyle loaded = TeamStyles.of(id);
            TeamStyle vanilla = TeamStyle.vanilla(id);
            assertEquals(vanilla.text(), loaded.text(), id.name());
            assertEquals(vanilla.nameColor(), loaded.nameColor(), id.name());
            assertEquals(vanilla.nameTemplate(), loaded.nameTemplate(), id.name());
            assertNull(loaded.shortName(), id.name());
            assertFalse(loaded.hasGradient(), id.name());
            assertEquals(LEGACY_HEX.get(id), loaded.hex(), id.name());
        }
        assertEquals(14, conf.getConfigurationSection("Teams").getKeys(false).size());
    }

    private static Logger capture(List<String> warnings) {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                warnings.add(record.getMessage());
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });
        return logger;
    }

    @Test
    void blueEntryAppliesToBlueAndDarkBlue() {
        TeamStyles.load(yaml("""
                Teams:
                  BLUE:
                    Name: "Ocean"
                    Short: "OC"
                    Color: "#00CCFF"
                """), Logger.getLogger("test"));
        for (TeamColorId id : new TeamColorId[]{TeamColorId.BLUE, TeamColorId.DARK_BLUE}) {
            assertEquals("Ocean", TeamStyles.of(id).nameTemplate(), id.name());
            assertEquals("OC", TeamStyles.of(id).shortOf("x"), id.name());
            assertEquals("#00CCFF", TeamStyles.of(id).hex(), id.name());
            assertEquals(id, TeamStyles.of(id).id(), id.name());
        }
        assertEquals(TeamStyle.vanilla(TeamColorId.BLUE).nameColor(), TeamStyles.of(TeamColorId.BLUE).nameColor());
        assertEquals(TeamStyle.vanilla(TeamColorId.DARK_BLUE).nameColor(), TeamStyles.of(TeamColorId.DARK_BLUE).nameColor());
    }

    @Test
    void redEntryAppliesToRedAndDarkRed() {
        TeamStyles.load(yaml("""
                Teams:
                  RED:
                    Gradient: "<gradient:#ff0000:#ffaa00>"
                """), Logger.getLogger("test"));
        assertTrue(TeamStyles.of(TeamColorId.RED).hasGradient());
        assertTrue(TeamStyles.of(TeamColorId.DARK_RED).hasGradient());
        assertFalse(TeamStyles.of(TeamColorId.GOLD).hasGradient());
    }

    @Test
    void chatOnlyAndUnknownKeysAreSkippedWithAWarning() {
        List<String> warnings = new ArrayList<>();
        TeamStyles.load(yaml("""
                Teams:
                  DARK_BLUE:
                    Color: "#123456"
                  GOLD:
                    Color: "#123456"
                  AQUA:
                    Color: "#123456"
                  typo:
                    Color: "#123456"
                """), capture(warnings));
        assertEquals(4, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("DARK_BLUE") && warnings.get(0).contains("not a wool colour"));
        for (TeamColorId id : TeamColorId.values()) {
            assertEquals(TeamStyle.vanilla(id).text(), TeamStyles.of(id).text(), id.name());
        }
    }

    @Test
    void woolKeysAreCaseInsensitive() {
        TeamStyles.load(yaml("""
                Teams:
                  light_blue:
                    Short: "LB"
                """), Logger.getLogger("test"));
        assertEquals("LB", TeamStyles.of(TeamColorId.AQUA).shortOf("x"));
    }

    @Test
    void emptyValuesKeepEachColoursOwnVanillaLook() {
        TeamStyles.load(yaml("""
                Teams:
                  BLUE:
                    Short: "B"
                    Color: ""
                    NameColor: ""
                    Name: ""
                """), Logger.getLogger("test"));
        assertEquals("#5555FF", TeamStyles.of(TeamColorId.BLUE).hex());
        assertEquals("#0000AA", TeamStyles.of(TeamColorId.DARK_BLUE).hex());
        assertEquals("{lang:TeamName-DARK_BLUE}", TeamStyles.of(TeamColorId.DARK_BLUE).nameTemplate());
        assertEquals("{lang:TeamName-BLUE}", TeamStyles.of(TeamColorId.BLUE).nameTemplate());
    }

    @Test
    void aTeamCreatedFromTheCreateTeamColourUsesTheWoolEntry() {
        TeamStyles.load(yaml("""
                Teams:
                  BLUE:
                    Short: "OC"
                  LIME:
                    Short: "LM"
                """), Logger.getLogger("test"));
        assertEquals("OC", team(TeamColor.parse("BLUE"), "x").style().shortOf("x"));
        assertEquals("LM", team(TeamColor.parse("LIME"), "x").style().shortOf("x"));
        assertNull(TeamStyles.of(TeamColor.parse("GREEN")).shortName());
    }

    @Test
    void everyColourHasATranslatedDefaultNameKey() throws Exception {
        for (String file : new String[]{"language/en.yml", "language/pl.yml"}) {
            try (InputStream in = getClass().getClassLoader().getResourceAsStream(file)) {
                YamlConfiguration conf = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (TeamColorId id : TeamColorId.values()) {
                    String name = conf.getString("TeamName-" + id.name());
                    assertNotNull(name, file + " " + id);
                    assertFalse(name.isBlank(), file + " " + id);
                }
            }
        }
        assertEquals("TeamName-RED", Msg.TEAM_NAME_RED.name());
    }

    @Test
    void customColorGradientNameColorAndShortAreRead() {
        TeamStyles.load(yaml("""
                Teams:
                  BLUE:
                    Name: "Ocean"
                    Short: "O"
                    Color: "#1E3A8A"
                    Gradient: "<gradient:#1E3A8A:#3B82F6>"
                    NameColor: aqua
                """), Logger.getLogger("test"));
        TeamStyle style = TeamStyles.of(TeamColorId.DARK_BLUE);
        assertEquals(TextColor.fromHexString("#1E3A8A"), style.text());
        assertEquals(NamedTextColor.AQUA, style.nameColor());
        assertEquals("O", style.shortOf("Blue"));
        assertEquals("Ocean", style.nameTemplate());
        assertEquals("#1E3A8A", style.hex());
        assertTrue(style.hasGradient());
        assertEquals(TeamStyle.vanilla(TeamColorId.RED).text(), TeamStyles.of(TeamColorId.RED).text());
    }

    @Test
    void shortFallsBackToTheFirstLetterOfTheTeamName() {
        assertEquals("B", TeamStyles.of(TeamColorId.BLUE).shortOf("blue"));
        assertEquals("", TeamStyles.of(TeamColorId.BLUE).shortOf(""));
    }

    @Test
    void invalidValuesFallBackToTheDefaultsAndUnknownKeysAreSkipped() {
        TeamStyles.load(yaml("""
                Teams:
                  RED:
                    Color: "nonsense"
                    NameColor: "#FF0000"
                  DARK_RED:
                    Color: "#FFFFFF"
                """), Logger.getLogger("test"));
        assertEquals(NamedTextColor.RED, TeamStyles.of(TeamColorId.RED).text());
        assertEquals(NamedTextColor.RED, TeamStyles.of(TeamColorId.RED).nameColor());
    }

    @Test
    void gradientNameIsAppliedToTheTeamName() {
        TeamStyles.load(yaml("""
                Teams:
                  RED:
                    Gradient: "<gradient:#FF0000:#0000FF>"
                """), Logger.getLogger("test"));
        Team team = team(TeamColorId.RED, "Red");
        Component name = team.coloredName();
        assertEquals("Red", TextOut.plain(name));
        String legacy = team.colored("Red");
        assertTrue(legacy.contains("§x"), legacy);
        assertEquals(TextColor.fromHexString("#FF0000"), firstColor(name));
    }

    private static TextColor firstColor(Component component) {
        if (component.color() != null) return component.color();
        for (Component child : component.children()) {
            TextColor found = firstColor(child);
            if (found != null) return found;
        }
        return null;
    }

    @Test
    void solidColourNameUsesTheTextColour() {
        TeamStyles.load(yaml("""
                Teams:
                  RED:
                    Color: "#C0392B"
                """), Logger.getLogger("test"));
        Team team = team(TeamColorId.RED, "Red");
        assertEquals(TextColor.fromHexString("#C0392B"), team.textColor());
        assertEquals(TextColor.fromHexString("#C0392B"), team.coloredName().color());
        assertEquals(NamedTextColor.RED, team.style().nameColor());
        assertEquals("§x§c§0§3§9§2§b", team.style().legacyPrefix());
    }

    @Test
    void displayNamePrecedenceIsUnchanged() {
        Team team = team(TeamColorId.RED, "Crimson");
        assertEquals("Crimson", team.getDisplayName());
        team.setDisplayName("The Reds");
        assertEquals("The Reds", team.getDisplayName());
        assertEquals("The Reds", TextOut.plain(team.coloredName()));
    }

    @Test
    void defaultLegacyColouringMatchesTheOldTeamColoured() {
        Team team = team(TeamColorId.RED, "Red");
        assertEquals("§cRed§r", team.colored("Red"));
    }

    @Test
    void oldArenaJsonColourValuesStillLoad() {
        Gson gson = new Gson();
        for (TeamColorId id : TeamColorId.values()) {
            assertEquals(id, gson.fromJson("\"" + id.name() + "\"", TeamColorId.class));
            assertEquals(id.name(), team(id, "x").toJson().replaceAll("(?s).*\"color\": \"([A-Z_]+)\".*", "$1"));
        }
        assertNull(gson.fromJson("\"BOLD\"", TeamColorId.class));
        assertEquals(TeamColorId.DARK_BLUE, TeamColor.parse("blue"));
        assertEquals(TeamColorId.GOLD, TeamColor.parse("ORANGE"));
    }

    @Test
    void identityNamesAreTheSixteenLegacyColourNames() {
        String[] legacy = {"BLACK", "DARK_BLUE", "DARK_GREEN", "DARK_AQUA", "DARK_RED", "DARK_PURPLE", "GOLD", "GRAY",
                "DARK_GRAY", "BLUE", "GREEN", "AQUA", "RED", "LIGHT_PURPLE", "YELLOW", "WHITE"};
        assertEquals(legacy.length, TeamColorId.values().length);
        for (String name : legacy) assertNotNull(TeamColorId.byName(name), name);
    }
}
