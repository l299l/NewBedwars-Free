package com.l299l.newbedwars.gui.model;

import com.l299l.newbedwars.arena.shops.customitems.CustomItem;
import com.l299l.newbedwars.gui.GuiText;
import com.l299l.newbedwars.text.RenderContext;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Collections;
import java.util.List;

public record GUICategory(String id, String name, CustomItem icon, List<GUIEntry> items, String description) implements GUIEntry {
    @Override
    public ItemStack getIcon(Player player) {
        ItemStack item = icon.getIcon(player);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            RenderContext ctx = RenderContext.of(player);
            meta.displayName(GuiText.template(name, ctx));
            if (description != null && !description.isEmpty()) {
                meta.lore(GuiText.lore(description, GuiText.LORE_SPLIT, ctx));
            } else {
                meta.lore(Collections.emptyList());
            }
            item.setItemMeta(meta);
        }
        return item;
    }
}
