package com.l299l.newbedwars.arena.team;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.apiimpl.view.ApiTeam;
import com.l299l.newbedwars.api.maintenance.MaintenanceResult.Code;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.game.GameControlService;
import com.l299l.newbedwars.arena.player.inventory.ArmorContents;
import com.l299l.newbedwars.arena.player.inventory.ArmorTier;
import com.l299l.newbedwars.arena.shops.TeamUpgrades;
import com.l299l.newbedwars.arena.shops.customitems.CustomItemManager;
import com.l299l.newbedwars.arena.shops.Upgrade;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.display.TeamStyles;
import com.l299l.newbedwars.testsupport.MockServerExtension;
import com.l299l.newbedwars.utils.TeamColorId;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
import org.bukkit.Registry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockServerExtension.class)
class TeamArmorTrimTest {
    private Team team;
    private Player player;
    private PlayerInventory inventory;
    private World world;
    private ItemStack[] worn;

    @BeforeEach
    void setUp() {
        NewBedwars plugin = mock(NewBedwars.class);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("test"));
        when(plugin.getCustomItemManager()).thenReturn(mock(CustomItemManager.class));
        NewBedwars.plugin = plugin;
        Properties.FullArmor = true;
        IArena arena = mock(IArena.class);
        team = new Team(TeamColorId.RED, "Red", arena);
        TeamUpgrades upgrades = mock(TeamUpgrades.class);
        when(upgrades.getUpgradeLevel(Upgrade.PROTECTION)).thenReturn(0);
        team.setTeamUpgrades(upgrades);
        world = mock(World.class);
        inventory = mock(PlayerInventory.class);
        player = mock(Player.class);
        when(player.getInventory()).thenReturn(inventory);
        when(player.getWorld()).thenReturn(world);
        when(player.isOnline()).thenReturn(true);
        when(player.getUniqueId()).thenReturn(java.util.UUID.randomUUID());
        when(player.getGameMode()).thenReturn(GameMode.SURVIVAL);
        worn = new ItemStack[4];
        when(inventory.getArmorContents()).thenAnswer(i -> worn);
        doAnswer(i -> {
            worn = i.getArgument(0);
            return null;
        }).when(inventory).setArmorContents(any());
    }

    @AfterEach
    void tearDown() {
        TeamStyles.reset();
        NewBedwars.plugin = null;
    }

    private static final String RED_TRIM = """
            Teams:
              RED:
                Trim:
                  Pattern: %s
                  Material: %s
            """;

    private List<String> load(String pattern, String material) {
        List<String> warnings = new ArrayList<>();
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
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
        TeamStyles.load(YamlConfiguration.loadConfiguration(new StringReader(RED_TRIM.formatted(pattern, material))), log);
        return warnings;
    }

    private ItemStack[] give(ArmorTier tier) {
        ArmorContents contents = new ArmorContents(player, team);
        contents.setArmor(tier);
        contents.applyArmor(player);
        return worn;
    }

    private static ArmorTrim trim(String pattern, String material) {
        TrimPattern p = Registry.TRIM_PATTERN.get(org.bukkit.NamespacedKey.minecraft(pattern));
        TrimMaterial m = Registry.TRIM_MATERIAL.get(org.bukkit.NamespacedKey.minecraft(material));
        return new ArmorTrim(m, p);
    }

    @Test
    void noTrimConfigLeavesArmorUnchanged() {
        TeamStyles.reset();
        for (ItemStack piece : give(ArmorTier.BASIC)) {
            assertNull(((ArmorMeta) piece.getItemMeta()).getTrim());
        }
    }

    @Test
    void validTrimIsOnEveryPieceAndBoughtTier() {
        assertTrue(load("coast", "gold").isEmpty());
        ArmorTrim expected = trim("coast", "gold");
        for (ArmorTier tier : List.of(ArmorTier.BASIC, ArmorTier.CHAINMAIL, ArmorTier.IRON, ArmorTier.DIAMOND)) {
            ItemStack[] pieces = give(tier);
            assertEquals(4, pieces.length);
            for (ItemStack piece : pieces) {
                ArmorTrim got = ((ArmorMeta) piece.getItemMeta()).getTrim();
                assertNotNull(got, tier.name());
                assertEquals(expected.getPattern(), got.getPattern());
                assertEquals(expected.getMaterial(), got.getMaterial());
            }
        }
    }

    @Test
    void namespacedKeysAreAccepted() {
        assertTrue(load("minecraft:Silence", "minecraft:diamond").isEmpty());
        assertNotNull(TeamStyles.of(TeamColorId.RED).trim());
    }

    @Test
    void badValuesGiveNoTrimAndOneWarningEach() {
        List<String> badPattern = load("nonsense", "gold");
        assertEquals(1, badPattern.size());
        assertNull(TeamStyles.of(TeamColorId.RED).trim());
        List<String> badMaterial = load("coast", "nonsense");
        assertEquals(1, badMaterial.size());
        assertNull(TeamStyles.of(TeamColorId.RED).trim());
        List<String> half = load("coast", "\"\"");
        assertEquals(1, half.size());
        assertNull(TeamStyles.of(TeamColorId.RED).trim());
        assertTrue(load("\"\"", "\"\"").isEmpty());
        assertNull(TeamStyles.of(TeamColorId.RED).trim());
    }

    @Test
    void shippedFileHasNoTrim() throws Exception {
        try (var in = getClass().getClassLoader().getResourceAsStream("teams.yml")) {
            List<String> warnings = new ArrayList<>();
            Logger log = Logger.getAnonymousLogger();
            log.setUseParentHandlers(false);
            TeamStyles.load(YamlConfiguration.loadConfiguration(new java.io.InputStreamReader(in)), log);
            for (TeamColorId id : TeamColorId.values()) assertNull(TeamStyles.of(id).trim(), id.name());
            assertTrue(warnings.isEmpty());
        }
    }

    @Test
    void waitingLobbyArmorIsNotTouchedWithoutArmorContents() {
        load("coast", "gold");
        verifyNoInteractions(inventory);
    }

    @Test
    void apiOverrideAppliesClearReturnsToConfigAndResetClears() {
        load("coast", "gold");
        give(ArmorTier.IRON);
        ApiTeam view = new ApiTeam(team);
        assertEquals(trim("coast", "gold").getPattern(), view.getArmorTrim().orElseThrow().getPattern());

        team.addPlayer(player);
        ArmorTrim override = trim("eye", "diamond");
        team.setArmorTrimOverride(override);
        assertEquals(override.getPattern(), view.getArmorTrim().orElseThrow().getPattern());
        for (ItemStack piece : worn) assertEquals(override.getPattern(), ((ArmorMeta) piece.getItemMeta()).getTrim().getPattern());
        for (ItemStack piece : give(ArmorTier.DIAMOND)) assertEquals(override.getMaterial(), ((ArmorMeta) piece.getItemMeta()).getTrim().getMaterial());

        team.clearArmorTrimOverride();
        assertEquals(trim("coast", "gold").getPattern(), view.getArmorTrim().orElseThrow().getPattern());
        for (ItemStack piece : worn) assertEquals(trim("coast", "gold").getPattern(), ((ArmorMeta) piece.getItemMeta()).getTrim().getPattern());

        team.setArmorTrimOverride(override);
        team.stop();
        assertEquals(trim("coast", "gold").getPattern(), view.getArmorTrim().orElseThrow().getPattern());
    }

    @Test
    void overrideWithoutConfigAndClearRemovesTrimFromWornArmor() {
        TeamStyles.reset();
        give(ArmorTier.BASIC);
        team.addPlayer(player);
        assertTrue(new ApiTeam(team).getArmorTrim().isEmpty());
        team.setArmorTrimOverride(trim("eye", "diamond"));
        for (ItemStack piece : worn) assertNotNull(((ArmorMeta) piece.getItemMeta()).getTrim());
        team.clearArmorTrimOverride();
        for (ItemStack piece : worn) assertNull(((ArmorMeta) piece.getItemMeta()).getTrim());
        assertTrue(new ApiTeam(team).getArmorTrim().isEmpty());
    }

    @Test
    void gameControlSetAndClearNeedARunningGameAndKnownTeam() {
        ArenaRegistry.clear();
        IArena arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn("Castle");
        when(arena.getTeam("Red")).thenReturn(team);
        ArenaRegistry.register("Castle", arena);
        try {
            ArmorTrim trim = trim("eye", "diamond");
            assertEquals(Code.NOT_FOUND, GameControlService.setArmorTrim("nope", "Red", trim, "x").code());
            when(arena.status()).thenReturn(GameStatus.waiting);
            assertEquals(Code.NOT_READY, GameControlService.setArmorTrim("Castle", "Red", trim, "x").code());
            assertEquals(Code.NOT_READY, GameControlService.clearArmorTrim("Castle", "Red", "x").code());
            when(arena.status()).thenReturn(GameStatus.playing);
            assertEquals(Code.NOT_FOUND, GameControlService.setArmorTrim("Castle", "Green", trim, "x").code());
            assertEquals(Code.INVALID_NAME, GameControlService.setArmorTrim("Castle", "Red", null, "x").code());
            assertEquals(Code.OK, GameControlService.setArmorTrim("Castle", "Red", trim, "x").code());
            assertEquals(trim.getPattern(), team.getArmorTrim().getPattern());
            assertEquals(Code.OK, GameControlService.clearArmorTrim("Castle", "Red", "x").code());
            assertNull(team.getArmorTrim());
        } finally {
            ArenaRegistry.clear();
        }
    }
}
