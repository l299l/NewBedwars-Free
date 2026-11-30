package com.l299l.newbedwars.gui.configuration.game.listener;

import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.gui.configuration.game.guis.spectator.SpectatorEffectsGUI;
import com.l299l.newbedwars.gui.configuration.game.guis.spectator.SpectatorPlayersGUI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class SpectatorGUISettings implements Listener {

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (e.getClickedInventory() == null) return;
        if (!(e.getWhoClicked() instanceof Player player)) return;

        if (e.getClickedInventory().getHolder() instanceof SpectatorPlayersGUI) {
            e.setCancelled(true);
            ItemStack clicked = e.getCurrentItem();
            if (clicked == null || clicked.getItemMeta() == null) return;
            if (!(clicked.getItemMeta() instanceof SkullMeta skull)) return;
            String targetName = skull.getOwningPlayer() == null ? null : skull.getOwningPlayer().getName();
            if (targetName == null) return;
            Player target = Bukkit.getPlayerExact(targetName);
            IArena arena = ArenaRegistry.byWorld(player.getWorld());
            if (arena != null && SpectatorPlayersGUI.ownTeamOnly(arena, player)
                    && (arena.getTeam(target) == null || !arena.getTeam(target).equals(arena.getTeam(player)))) {
                player.closeInventory();
                return;
            }
            if (target != null && target.isOnline()) {
                player.closeInventory();
                player.teleport(target.getLocation());
            }
            return;
        }

        if (e.getClickedInventory().getHolder() instanceof SpectatorEffectsGUI) {
            e.setCancelled(true);
            int slot = e.getSlot();
            if (slot == 2) toggleEffect(player, PotionEffectType.NIGHT_VISION, 2);
            else if (slot == 6) toggleEffect(player, PotionEffectType.SPEED, 1);
            player.closeInventory();
        }
    }

    private void toggleEffect(Player player, PotionEffectType type, int amplifier) {
        if (player.hasPotionEffect(type)) {
            player.removePotionEffect(type);
        } else {
            player.addPotionEffect(new PotionEffect(type, Integer.MAX_VALUE, amplifier, false, false));
        }
    }
}
