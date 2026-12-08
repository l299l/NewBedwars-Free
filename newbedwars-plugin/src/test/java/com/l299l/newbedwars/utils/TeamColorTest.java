package com.l299l.newbedwars.utils;

import com.l299l.newbedwars.utils.TeamColorId;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TeamColorTest {

    @Test
    void everyTeamColorGivesABlockOfEveryKind() {
        for (TeamColorId color : TeamColorId.values()) {
            for (TeamColor.Kind kind : TeamColor.Kind.values()) {
                assertNotNull(TeamColor.block(color, kind), color + " " + kind);
            }
        }
        assertNotNull(TeamColor.block(null, TeamColor.Kind.WOOL));
    }

    @Test
    void woolMatchesTheSetupConventions() {
        assertEquals(Material.RED_WOOL, TeamColor.wool(TeamColorId.RED));
        assertEquals(Material.RED_WOOL, TeamColor.wool(TeamColorId.DARK_RED));
        assertEquals(Material.BLUE_WOOL, TeamColor.wool(TeamColorId.DARK_BLUE));
        assertEquals(Material.BLUE_WOOL, TeamColor.wool(TeamColorId.BLUE));
        assertEquals(Material.LIME_WOOL, TeamColor.wool(TeamColorId.GREEN));
        assertEquals(Material.GREEN_WOOL, TeamColor.wool(TeamColorId.DARK_GREEN));
        assertEquals(Material.LIGHT_BLUE_WOOL, TeamColor.wool(TeamColorId.AQUA));
        assertEquals(Material.CYAN_WOOL, TeamColor.wool(TeamColorId.DARK_AQUA));
        assertEquals(Material.ORANGE_WOOL, TeamColor.wool(TeamColorId.GOLD));
        assertEquals(Material.PINK_WOOL, TeamColor.wool(TeamColorId.LIGHT_PURPLE));
        assertEquals(Material.PURPLE_WOOL, TeamColor.wool(TeamColorId.DARK_PURPLE));
        assertEquals(Material.LIGHT_GRAY_WOOL, TeamColor.wool(TeamColorId.GRAY));
        assertEquals(Material.GRAY_WOOL, TeamColor.wool(TeamColorId.DARK_GRAY));
        assertEquals(Material.GRAY_WOOL, TeamColor.wool(null));
    }

    @Test
    void otherBlockFamiliesUseTheSameDye() {
        assertEquals(Material.RED_TERRACOTTA, TeamColor.block(TeamColorId.RED, TeamColor.Kind.TERRACOTTA));
        assertEquals(Material.RED_STAINED_GLASS, TeamColor.block(TeamColorId.RED, TeamColor.Kind.GLASS));
        assertEquals(Material.RED_STAINED_GLASS_PANE, TeamColor.block(TeamColorId.RED, TeamColor.Kind.GLASS_PANE));
        assertEquals(Material.RED_CONCRETE, TeamColor.block(TeamColorId.RED, TeamColor.Kind.CONCRETE));
        assertEquals(Material.RED_CONCRETE_POWDER, TeamColor.block(TeamColorId.RED, TeamColor.Kind.CONCRETE_POWDER));
        assertEquals(Material.RED_CARPET, TeamColor.block(TeamColorId.RED, TeamColor.Kind.CARPET));
        assertEquals(Material.RED_BED, TeamColor.block(TeamColorId.RED, TeamColor.Kind.BED));
    }

    @Test
    void leatherAndFireworkColorsAreDistinctPerDye() {
        assertEquals(DyeColor.LIME.getColor(), TeamColor.leather(TeamColorId.GREEN));
        assertNotEquals(TeamColor.leather(TeamColorId.GREEN), TeamColor.leather(TeamColorId.DARK_GREEN));
        assertEquals(DyeColor.ORANGE.getFireworkColor(), TeamColor.firework(TeamColorId.GOLD));
    }

    @Test
    void parseKnowsDyeNamesAndChatColorNames() {
        assertEquals(TeamColorId.DARK_BLUE, TeamColor.parse("BLUE"));
        assertEquals(TeamColorId.GREEN, TeamColor.parse("LIME"));
        assertEquals(TeamColorId.DARK_GREEN, TeamColor.parse("GREEN"));
        assertEquals(TeamColorId.LIGHT_PURPLE, TeamColor.parse("pink"));
        assertEquals(TeamColorId.GRAY, TeamColor.parse("LIGHT_GRAY"));
        assertEquals(TeamColorId.DARK_GRAY, TeamColor.parse("GRAY"));
        assertEquals(TeamColorId.RED, TeamColor.parse("RED"));
        assertEquals(TeamColorId.AQUA, TeamColor.parse("AQUA"));
    }

    @Test
    void parseRejectsUnknownNamesAndFormats() {
        assertThrows(IllegalArgumentException.class, () -> TeamColor.parse("NOPE"));
        assertThrows(IllegalArgumentException.class, () -> TeamColor.parse("BOLD"));
    }

    @Test
    void parsedColorsRoundTripToTheSameDye() {
        for (String name : new String[]{"RED", "BLUE", "LIME", "GREEN", "YELLOW", "CYAN", "LIGHT_BLUE", "PINK", "PURPLE",
                "ORANGE", "GRAY", "LIGHT_GRAY", "BLACK", "WHITE"}) {
            DyeColor dye = TeamColor.dye(TeamColor.parse(name));
            assertEquals(DyeColor.valueOf(name), dye, name);
        }
    }

    @Test
    void undyedKindRecognisesEveryWhiteFamily() {
        assertEquals(TeamColor.Kind.WOOL, TeamColor.undyedKind(Material.WHITE_WOOL));
        assertEquals(TeamColor.Kind.TERRACOTTA, TeamColor.undyedKind(Material.WHITE_TERRACOTTA));
        assertEquals(TeamColor.Kind.TERRACOTTA, TeamColor.undyedKind(Material.TERRACOTTA));
        assertEquals(TeamColor.Kind.GLASS, TeamColor.undyedKind(Material.WHITE_STAINED_GLASS));
        assertEquals(TeamColor.Kind.GLASS_PANE, TeamColor.undyedKind(Material.WHITE_STAINED_GLASS_PANE));
        assertEquals(TeamColor.Kind.CONCRETE, TeamColor.undyedKind(Material.WHITE_CONCRETE));
        assertEquals(TeamColor.Kind.CONCRETE_POWDER, TeamColor.undyedKind(Material.WHITE_CONCRETE_POWDER));
        assertEquals(TeamColor.Kind.CARPET, TeamColor.undyedKind(Material.WHITE_CARPET));
        assertEquals(TeamColor.Kind.BED, TeamColor.undyedKind(Material.WHITE_BED));
    }

    @Test
    void undyedKindIgnoresEverythingElse() {
        assertNull(TeamColor.undyedKind(Material.RED_WOOL));
        assertNull(TeamColor.undyedKind(Material.WHITE_GLAZED_TERRACOTTA));
        assertNull(TeamColor.undyedKind(Material.WHITE_BANNER));
        assertNull(TeamColor.undyedKind(Material.OAK_PLANKS));
        assertNull(TeamColor.undyedKind(null));
    }

    @Test
    void recolorTurnsWhiteBlocksIntoTheTeamColor() {
        assertEquals(Material.LIME_WOOL, TeamColor.recolor(Material.WHITE_WOOL, TeamColorId.GREEN));
        assertEquals(Material.BLUE_CONCRETE, TeamColor.recolor(Material.WHITE_CONCRETE, TeamColorId.DARK_BLUE));
        assertEquals(Material.RED_STAINED_GLASS_PANE, TeamColor.recolor(Material.WHITE_STAINED_GLASS_PANE, TeamColorId.RED));
        assertEquals(Material.WHITE_WOOL, TeamColor.recolor(Material.WHITE_WOOL, TeamColorId.WHITE));
    }

    @Test
    void recolorLeavesOtherBlocksAlone() {
        assertEquals(Material.OAK_PLANKS, TeamColor.recolor(Material.OAK_PLANKS, TeamColorId.RED));
        assertEquals(Material.RED_TERRACOTTA, TeamColor.recolor(Material.TERRACOTTA, TeamColorId.RED));
        assertEquals(Material.WHITE_GLAZED_TERRACOTTA, TeamColor.recolor(Material.WHITE_GLAZED_TERRACOTTA, TeamColorId.RED));
    }

    @Test
    void kindOfRecognisesDyedBlocksInAnyColor() {
        assertEquals(TeamColor.Kind.WOOL, TeamColor.kindOf(Material.PINK_WOOL));
        assertEquals(TeamColor.Kind.GLASS, TeamColor.kindOf(Material.LIGHT_BLUE_STAINED_GLASS));
        assertEquals(TeamColor.Kind.GLASS_PANE, TeamColor.kindOf(Material.LIGHT_BLUE_STAINED_GLASS_PANE));
        assertEquals(TeamColor.Kind.CONCRETE_POWDER, TeamColor.kindOf(Material.BLACK_CONCRETE_POWDER));
        assertEquals(TeamColor.Kind.TERRACOTTA, TeamColor.kindOf(Material.ORANGE_TERRACOTTA));
        assertEquals(TeamColor.Kind.BED, TeamColor.kindOf(Material.RED_BED));
    }

    @Test
    void kindOfIgnoresNonDyedBlocks() {
        assertNull(TeamColor.kindOf(Material.TERRACOTTA));
        assertNull(TeamColor.kindOf(Material.GLASS));
        assertNull(TeamColor.kindOf(Material.RED_GLAZED_TERRACOTTA));
        assertNull(TeamColor.kindOf(Material.STONE));
        assertNull(TeamColor.kindOf(null));
    }

    @Test
    void everyGeneratedBlockIsRecognisedAgain() {
        for (TeamColorId color : TeamColorId.values()) {
            for (TeamColor.Kind kind : TeamColor.Kind.values()) {
                assertEquals(kind, TeamColor.kindOf(TeamColor.block(color, kind)), color + " " + kind);
            }
        }
    }

    @Test
    void bedMaterialsMapBackToTeamColors() {
        assertEquals(TeamColorId.RED, TeamColor.fromMaterial(Material.RED_BED));
        assertEquals(TeamColorId.DARK_BLUE, TeamColor.fromMaterial(Material.BLUE_BED));
        assertEquals(TeamColorId.GREEN, TeamColor.fromMaterial(Material.LIME_BED));
        assertEquals(TeamColorId.AQUA, TeamColor.fromMaterial(Material.LIGHT_BLUE_BED));
        assertEquals(TeamColorId.LIGHT_PURPLE, TeamColor.fromMaterial(Material.PINK_BED));
        assertEquals(TeamColorId.GRAY, TeamColor.fromMaterial(Material.LIGHT_GRAY_BED));
        assertNull(TeamColor.fromMaterial(Material.MAGENTA_BED));
        assertNull(TeamColor.fromMaterial(Material.BROWN_BED));
        assertNull(TeamColor.fromMaterial(Material.STONE));
        assertNull(TeamColor.fromMaterial(null));
    }

    @Test
    void everyMappedDyeRoundTrips() {
        for (DyeColor dye : DyeColor.values()) {
            TeamColorId color = TeamColor.fromDye(dye);
            if (color != null) assertEquals(dye, TeamColor.dye(color), dye.name());
        }
    }

    @Test
    void displayNamesAreSingleWords() {
        assertEquals("Red", TeamColor.displayName(TeamColorId.RED));
        assertEquals("LightBlue", TeamColor.displayName(TeamColorId.AQUA));
        assertEquals("LightGray", TeamColor.displayName(TeamColorId.GRAY));
    }
}
