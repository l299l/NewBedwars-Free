package com.l299l.newbedwars.gui.configuration.game.guis;

import com.l299l.newbedwars.arena.shops.customitems.ItemPricing;
import com.l299l.newbedwars.gui.model.GUIEntry;

import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.shops.customitems.CustomItem;
import com.l299l.newbedwars.gui.BasicGUI;
import com.l299l.newbedwars.gui.GUIManager;
import com.l299l.newbedwars.gui.GUISave;
import com.l299l.newbedwars.gui.model.GUICategory;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.player.PlayerProfile;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextRenderer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ShopGUI extends BasicGUI {
    private Inventory inv;
    private final List<GUICategory> categories;
    private final GUISave guiSave;
    private final GUICategory guiCategory;
    private final List<GUIEntry> items;

    public ShopGUI(GUIManager guiManager, Player player, GUISave guiSave, GUICategory category) {
        super(guiManager, player);
        inv = null;
        categories = new ArrayList<>();
        items = new ArrayList<>();
        this.guiSave = guiSave;
        this.guiCategory = category;
        init(guiSave);
    }

    private void init(GUISave guiSave) {
        if (inv == null) inv = Bukkit.createInventory(this, guiSave.getSize(),
                TextRenderer.render(guiSave.getName(), RenderContext.of(getPlayer())));
        else inv.clear();
        for (int i = 0; i < guiSave.getSize(); i++) {
            items.add(null);
        }
        int headerSize = guiSave.getHeaderSize();
        int footerSize = guiSave.getFooterSize();
        int contentSize = guiSave.getSize() - headerSize - footerSize;

        for (int i = 0; i < headerSize; i++) {
            render(i, guiSave.getItem(i));
        }

        boolean isHomePage = guiCategory == null || guiCategory.id().isEmpty()
                || guiCategory.id().equalsIgnoreCase("home");

        if (isHomePage) {

            IArena arena = ArenaRegistry.byWorld(getPlayer().getWorld());
            boolean isShopGui = arena != null && guiSave.getGuiId().equals(arena.getShopGuiId());
            PlayerProfile playerIns = isShopGui
                    ? NewBedwars.plugin.getPlayerManager().getPlayer(getPlayer().getName()) : null;
            Map<String, List<String>> fastBuyPerCat = (isShopGui && playerIns != null)
                    ? playerIns.fastBuyPerCategory() : Map.of();

            if (!fastBuyPerCat.isEmpty()) {
                renderCustomFastBuy(headerSize, fastBuyPerCat);
                renderFromSlot(headerSize + contentSize);
            } else {
                renderFromSlot(headerSize);
            }

        } else {
            int itemsSize = guiCategory.items().size();
            int itemsInLine = 5;
            int marginSize = 2;
            int lines = (contentSize / 9);
            if (itemsInLine * lines < itemsSize) {
                itemsInLine = 7;
                marginSize = 1;
                if (itemsInLine * lines < itemsSize) {
                    itemsInLine = 9;
                    marginSize = 0;
                }
            }
            int i = headerSize;
            int j = 0;
            boolean end = itemsSize == 0;
            for (int l = 0; l < lines && !end; l++) {
                i += marginSize;
                for (int k = 0; k < itemsInLine; k++) {
                    render(i, guiCategory.items().get(j));
                    i++;
                    j++;
                    if (j >= itemsSize) {
                        end = true;
                        break;
                    }
                }
                i += marginSize;
                if (end) break;
            }
            renderFromSlot(headerSize + contentSize);
        }
    }

    public void refresh() {
        categories.clear();
        items.clear();
        init(guiSave);
    }

    private void renderFromSlot(int start) {
        for (int i = start; i < guiSave.getItems().size(); i++) {
            render(i, guiSave.getItem(i));
        }
    }

    private void render(int slot, GUIEntry item) {
        if (item == null) return;
        if (item instanceof CustomItem custom) {
            inv.setItem(slot, custom.getIcon(getPlayer(), offer(custom)));
        } else {
            inv.setItem(slot, item.getIcon(getPlayer()));
        }
        if (item instanceof GUICategory category) categories.add(category);
        items.set(slot, item);
    }

    private void renderCustomFastBuy(int headerSize, Map<String, List<String>> fastBuyPerCat) {
        List<GUICategory> orderedCats = new ArrayList<>();
        for (int i = 0; i < headerSize; i++) {
            GUIEntry o = guiSave.getItem(i);
            if (o instanceof GUICategory cat && !cat.id().equalsIgnoreCase("home")) {
                orderedCats.add(cat);
            }
        }
        int numCats = orderedCats.size();
        if (numCats == 0) return;

        int margin = (9 - Math.min(numCats, 9)) / 2;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < Math.min(numCats, 9); col++) {
                GUICategory cat = orderedCats.get(col);
                List<String> catItems = fastBuyPerCat.get(cat.id());
                if (catItems == null || row >= catItems.size()) continue;
                String itemName = catItems.get(row);
                if (itemName == null || itemName.isBlank()) continue;
                CustomItem ci = NewBedwars.plugin.getCustomItemManager().getCustomItem(itemName);
                if (ci == null) continue;
                int slot = headerSize + row * 9 + margin + col;
                if (slot < guiSave.getSize()) {
                    render(slot, ci);
                }
            }
        }
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inv;
    }

    public List<GUICategory> getCategories() { return categories; }
    public GUISave getGuiSave() { return guiSave; }

    public ItemPricing.Offer offer(CustomItem item) {
        return ItemPricing.offer(item, guiSave.getDefinition(),
                ArenaRegistry.byWorld(getPlayer().getWorld()));
    }
    public GUICategory getActualGuiCategory() { return guiCategory; }
    public GUIEntry getItemOnSlot(int slot) { return items.get(slot); }
    public void addCategory(GUICategory category) { categories.add(category); }
    public void removeCategory(GUICategory category) { categories.remove(category); }
}
