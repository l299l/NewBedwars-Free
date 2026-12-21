package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.command.AddonCommand;
import com.l299l.newbedwars.api.command.CommandContext;
import com.l299l.newbedwars.api.registry.ArmorTierDefinition;
import com.l299l.newbedwars.api.registry.UpgradeDefinition;
import com.l299l.newbedwars.api.text.PlaceholderScope;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.phases.PhaseActionRegistry;
import com.l299l.newbedwars.arena.player.inventory.ArmorTier;
import com.l299l.newbedwars.arena.shops.Upgrade;
import com.l299l.newbedwars.arena.shops.customitems.CustomItemManager;
import com.l299l.newbedwars.arena.shops.customitems.customitemlogic.CustomLogicRegistry;
import com.l299l.newbedwars.commands.bedwars.MainCommand;
import com.l299l.newbedwars.commands.bedwars.SubCommand;
import com.l299l.newbedwars.placeholder.registry.PlaceholderRegistry;
import com.l299l.newbedwars.placeholder.registry.RegistryDefaults;
import org.bukkit.Material;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ApiRegistrationContractTest {
    private NewBedwarsApiImpl api;
    private Plugin first;
    private Plugin second;
    private MainCommand main;
    private CustomItemManager items;

    @BeforeEach
    void setUp() {
        api = new NewBedwarsApiImpl();
        first = plugin("First");
        second = plugin("Second");
        main = mock(MainCommand.class);
        items = mock(CustomItemManager.class);
        NewBedwars.plugin = mock(NewBedwars.class);
        when(NewBedwars.plugin.getMainCommand()).thenReturn(main);
        when(NewBedwars.plugin.getCustomItemManager()).thenReturn(items);
    }

    @AfterEach
    void tearDown() {
        api.unregisterAll(first);
        api.unregisterAll(second);
        NewBedwars.plugin = null;
    }

    private static Plugin plugin(String name) {
        Plugin plugin = mock(Plugin.class);
        when(plugin.getName()).thenReturn(name);
        return plugin;
    }

    private static AddonCommand command(String name) {
        AddonCommand command = mock(AddonCommand.class);
        when(command.getName()).thenReturn(name);
        return command;
    }

    @Test
    void aTakenPhaseActionKeyThrowsForAnotherAddonAndTheSameOneAndKeepsTheFirstEntry() {
        api.registerPhaseAction(first, "CONTRACT_PHASE", (a, s) -> {});
        var original = PhaseActionRegistry.get("CONTRACT_PHASE");
        assertThrows(IllegalArgumentException.class, () -> api.registerPhaseAction(second, " contract_phase ", (a, s) -> {}));
        assertThrows(IllegalArgumentException.class, () -> api.registerPhaseAction(first, "CONTRACT_PHASE", (a, s) -> {}));
        assertEquals(original, PhaseActionRegistry.get("CONTRACT_PHASE"));
    }

    @Test
    void aTakenShopLogicKeyThrowsAndKeepsTheFirstEntry() {
        api.registerShopLogic(first, "CONTRACT_LOGIC", (p, a) -> true);
        assertThrows(IllegalArgumentException.class, () -> api.registerShopLogic(second, "contract_logic", (p, a) -> false));
        assertNotNull(CustomLogicRegistry.create("CONTRACT_LOGIC"));
        assertTrue(api.unregisterShopLogic(first, "CONTRACT_LOGIC"));
    }

    @Test
    void aTakenCommandNameThrowsBeforeAnythingIsRecorded() {
        doThrow(new IllegalArgumentException("exists")).when(main).register(any(SubCommand.class), any(MainCommand.Context.class));
        assertThrows(IllegalArgumentException.class, () -> api.registerCommand(first, command("dup"), CommandContext.LOBBY));
        assertFalse(api.unregisterCommand(first, "dup"));
        api.unregisterAll(first);
        verify(main, never()).unregister(any(SubCommand.class));
    }

    @Test
    void aTakenUpgradeNameThrowsWithoutCreatingAnotherShopIcon() {
        UpgradeDefinition upgrade = UpgradeDefinition.upgrade("ContractUp", 1, Material.CACTUS, List.of(1), (p, t, l) -> {});
        api.registerUpgrade(first, upgrade);
        assertThrows(IllegalArgumentException.class, () -> api.registerUpgrade(second, upgrade));
        verify(items, times(1)).createCustomUpdateItem("ContractUp", Material.CACTUS);
    }

    @Test
    void aTakenArmorTierThrows() {
        ArmorTierDefinition tier = new ArmorTierDefinition("CONTRACT_TIER", 30, Material.IRON_BOOTS, Material.IRON_LEGGINGS,
                Material.IRON_CHESTPLATE, Material.IRON_HELMET);
        api.registerArmorTier(first, tier);
        assertThrows(IllegalArgumentException.class, () -> api.registerArmorTier(second, tier));
    }

    @Test
    void aTakenPlaceholderThrows() {
        api.getText().registerPlaceholder(first, "contract_ph", PlaceholderScope.SERVER, (v, a, t) -> "x");
        assertThrows(IllegalArgumentException.class,
                () -> api.getText().registerPlaceholder(second, "contract_ph", PlaceholderScope.SERVER, (v, a, t) -> "y"));
    }

    @Test
    void undoRemovesOnlyTheEntryTheOwnerRegisteredNotASuccessorWithTheSameKey() {
        api.registerPhaseAction(first, "SUCCESSOR_PHASE", (a, s) -> {});
        api.registerShopLogic(first, "SUCCESSOR_LOGIC", (p, a) -> true);
        PhaseActionRegistry.unregister("SUCCESSOR_PHASE");
        CustomLogicRegistry.unregister("SUCCESSOR_LOGIC");
        api.registerPhaseAction(second, "SUCCESSOR_PHASE", (a, s) -> {});
        api.registerShopLogic(second, "SUCCESSOR_LOGIC", (p, a) -> true);

        api.unregisterAll(first);

        assertNotNull(PhaseActionRegistry.get("SUCCESSOR_PHASE"));
        assertNotNull(CustomLogicRegistry.create("SUCCESSOR_LOGIC"));
        api.unregisterAll(second);
        assertNull(PhaseActionRegistry.get("SUCCESSOR_PHASE"));
        assertNull(CustomLogicRegistry.create("SUCCESSOR_LOGIC"));
    }

    @Test
    void unregisterRemovesOneEntryOfTheOwnerAndReportsFalseOtherwise() {
        api.registerPhaseAction(first, "ONE_PHASE", (a, s) -> {});
        api.registerShopLogic(first, "ONE_LOGIC", (p, a) -> true);

        assertFalse(api.unregisterPhaseAction(second, "ONE_PHASE"));
        assertNotNull(PhaseActionRegistry.get("ONE_PHASE"));
        assertTrue(api.unregisterPhaseAction(first, " one_phase "));
        assertNull(PhaseActionRegistry.get("ONE_PHASE"));
        assertFalse(api.unregisterPhaseAction(first, "ONE_PHASE"));

        assertFalse(api.unregisterShopLogic(second, "ONE_LOGIC"));
        assertTrue(api.unregisterShopLogic(first, "ONE_LOGIC"));
        assertNull(CustomLogicRegistry.create("ONE_LOGIC"));
        assertFalse(api.unregisterShopLogic(first, "ONE_LOGIC"));
        api.registerPhaseAction(second, "ONE_PHASE", (a, s) -> {});
        api.unregisterAll(first);
        assertNotNull(PhaseActionRegistry.get("ONE_PHASE"));
    }

    @Test
    void unregisterCommandUpgradeAndArmorTier() {
        api.registerCommand(first, command("Gone"), CommandContext.LOBBY, CommandContext.GAME);
        assertFalse(api.unregisterCommand(second, "gone"));
        assertTrue(api.unregisterCommand(first, "gone"));
        verify(main).unregister(any(SubCommand.class));
        assertFalse(api.unregisterCommand(first, "gone"));

        api.registerUpgrade(first, UpgradeDefinition.upgrade("OneUp", 1, Material.CACTUS, List.of(1), (p, t, l) -> {}));
        assertFalse(api.unregisterUpgrade(second, "OneUp"));
        assertTrue(api.unregisterUpgrade(first, "oneup"));
        assertThrows(IllegalArgumentException.class, () -> Upgrade.valueOf("ONEUP"));

        api.registerArmorTier(first, new ArmorTierDefinition("ONE_TIER", 31, Material.IRON_BOOTS, Material.IRON_LEGGINGS,
                Material.IRON_CHESTPLATE, Material.IRON_HELMET));
        assertFalse(api.unregisterArmorTier(second, "ONE_TIER"));
        assertTrue(api.unregisterArmorTier(first, "one_tier"));
        assertTrue(ArmorTier.values().stream().noneMatch(t -> t.name().equals("ONE_TIER")));
        assertFalse(api.unregisterArmorTier(first, "ONE_TIER"));
    }

    @Test
    void unregisterPlaceholderAndMessages() {
        api.getText().registerPlaceholder(first, "one_ph", PlaceholderScope.SERVER, (v, a, t) -> "x");
        assertFalse(api.getText().unregisterPlaceholder(second, "one_ph"));
        assertTrue(PlaceholderRegistry.get().isRegistered("one_ph"));
        assertTrue(api.getText().unregisterPlaceholder(first, "one_ph"));
        assertFalse(PlaceholderRegistry.get().isRegistered("one_ph"));
        assertFalse(api.getText().unregisterPlaceholder(first, "one_ph"));

        api.registerMessages(first, "en", Map.of("First-Key", "hello"));
        assertFalse(api.unregisterMessages(second, "en"));
        assertFalse(api.unregisterMessages(first, "not-a-language"));
        assertTrue(api.unregisterMessages(first, "en"));
        assertFalse(api.unregisterMessages(first, "en"));
    }

    @Test
    void registrationsSurviveTheStaticStepsOfAReload() {
        api.registerPhaseAction(first, "RELOAD_PHASE", (a, s) -> {});
        api.registerShopLogic(first, "RELOAD_LOGIC", (p, a) -> true);
        api.getText().registerPlaceholder(first, "reload_ph", PlaceholderScope.SERVER, (v, a, t) -> "x");

        RegistryDefaults.install();
        ArenaRegistry.clear();

        assertNotNull(PhaseActionRegistry.get("RELOAD_PHASE"));
        assertNotNull(CustomLogicRegistry.create("RELOAD_LOGIC"));
        assertTrue(PlaceholderRegistry.get().isRegistered("reload_ph"));
    }

    @Test
    void anAddonThatRegisteredTwiceForTheSameLanguageIsUndoneByOneUnregister() {
        api.registerMessages(first, "en", Map.of("A", "1"));
        api.registerMessages(first, "en", Map.of("B", "2"));
        assertTrue(api.unregisterMessages(first, "en"));
        assertFalse(api.unregisterMessages(first, "en"));
    }
}
