package com.l299l.newbedwars.gui.model;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.Arena;
import com.l299l.newbedwars.arena.shops.TeamUpgrades;
import com.l299l.newbedwars.arena.shops.Upgrade;
import com.l299l.newbedwars.arena.shops.customitems.CustomItem;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.arena.shops.upgrades.UpgradePurchase;
import com.l299l.newbedwars.arena.shops.upgrades.UpgradeTier;
import com.l299l.newbedwars.gui.GuiText;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public record GUIUpgrade(String id, CustomItem icon) implements GUIEntry {

    public Upgrade upgrade() {
        try {
            return Upgrade.valueOf(id);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Override
    public ItemStack getIcon(Player player) {
        ItemStack item = icon.getIcon(NewBedwars.plugin.getPlayerManager().getPlayer(player.getName()).language(), player);
        Upgrade upgrade = upgrade();
        if (upgrade == null) return item;
        Arena arena = (Arena) ArenaRegistry.byWorld(player.getWorld());
        if (arena == null) return item;
        Team team = arena.getTeam(player);
        if (team == null) return item;
        TeamUpgrades tu = team.getTeamUpgrades();
        if (tu == null) return item;
        int currentLevel = tu.getUpgradeLevel(upgrade);
        int maxLevel = UpgradePurchase.maxLevel(arena, upgrade);
        UpgradeTier next = UpgradePurchase.nextTier(arena, upgrade, currentLevel);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        List<Component> lore = meta.lore() != null ? new ArrayList<>(meta.lore()) : new ArrayList<>();
        lore.add(GuiText.line(GuiText.keyIn(player, Msg.GUI_UPGRADE_LEVEL, NamedTextColor.GRAY), GuiText.text(": ", NamedTextColor.GRAY),
                GuiText.text(currentLevel + "/" + maxLevel, NamedTextColor.WHITE)));
        if (next != null) {
            lore.add(GuiText.line(GuiText.keyIn(player, Msg.GUI_UPGRADE_PRICE, NamedTextColor.GRAY), GuiText.text(": ", NamedTextColor.GRAY),
                    GuiText.text(next.price() + " ", NamedTextColor.YELLOW),
                    GuiText.keyIn(player, "Currency-" + next.currency().name(), NamedTextColor.YELLOW)));
        } else {
            lore.add(GuiText.keyIn(player, Msg.GUI_UPGRADE_MAXED, NamedTextColor.GREEN));
        }
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }
}
