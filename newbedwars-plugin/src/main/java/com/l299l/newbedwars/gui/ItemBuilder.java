package com.l299l.newbedwars.gui;

import com.l299l.newbedwars.version.VersionCompat;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;
import java.util.List;

public final class ItemBuilder {
    private final ItemStack item;
    private Component name;
    private List<Component> lore;
    private boolean glow;

    private ItemBuilder(Material material, int amount) {
        item = new ItemStack(material, amount);
    }

    public static ItemBuilder of(Material material) {
        return new ItemBuilder(material, 1);
    }

    public static ItemBuilder of(Material material, int amount) {
        return new ItemBuilder(material, amount);
    }

    public ItemBuilder name(Component name) {
        this.name = name == null ? null : GuiText.noItalic(name);
        return this;
    }

    public ItemBuilder lore(Component... lines) {
        this.lore = lines.length == 0 ? null : Arrays.asList(lines);
        return this;
    }

    public ItemBuilder lore(List<Component> lines) {
        this.lore = lines;
        return this;
    }

    public ItemBuilder glow(boolean glow) {
        this.glow = glow;
        return this;
    }

    public ItemStack build() {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        if (name != null) meta.displayName(name);
        if (lore != null) meta.lore(lore.stream().map(GuiText::noItalic).toList());
        if (glow) VersionCompat.addGlowEffect(meta);
        item.setItemMeta(meta);
        return item;
    }
}
