package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.events.ShopCloseEvent;
import com.l299l.newbedwars.api.events.ShopOpenEvent;
import com.l299l.newbedwars.api.registry.ItemUseContext;
import com.l299l.newbedwars.api.registry.ShopLogic;
import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.apiimpl.adapter.ApiShopLogic;
import com.l299l.newbedwars.apiimpl.view.ApiArena;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.arena.shops.TeamShop;
import com.l299l.newbedwars.arena.shops.TeamUpgrades;
import com.l299l.newbedwars.arena.shops.customitems.CustomItem;
import com.l299l.newbedwars.arena.shops.customitems.CustomItemManager;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.events.gameplay.InventoryListener;
import com.l299l.newbedwars.gui.GUISave;
import com.l299l.newbedwars.gui.configuration.game.guis.ShopGUI;
import com.l299l.newbedwars.testsupport.MockServerExtension;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockito.MockedConstruction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockServerExtension.class)
class ApiShopsTest {
    private NewBedwars plugin;
    private World world;
    private IArena arena;
    private Team team;
    private Player player;
    private PlayerInventory inventory;
    private UUID id;
    private final List<ShopOpenEvent> opened = new ArrayList<>();
    private final List<ShopCloseEvent> closed = new ArrayList<>();
    private boolean cancelOpen;

    public final class Recorder implements Listener {
        @EventHandler
        public void open(ShopOpenEvent event) {
            opened.add(event);
            if (cancelOpen) event.setCancelled(true);
        }

        @EventHandler
        public void close(ShopCloseEvent event) {
            closed.add(event);
        }
    }

    @BeforeEach
    void setUp() {
        plugin = mock(NewBedwars.class);
        when(plugin.getName()).thenReturn("NewBedwars");
        NewBedwars.plugin = plugin;
        world = mock(World.class);
        arena = mock(IArena.class);
        team = mock(Team.class);
        player = mock(Player.class);
        inventory = mock(PlayerInventory.class);
        id = UUID.randomUUID();
        when(arena.getArenaName()).thenReturn("A1");
        when(arena.status()).thenReturn(GameStatus.playing);
        when(arena.getSpectators()).thenReturn(new ArrayList<>());
        when(arena.isPlayerInArena(player)).thenReturn(true);
        when(arena.getTeam(player)).thenReturn(team);
        when(team.getName()).thenReturn("Red");
        when(player.getWorld()).thenReturn(world);
        when(player.getUniqueId()).thenReturn(id);
        when(player.getInventory()).thenReturn(inventory);
        when(player.getLocation()).thenReturn(new Location(world, 0, 64, 0));
        ArenaRegistry.bindWorld(world, arena);
        Plugin owner = MockBukkit.createMockPlugin();
        MockBukkit.getMock().getPluginManager().registerEvents(new Recorder(), owner);
    }

    @AfterEach
    void tearDown() {
        ArenaRegistry.clear();
        NewBedwars.plugin = null;
    }

    private GamePlayer gamePlayerWithGui(boolean shop) {
        GamePlayer gamePlayer = mock(GamePlayer.class);
        GUISave save = mock(GUISave.class);
        when(gamePlayer.getPlayerShopGui()).thenReturn(shop ? save : null);
        when(gamePlayer.getPlayerUpgradesGui()).thenReturn(shop ? null : save);
        when(arena.getPlayer(id)).thenReturn(gamePlayer);
        return gamePlayer;
    }

    @Test
    void theShopOpenEventFiresBeforeTheMenuAndCancelKeepsItClosed() {
        gamePlayerWithGui(true);
        TeamShop shop = new TeamShop(new Location(world, 0, 64, 0), EntityType.VILLAGER, team);
        cancelOpen = true;
        try (MockedConstruction<ShopGUI> gui = mockConstruction(ShopGUI.class)) {
            assertFalse(shop.open(player));
            assertEquals(0, gui.constructed().size());
        }
        verify(player, never()).openInventory(any(Inventory.class));
        assertEquals(ShopOpenEvent.Kind.SHOP, opened.get(0).getKind());
        assertSame(player, opened.get(0).getPlayer());
        assertEquals("Red", opened.get(0).getTeam().orElseThrow().getName());
        assertEquals("A1", opened.get(0).getArena().getName());
    }

    @Test
    void anUncancelledOpenShowsTheMenuAndUpgradesUseTheirOwnKind() {
        gamePlayerWithGui(false);
        TeamUpgrades upgrades = new TeamUpgrades(new Location(world, 0, 64, 0), EntityType.VILLAGER, team);
        Inventory menu = mock(Inventory.class);
        try (MockedConstruction<ShopGUI> gui = mockConstruction(ShopGUI.class,
                (mock, context) -> when(mock.getInventory()).thenReturn(menu))) {
            assertTrue(upgrades.open(player));
            assertEquals(1, gui.constructed().size());
        }
        verify(player).openInventory(menu);
        assertEquals(ShopOpenEvent.Kind.UPGRADES, opened.get(0).getKind());
    }

    @Test
    void noMenuConfiguredMeansNoEventAndNoOpen() {
        gamePlayerWithGui(false);
        TeamShop shop = new TeamShop(new Location(world, 0, 64, 0), EntityType.VILLAGER, team);
        assertFalse(shop.open(player));
        assertTrue(opened.isEmpty());
    }

