package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.player.inventory.ArmorContents;
import com.l299l.newbedwars.arena.shops.customitems.CustomItem;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.utils.MainThread;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Optional;

final class ApiShops {
    private ApiShops() {}

    static boolean openShop(Player player) {
        MainThread.require("openShop");
        Team team = playingTeam(player);
        if (team == null || team.getTeamShop() == null) return false;
        return team.getTeamShop().open(player);
    }

    static boolean openUpgrades(Player player) {
        MainThread.require("openUpgrades");
        Team team = playingTeam(player);
        if (team == null || team.getTeamUpgrades() == null) return false;
        return team.getTeamUpgrades().open(player);
    }

    private static Team playingTeam(Player player) {
        if (player == null) return null;
        IArena arena = ArenaRegistry.byWorld(player.getWorld());
        if (arena == null || arena.status() != GameStatus.playing || !arena.isPlayerInArena(player)
                || arena.getSpectators().contains(player) || arena.getPlayer(player.getUniqueId()) == null) return null;
        return arena.getTeam(player);
    }

    static Optional<String> itemName(ItemStack item) {
        return Optional.ofNullable(CustomItem.nameOf(item));
    }

    static Optional<ItemStack> create(String name, Player viewer) {
        MainThread.require("createShopItem");
        CustomItem item = find(name);
        return item == null || viewer == null ? Optional.empty() : Optional.of(item.getItem(viewer));
    }

    static boolean give(Player player, String name, int amount) {
        MainThread.require("giveShopItem");
        CustomItem item = find(name);
        if (item == null || player == null || amount < 1) return false;
        ArmorContents.giveOrDrop(player, item.getItem(player, amount));
        return true;
    }

    private static CustomItem find(String name) {
        return name == null || NewBedwars.plugin.getCustomItemManager() == null ? null
                : NewBedwars.plugin.getCustomItemManager().getCustomItem(name.trim());
    }
}
