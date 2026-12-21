package com.l299l.newbedwars.tablist;

import com.l299l.newbedwars.text.animation.Animation;
import com.l299l.newbedwars.text.animation.Animations;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TablistConfigDisplayTest {
    private static TablistConfig parse(String yaml) {
        return TablistConfig.parse(YamlConfiguration.loadConfiguration(new StringReader(yaml)), null);
    }

    @Test
    void missingDisplayOptionsFallBackToTheDefaults() {
        TablistConfig config = parse("Layouts:\n  Default:\n    Waiting:\n      Header: [\"x\"]\n");
        TablistSection section = config.find("Default").resolve(TablistLayout.State.PLAYING);
        assertTrue(section.nametag().isEnabled());
        assertEquals(NametagConfig.DEFAULT_PREFIX, section.nametag().prefixText());
        assertEquals("", section.nametag().suffixText());
        assertEquals(NametagConfig.Visibility.ALWAYS, section.nametag().visibilityOrDefault());
        assertEquals(List.of("team", "name"), section.sortRules());
        assertFalse(config.belowName().enabled());
        assertEquals(TablistConfig.TabHealth.NONE, config.tabHealth());
        assertFalse(config.isLobbyNametags());
        assertNull(config.lobbyScoreboard());
    }

    @Test
    void nametagAndSortAreReadPerStateAndInherited() {
        TablistConfig config = parse("""
                Layouts:
                  Default:
                    Waiting:
                      Nametag:
                        Prefix: "[W] "
                        Suffix: "!"
                        Visibility: team
                      Sort: [own_team, -kills]
                    Playing:
                      Nametag:
                        Prefix: "[P] "
                    Spectator:
                      Nametag:
                        Enabled: false
                """);
        TablistLayout layout = config.find("Default");
        TablistSection waiting = layout.resolve(TablistLayout.State.WAITING);
        assertEquals("[W] ", waiting.nametag().prefixText());
        assertEquals(NametagConfig.Visibility.TEAM, waiting.nametag().visibilityOrDefault());
        assertEquals(List.of("own_team", "-kills"), waiting.sortRules());
        TablistSection playing = layout.resolve(TablistLayout.State.PLAYING);
        assertEquals("[P] ", playing.nametag().prefixText());
        assertEquals("!", playing.nametag().suffixText());
        assertEquals(List.of("own_team", "-kills"), playing.sortRules());
        TablistSection spectator = layout.resolve(TablistLayout.State.SPECTATOR);
        assertFalse(spectator.nametag().isEnabled());
        assertEquals("[P] ", spectator.nametag().prefixText());
    }

    @Test
    void sortCanBeASingleRuleOrEmpty() {
        TablistConfig config = parse("Layouts:\n  A:\n    Waiting:\n      Sort: name\n  B:\n    Waiting:\n      Sort: []\n");
        assertEquals(List.of("name"), config.find("A").resolve(TablistLayout.State.WAITING).sortRules());
        assertEquals(List.of(), config.find("B").resolve(TablistLayout.State.WAITING).sortRules());
    }

    @Test
    void animatedHeaderAndFooterFrames() {
        TablistConfig config = parse("""
                Layouts:
                  Default:
                    Waiting:
                      Header:
                        Interval: 10
                        Frames:
                          - ["a1", "a2"]
                          - "b1\\nb2"
                          - "c"
                      Footer: ["static"]
                """);
        TablistSection section = config.find("Default").resolve(TablistLayout.State.WAITING);
        assertEquals(List.of("a1", "a2"), section.headerAt(0));
        assertEquals(List.of("a1", "a2"), section.headerAt(9));
        assertEquals(List.of("b1", "b2"), section.headerAt(10));
        assertEquals(List.of("c"), section.headerAt(20));
        assertEquals(List.of("a1", "a2"), section.headerAt(30));
        assertEquals(List.of("static"), section.footerAt(10));
        assertEquals(List.of("a1", "a2"), section.header());
        assertEquals(10, config.fastestAnimation());
    }

    @Test
    void animationTagsCountAsAnimatedText() {
        Animations.use(Map.of("fast",
                new Animation("fast", 6, List.of("x"))), null);
        try {
            assertEquals(6, parse("Layouts:\n  Default:\n    Waiting:\n      Header: [\"{anim:fast}\"]\n").fastestAnimation());
            assertEquals(0, parse("Layouts:\n  Default:\n    Waiting:\n      Header: [\"plain\"]\n").fastestAnimation());
        } finally {
            Animations.reset();
        }
    }

    @Test
    void belowNameTabHealthAndLobbyOptions() {
        TablistConfig config = parse("""
                Lobby:
                  Enabled: false
                  Nametags: true
                  Scoreboard: LobbyBoard
                  Sort: [name]
                BelowName:
                  Enabled: true
                  Format: "<red>{health}"
                TabHealth: hearts
                """);
        assertTrue(config.belowName().enabled());
        assertEquals("<red>{health}", config.belowName().format());
        assertEquals(TablistConfig.TabHealth.HEARTS, config.tabHealth());
        assertTrue(config.isLobbyNametags());
        assertEquals("LobbyBoard", config.lobbyScoreboard());
        assertEquals(List.of("name"), config.lobby().sort());
    }

    @Test
    void invalidValuesAreIgnored() {
        TablistConfig config = parse("""
                TabHealth: nonsense
                Layouts:
                  Default:
                    Waiting:
                      Nametag:
                        Visibility: sideways
                """);
        assertEquals(TablistConfig.TabHealth.NONE, config.tabHealth());
        assertEquals(NametagConfig.Visibility.ALWAYS, config.find("Default").resolve(TablistLayout.State.WAITING).nametag().visibilityOrDefault());
    }

    @Test
    void belowNameTitleParsing() {
        assertEquals("", parse("BelowName:\n  Enabled: true\n").belowName().title());
        assertEquals("", parse("BelowName:\n  Enabled: true\n  Title: \"   \"\n").belowName().title());
        assertEquals("", parse("BelowName:\n  Enabled: true\n  Title: 5\n").belowName().title());
        assertEquals("", parse("BelowName:\n  Enabled: true\n  Title: [a, b]\n").belowName().title());
        assertEquals("<gold>HP", parse("BelowName:\n  Enabled: true\n  Title: \"<gold>HP\"\n").belowName().title());
    }
}
