package com.l299l.newbedwars.events.gameplay;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.registry.ItemUseContext;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.shops.customitems.CustomItem;
import com.l299l.newbedwars.arena.shops.customitems.CustomItemManager;
import com.l299l.newbedwars.arena.shops.customitems.customitemlogic.LogicType;
import com.l299l.newbedwars.arena.shops.customitems.customitemlogic.logics.RegisteredLogic;
import com.l299l.newbedwars.testsupport.MockServerExtension;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockServerExtension.class)
class CustomItemUseContextTest {
    private World world;
    private IArena arena;
    private Player player;
    private PlayerInventory inventory;
    private RegisteredLogic logic;
    private ItemStack stack;
    private CustomItemListener listener;

    @BeforeEach
    void setUp() {
        NewBedwars plugin = mock(NewBedwars.class);
        when(plugin.getName()).thenReturn("NewBedwars");
        CustomItemManager manager = mock(CustomItemManager.class);
        when(plugin.getCustomItemManager()).thenReturn(manager);
        NewBedwars.plugin = plugin;
        world = mock(World.class);
        arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn("A1");
        when(arena.status()).thenReturn(GameStatus.playing);
        when(arena.getSpectators()).thenReturn(new ArrayList<>());
        player = mock(Player.class);
        inventory = mock(PlayerInventory.class);
        when(player.getWorld()).thenReturn(world);
        when(player.getInventory()).thenReturn(inventory);
        when(arena.isPlayerInArena(player)).thenReturn(true);
        ArenaRegistry.bindWorld(world, arena);
        logic = mock(RegisteredLogic.class);
        when(logic.getType()).thenReturn(LogicType.NONE);
        CustomItem item = mock(CustomItem.class);
        when(item.getName()).thenReturn("platform");
        when(item.getEvent()).thenReturn(logic);
        when(manager.getCustomItem("platform")).thenReturn(item);
        stack = new ItemStack(Material.STICK, 2);
        ItemMeta meta = stack.getItemMeta();
        meta.getPersistentDataContainer().set(new NamespacedKey("newbedwars", "custom_item_name"),
                PersistentDataType.STRING, "platform");
        stack.setItemMeta(meta);
        when(inventory.getItemInMainHand()).thenReturn(stack);
        listener = new CustomItemListener(plugin);
    }

    @AfterEach
    void tearDown() {
        ArenaRegistry.clear();
        NewBedwars.plugin = null;
    }

    private PlayerInteractEvent click(Action action, Block block, BlockFace face, EquipmentSlot hand) {
        PlayerInteractEvent event = mock(PlayerInteractEvent.class);
        when(event.getAction()).thenReturn(action);
        when(event.getHand()).thenReturn(hand);
        when(event.getPlayer()).thenReturn(player);
        when(event.getItem()).thenReturn(stack);
        when(event.getClickedBlock()).thenReturn(block);
        when(event.getBlockFace()).thenReturn(face);
        return event;
    }

    @Test
    void theLogicGetsTheClickedBlockFaceHandAndACopyOfTheItem() {
        Block block = mock(Block.class);
        when(logic.perform(any(Player.class), any(IArena.class), any(ItemUseContext.class))).thenReturn(true);
        listener.onCustomItemInteract(click(Action.RIGHT_CLICK_BLOCK, block, BlockFace.UP, EquipmentSlot.HAND));
        ArgumentCaptor<ItemUseContext> captor = ArgumentCaptor.forClass(ItemUseContext.class);
        verify(logic).perform(any(Player.class), any(IArena.class), captor.capture());
        ItemUseContext context = captor.getValue();
        assertSame(player, context.player());
        assertEquals("platform", context.itemName());
        assertEquals("A1", context.arena().getName());
        assertSame(block, context.clickedBlock());
        assertEquals(BlockFace.UP, context.face());
        assertEquals(EquipmentSlot.HAND, context.hand());
        assertNotSame(stack, context.item());
        assertEquals(2, context.item().getAmount());
        assertEquals(Material.STICK, context.item().getType());
        assertEquals(1, stack.getAmount());
    }

    @Test
    void aClickInTheAirHasNoBlockAndNoFaceAndKeepingTheItemIsHonoured() {
        when(logic.perform(any(Player.class), any(IArena.class), any(ItemUseContext.class))).thenReturn(false);
        listener.onCustomItemInteract(click(Action.RIGHT_CLICK_AIR, null, BlockFace.SELF, EquipmentSlot.HAND));
        ArgumentCaptor<ItemUseContext> captor = ArgumentCaptor.forClass(ItemUseContext.class);
        verify(logic).perform(any(Player.class), any(IArena.class), captor.capture());
        assertNull(captor.getValue().clickedBlock());
        assertNull(captor.getValue().face());
        assertEquals(2, stack.getAmount());
        verify(inventory, never()).setItemInMainHand(any());
    }

    @Test
    void logicsStillRunOnlyOnMainHandRightClicksInARunningGame() {
        listener.onCustomItemInteract(click(Action.RIGHT_CLICK_AIR, null, BlockFace.SELF, EquipmentSlot.OFF_HAND));
        listener.onCustomItemInteract(click(Action.LEFT_CLICK_BLOCK, mock(Block.class), BlockFace.UP, EquipmentSlot.HAND));
        when(arena.status()).thenReturn(GameStatus.waiting);
        listener.onCustomItemInteract(click(Action.RIGHT_CLICK_AIR, null, BlockFace.SELF, EquipmentSlot.HAND));
        when(arena.status()).thenReturn(GameStatus.playing);
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(player)));
        listener.onCustomItemInteract(click(Action.RIGHT_CLICK_AIR, null, BlockFace.SELF, EquipmentSlot.HAND));
        verify(logic, never()).perform(any(Player.class), any(IArena.class), any(ItemUseContext.class));
    }
}
