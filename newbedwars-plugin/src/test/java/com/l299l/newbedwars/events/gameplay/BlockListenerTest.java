package com.l299l.newbedwars.events.gameplay;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.shops.customitems.CustomItem;
import com.l299l.newbedwars.arena.shops.customitems.CustomItemManager;
import com.l299l.newbedwars.utils.TeamColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BlockListenerTest {
    private BlockListener listener;
    private IArena arena;
    private Player player;

    @BeforeEach
    void setUp() {
        NewBedwars plugin = mock(NewBedwars.class);
        NewBedwars.plugin = plugin;
        listener = new BlockListener(plugin);
        World world = mock(World.class);
        arena = mock(IArena.class);
        when(arena.isEnabled()).thenReturn(true);
        when(arena.status()).thenReturn(GameStatus.playing);
        when(arena.getSpectators()).thenReturn(new ArrayList<>());
        when(arena.getPlayersOnSetup()).thenReturn(new ArrayList<>());
        ArenaRegistry.bindWorld(world, arena);
        player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getWorld()).thenReturn(world);
    }

    @AfterEach
    void tearDown() {
        ArenaRegistry.clear();
        NewBedwars.plugin = null;
    }

    private BlockPlaceEvent place() {
        BlockPlaceEvent event = mock(BlockPlaceEvent.class);
        when(event.getPlayer()).thenReturn(player);
        return event;
    }

    private BlockBreakEvent breakBlock() {
        BlockBreakEvent event = mock(BlockBreakEvent.class);
        when(event.getPlayer()).thenReturn(player);
        return event;
    }

    @Test
    void outsidersCannotBuildOrBreakInAnEnabledArena() {
        BlockPlaceEvent placeEvent = place();
        BlockBreakEvent breakEvent = breakBlock();
        listener.playerPlaceBlockEvent(placeEvent);
        listener.playerBreakBlockEvent(breakEvent);
        verify(placeEvent).setCancelled(true);
        verify(breakEvent).setCancelled(true);
    }

    @Test
    void adminsAndSetupPlayersAreNotBlocked() {
        when(player.hasPermission(ConnectionListener.ADMIN_PERMISSION)).thenReturn(true);
        BlockPlaceEvent asAdmin = place();
        listener.playerPlaceBlockEvent(asAdmin);
        verify(asAdmin, never()).setCancelled(true);

        when(player.hasPermission(ConnectionListener.ADMIN_PERMISSION)).thenReturn(false);
        UUID id = player.getUniqueId();
        when(arena.getPlayersOnSetup()).thenReturn(new ArrayList<>(List.of(id)));
        BlockPlaceEvent inSetup = place();
        listener.playerPlaceBlockEvent(inSetup);
        verify(inSetup, never()).setCancelled(true);
    }

    @Test
    void disabledArenasAreNotAffected() {
        when(arena.isEnabled()).thenReturn(false);
        BlockBreakEvent event = breakBlock();
        listener.playerBreakBlockEvent(event);
        verify(event, never()).setCancelled(true);
    }

    private Block explode(boolean placed, CustomItem shopItem) {
        World world = player.getWorld();
        CustomItemManager items = mock(CustomItemManager.class);
        when(NewBedwars.plugin.getCustomItemManager()).thenReturn(items);
        when(items.getTeamBlockItem(TeamColor.Kind.WOOL)).thenReturn(shopItem);
        when(arena.isPlayerInArena(player)).thenReturn(true);
        Block block = mock(Block.class);
        when(block.getType()).thenReturn(Material.RED_WOOL);
        when(block.getWorld()).thenReturn(world);
        when(block.getLocation()).thenAnswer(i -> new Location(world, 1, 2, 3));
        when(arena.isPlacedBlock(any())).thenReturn(placed);
        TNTPrimed tnt = mock(TNTPrimed.class);
        when(tnt.getWorld()).thenReturn(world);
        when(tnt.getSource()).thenReturn(player);
        EntityExplodeEvent event = mock(EntityExplodeEvent.class);
        when(event.getEntity()).thenReturn(tnt);
        when(event.blockList()).thenReturn(new ArrayList<>(List.of(block)));
        listener.onExplosion(event);
        return block;
    }

    @Test
    void explodedTeamBlocksDropTheShopItemInTheBlocksColour() {
        CustomItem wool = mock(CustomItem.class);
        ItemStack given = mock(ItemStack.class);
        ItemStack red = mock(ItemStack.class);
        when(wool.getItem(player, 1)).thenReturn(given);
        when(given.withType(Material.RED_WOOL)).thenReturn(red);
        Block block = explode(true, wool);
        verify(block).setType(Material.AIR, false);
        verify(player.getWorld()).dropItemNaturally(any(Location.class), same(red));
    }

    @Test
    void explosionsDropNothingForMapBlocksAndBlocksNotSoldInTheShop() {
        Block mapBlock = explode(false, mock(CustomItem.class));
        verify(mapBlock, never()).setType(any(), anyBoolean());
        Block unsold = explode(true, null);
        verify(unsold).setType(Material.AIR, false);
        verify(player.getWorld(), never()).dropItemNaturally(any(Location.class), any(ItemStack.class));
    }
}
