package com.l299l.newbedwars.events.gameplay;

import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.gamerules.Gamerules;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Material;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PreventVoidDropsTest {

    private final InventoryListener listener = new InventoryListener();
    private World world;
    private IArena arena;
    private Gamerules rules;
    private Player player;
    private ArrayList<Player> spectators;
    private Block solid;
    private Block air;

    @BeforeEach
    void setUp() {
        world = mock(World.class);
        when(world.getMinHeight()).thenReturn(-64);
        arena = mock(IArena.class);
        rules = mock(Gamerules.class);
        rules.PreventVoidDrops = true;
        spectators = new ArrayList<>();
        when(arena.getGamerules()).thenReturn(rules);
        when(arena.status()).thenReturn(GameStatus.playing);
        when(arena.getSpectators()).thenReturn(spectators);
        when(arena.getQuickVoidY()).thenReturn(0);
        ArenaRegistry.bindWorld(world, arena);

        solid = mock(Block.class);
        when(solid.isSolid()).thenReturn(true);
        air = mock(Block.class);
        when(air.isSolid()).thenReturn(false);
        when(world.getBlockAt(anyInt(), anyInt(), anyInt())).thenReturn(air);

        player = mock(Player.class);
        when(player.getWorld()).thenReturn(world);
        when(player.getLocation()).thenReturn(new Location(world, 5.5, 70, 5.5));
        when(arena.isPlayerInArena(player)).thenReturn(true);
    }

    @AfterEach
    void tearDown() {
        ArenaRegistry.clear();
    }

    private PlayerDropItemEvent drop() {
        ItemStack stack = mock(ItemStack.class);
        when(stack.getType()).thenReturn(Material.DIRT);
        Item item = mock(Item.class);
        when(item.getItemStack()).thenReturn(stack);
        PlayerDropItemEvent event = mock(PlayerDropItemEvent.class);
        when(event.getPlayer()).thenReturn(player);
        when(event.getItemDrop()).thenReturn(item);
        return event;
    }

    @Test
    void ruleOffAllowsTheDrop() {
        rules.PreventVoidDrops = false;
        PlayerDropItemEvent event = drop();
        listener.playerDropItem(event);
        verify(event, never()).setCancelled(true);
    }

    @Test
    void blockBelowAllowsTheDrop() {
        when(world.getBlockAt(5, 40, 5)).thenReturn(solid);
        PlayerDropItemEvent event = drop();
        listener.playerDropItem(event);
        verify(event, never()).setCancelled(true);
    }

    @Test
    void nothingDownToTheVoidCancelsTheDrop() {
        PlayerDropItemEvent event = drop();
        listener.playerDropItem(event);
        verify(event).setCancelled(true);
    }

    @Test
    void blockBelowTheQuickVoidLevelDoesNotCount() {
        when(world.getBlockAt(5, -10, 5)).thenReturn(solid);
        PlayerDropItemEvent event = drop();
        listener.playerDropItem(event);
        verify(event).setCancelled(true);
    }

    @Test
    void worldMinHeightIsUsedWithoutQuickVoidY() {
        when(arena.getQuickVoidY()).thenReturn(null);
        when(world.getBlockAt(5, -10, 5)).thenReturn(solid);
        PlayerDropItemEvent event = drop();
        listener.playerDropItem(event);
        verify(event, never()).setCancelled(true);
        when(world.getBlockAt(5, -10, 5)).thenReturn(air);
        PlayerDropItemEvent second = drop();
        listener.playerDropItem(second);
        verify(second).setCancelled(true);
    }

    @Test
    void notPlayingAllowsTheDrop() {
        when(arena.status()).thenReturn(GameStatus.ending);
        PlayerDropItemEvent event = drop();
        listener.playerDropItem(event);
        verify(event, never()).setCancelled(true);
    }

    @Test
    void notInTheArenaAllowsTheDrop() {
        when(arena.isPlayerInArena(player)).thenReturn(false);
        PlayerDropItemEvent event = drop();
        listener.playerDropItem(event);
        verify(event, never()).setCancelled(true);
    }
}