    @Test
    void openShopRefusesPlayersWhoAreNotAliveInARunningArena() {
        assertFalse(ApiShops.openShop(player));
        when(team.getTeamShop()).thenReturn(mock(TeamShop.class));
        when(arena.getPlayer(id)).thenReturn(mock(GamePlayer.class));
        when(arena.status()).thenReturn(GameStatus.waiting);
        assertFalse(ApiShops.openShop(player));
        when(arena.status()).thenReturn(GameStatus.playing);
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(player)));
        assertFalse(ApiShops.openShop(player));
        assertFalse(ApiShops.openShop(null));
    }

    @Test
    void openShopAndUpgradesCallTheTeamMenusAndReturnTheirResult() {
        TeamShop shop = mock(TeamShop.class);
        TeamUpgrades upgrades = mock(TeamUpgrades.class);
        when(team.getTeamShop()).thenReturn(shop);
        when(team.getTeamUpgrades()).thenReturn(upgrades);
        when(arena.getPlayer(id)).thenReturn(mock(GamePlayer.class));
        when(shop.open(player)).thenReturn(true);
        when(upgrades.open(player)).thenReturn(false);
        assertTrue(ApiShops.openShop(player));
        assertFalse(ApiShops.openUpgrades(player));
        verify(shop).open(player);
        verify(upgrades).open(player);
    }

    @Test
    void closingAShopFiresTheCloseEventButSwitchingMenusDoesNot() {
        when(arena.getShopGuiId()).thenReturn("shop");
        when(arena.getUpgradeGuiId()).thenReturn("upgrades");
        ShopGUI gui = mock(ShopGUI.class);
        GUISave save = mock(GUISave.class);
        when(save.getGuiId()).thenReturn("upgrades");
        when(gui.getGuiSave()).thenReturn(save);
        Inventory inventory = mock(Inventory.class);
        when(inventory.getHolder()).thenReturn(gui);
        InventoryListener listener = new InventoryListener();
        InventoryCloseEvent switched = new InventoryCloseEvent(viewOf(inventory), InventoryCloseEvent.Reason.OPEN_NEW);
        listener.onShopClose(switched);
        assertTrue(closed.isEmpty());
        listener.onShopClose(new InventoryCloseEvent(viewOf(inventory), InventoryCloseEvent.Reason.PLAYER));
        assertEquals(1, closed.size());
        assertEquals(ShopOpenEvent.Kind.UPGRADES, closed.get(0).getKind());
        assertSame(player, closed.get(0).getPlayer());
    }

    private InventoryView viewOf(Inventory top) {
        InventoryView view = mock(InventoryView.class);
        when(view.getTopInventory()).thenReturn(top);
        when(view.getPlayer()).thenReturn(player);
        return view;
    }

    @Test
    void itemNamesAreReadFromTheDataTag() {
        ItemStack stack = new ItemStack(Material.STICK);
        ItemMeta meta = stack.getItemMeta();
        meta.getPersistentDataContainer().set(new NamespacedKey("newbedwars", "custom_item_name"),
                PersistentDataType.STRING, "platform");
        stack.setItemMeta(meta);
        assertEquals(Optional.of("platform"), ApiShops.itemName(stack));
        assertEquals(Optional.empty(), ApiShops.itemName(new ItemStack(Material.STICK)));
        assertEquals(Optional.empty(), ApiShops.itemName(new ItemStack(Material.AIR)));
        assertEquals(Optional.empty(), ApiShops.itemName(null));
    }

    @Test
    void createAndGiveUseTheShopItem() {
        CustomItemManager manager = mock(CustomItemManager.class);
        CustomItem item = mock(CustomItem.class);
        ItemStack made = new ItemStack(Material.WHITE_WOOL, 16);
        when(plugin.getCustomItemManager()).thenReturn(manager);
        when(manager.getCustomItem("wool")).thenReturn(item);
        when(item.getItem(player)).thenReturn(made);
        when(item.getItem(player, 40)).thenReturn(new ItemStack(Material.WHITE_WOOL, 40));
        ItemStack leftover = new ItemStack(Material.WHITE_WOOL, 8);
        HashMap<Integer, ItemStack> rest = new HashMap<>();
        rest.put(0, leftover);
        when(inventory.addItem(any(ItemStack[].class))).thenReturn(rest);

        assertEquals(Optional.of(made), ApiShops.create("wool", player));
        assertEquals(Optional.empty(), ApiShops.create("nothing", player));
        assertTrue(ApiShops.give(player, "wool", 40));
        verify(world).dropItemNaturally(player.getLocation(), leftover);
        assertFalse(ApiShops.give(player, "wool", 0));
        assertFalse(ApiShops.give(player, "nothing", 1));
    }

    @Test
    void theContextVariantDefaultsToTheOldMethodAndAddonLogicsReceiveTheContext() {
        List<String> calls = new ArrayList<>();
        ShopLogic old = (p, a) -> {
            calls.add("two");
            return true;
        };
        ArenaView view = new ApiArena(arena);
        ItemUseContext context = new ItemUseContext(player, view, "tower", new ItemStack(Material.STICK), EquipmentSlot.HAND, null, null);
        assertTrue(old.perform(context));
        assertEquals(List.of("two"), calls);

        ShopLogic modern = new ShopLogic() {
            @Override
            public boolean perform(Player p, ArenaView a) {
                return false;
            }

            @Override
            public boolean perform(ItemUseContext c) {
                calls.add(c.itemName());
                return c.clickedBlock() == null;
            }
        };
        Plugin owner = mock(Plugin.class);
        when(owner.getName()).thenReturn("Addon");
        ApiShopLogic adapter = new ApiShopLogic(owner, "TOWER", modern);
        assertTrue(adapter.perform(player, arena, context));
        assertEquals(List.of("two", "tower"), calls);
        ShopLogic failing = new ShopLogic() {
            @Override
            public boolean perform(Player p, ArenaView a) {
                return true;
            }

            @Override
            public boolean perform(ItemUseContext c) {
                throw new IllegalStateException("boom");
            }
        };
        assertFalse(new ApiShopLogic(owner, "BAD", failing).perform(player, arena, context));
    }
}
