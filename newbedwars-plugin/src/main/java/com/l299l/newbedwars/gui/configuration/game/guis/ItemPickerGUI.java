package com.l299l.newbedwars.gui.configuration.game.guis;

import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.gui.model.GUIEntry;

import com.l299l.newbedwars.arena.shops.customitems.CustomItem;
import com.l299l.newbedwars.gui.BasicGUI;
import com.l299l.newbedwars.gui.GUIManager;
import com.l299l.newbedwars.gui.model.GUICategory;
import org.bukkit.Bukkit;
import com.l299l.newbedwars.gui.GuiText;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.text.TextRenderer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class ItemPickerGUI extends BasicGUI {
    public static final int BACK_SLOT = 35;

    private final Inventory inv;
    private final FastBuyCustomizerGUI parent;
    private final int catIndex;
    private final List<CustomItem> available;

    public ItemPickerGUI(GUIManager guiManager, Player player, FastBuyCustomizerGUI parent, int catIndex) {
        super(guiManager, player);
        this.parent = parent;
        this.catIndex = catIndex;

        GUICategory cat = parent.getCategory(catIndex);
        List<String> already = parent.getSelection().getOrDefault(cat.id(), List.of());

        available = new ArrayList<>();
        for (GUIEntry o : cat.items()) {
            if (o instanceof CustomItem ci && !already.contains(ci.getName())) {
                available.add(ci);
            }
        }

        Component catDisplayName = Component.text(TextOut.plain(TextRenderer.render(cat.name(), RenderContext.of(player))));
        inv = Bukkit.createInventory(this, 36, GuiText.color(TextRenderer.render(Msg.GUI_PICK_FOR,
                RenderContext.of(player).with("category", catDisplayName)), NamedTextColor.YELLOW));
        draw();
    }

    private void draw() {
        inv.clear();
        for (int i = 0; i < available.size() && i < BACK_SLOT; i++) {
            ItemStack icon = available.get(i).getIcon(getPlayer());
            ItemMeta m = icon.getItemMeta();
            if (m != null) {
                List<Component> lore = m.lore() != null ? new ArrayList<>(m.lore()) : new ArrayList<>();
                lore.add(GuiText.keyIn(getPlayer(), Msg.GUI_CLICK_ADD_FAST_BUY, NamedTextColor.GREEN));
                m.lore(lore);
                icon.setItemMeta(m);
            }
            inv.setItem(i, icon);
        }
        ItemStack back = new ItemStack(Material.ARROW);
        ItemMeta m = back.getItemMeta();
        if (m != null) {
            m.displayName(GuiText.keyIn(getPlayer(), Msg.GUI_BACK, NamedTextColor.RED));
            m.lore(List.of(GuiText.keyIn(getPlayer(), Msg.GUI_BACK_TO_CUSTOMIZER, NamedTextColor.GRAY)));
            back.setItemMeta(m);
        }
        inv.setItem(BACK_SLOT, back);
    }

    public FastBuyCustomizerGUI getParent() { return parent; }
    public int getCatIndex() { return catIndex; }

    public CustomItem getItemAt(int slot) {
        return (slot >= 0 && slot < available.size()) ? available.get(slot) : null;
    }

    @Override
    public @NotNull Inventory getInventory() { return inv; }
}
