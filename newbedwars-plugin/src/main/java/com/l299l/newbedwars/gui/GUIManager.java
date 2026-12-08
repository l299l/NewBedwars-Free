package com.l299l.newbedwars.gui;

import com.l299l.newbedwars.config.lang.Msg;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.gui.configuration.game.listener.ArenaSelectGUISettings;
import com.l299l.newbedwars.gui.configuration.game.listener.FastBuyCustomizerGUISettings;
import com.l299l.newbedwars.gui.configuration.game.listener.ItemPickerGUISettings;
import com.l299l.newbedwars.gui.configuration.game.listener.ProfileGUISettings;
import com.l299l.newbedwars.gui.configuration.game.listener.ShopGUISettings;
import com.l299l.newbedwars.gui.configuration.game.listener.SpectateSelectGUISettings;
import com.l299l.newbedwars.gui.configuration.game.listener.SpectatorGUISettings;
import com.l299l.newbedwars.gui.configuration.setup.listener.ArenaInfoGUISettings;
import com.l299l.newbedwars.gui.configuration.setup.listener.BasicConfigurationGUISettings;
import com.l299l.newbedwars.gui.configuration.setup.listener.ConfirmLeaveGUISettings;
import com.l299l.newbedwars.gui.configuration.setup.listener.DeleteConfirmGUISettings;
import com.l299l.newbedwars.gui.configuration.setup.listener.SetupPickerGUISettings;
import com.l299l.newbedwars.version.VersionCompat;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.HashMap;
import java.util.List;

public class GUIManager {
    private final HashMap<String, GUISave> guis;

    public GUIManager() {
        guis = new HashMap<>();
    }
    public void reloadGuis() {
        NewBedwars plugin = NewBedwars.plugin;
        plugin.getServer().getPluginManager().registerEvents(new GUIProtectionListener(), plugin);
        plugin.getServer().getPluginManager().registerEvents(new ArenaInfoGUISettings(), plugin);
        plugin.getServer().getPluginManager().registerEvents(new BasicConfigurationGUISettings(), plugin);
        plugin.getServer().getPluginManager().registerEvents(new ConfirmLeaveGUISettings(), plugin);
        plugin.getServer().getPluginManager().registerEvents(new DeleteConfirmGUISettings(), plugin);
        plugin.getServer().getPluginManager().registerEvents(new SetupPickerGUISettings(), plugin);
        plugin.getServer().getPluginManager().registerEvents(new ShopGUISettings(), plugin);
        plugin.getServer().getPluginManager().registerEvents(new SpectatorGUISettings(), plugin);
        plugin.getServer().getPluginManager().registerEvents(new ProfileGUISettings(), plugin);
        plugin.getServer().getPluginManager().registerEvents(new FastBuyCustomizerGUISettings(), plugin);
        plugin.getServer().getPluginManager().registerEvents(new ItemPickerGUISettings(), plugin);
        plugin.getServer().getPluginManager().registerEvents(new ArenaSelectGUISettings(), plugin);
        plugin.getServer().getPluginManager().registerEvents(new SpectateSelectGUISettings(), plugin);
        refresh();
    }

    public void refresh() {
        guis.clear();
        for (GUISave guiSave : NewBedwars.plugin.getDataManager().getGuiData()) {
            guis.put(guiSave.getGuiId(), guiSave);
        }
    }

    public GUISave getGui(String id) {
        return guis.get(id);
    }

    public HashMap<String, GUISave> getGuis() {
        return guis;
    }

    public ItemStack createIcon(String icon, Component name, List<Component> lore, Boolean enchanted) {
        ItemStack it;
        if (Material.matchMaterial(icon) == null) {
            it = getPlayerHead(icon, name, lore);
            if (enchanted) {
                ItemMeta meta = it.getItemMeta();
                VersionCompat.addGlowEffect(meta);
                it.setItemMeta(meta);
            }
        } else {
            it = createItem(name, Material.matchMaterial(icon), lore, enchanted);
        }
        return it;
    }

    public ItemStack createItem(Component name, Material mat, List<Component> lore, Boolean enchanted) {
        return ItemBuilder.of(mat).name(name).lore(lore).glow(Boolean.TRUE.equals(enchanted)).build();
    }

    public ItemStack getPlayerHead(String player, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        assert meta != null;
        meta.setOwningPlayer(Bukkit.getOfflinePlayer(player));
        meta.displayName(GuiText.noItalic(name));
        meta.lore(lore.stream().map(GuiText::noItalic).toList());
        item.setItemMeta(meta);
        return item;
    }

    public ItemStack getRightArrow(Player p) {
        return getPlayerHead("MHF_ArrowRight", GuiText.key(p, "gui.right-arrow.name"), GuiText.loreFromKey(p, "gui.right-arrow.lore"));
    }

    public ItemStack getLeftArrow(Player p) {
        return getPlayerHead("MHF_ArrowLeft", GuiText.key(p, "gui.left-arrow.name"), GuiText.loreFromKey(p, "gui.left-arrow.lore"));
    }

    public ItemStack getLeaveItem(Player p) {
        return createItem(GuiText.key(p, Msg.LEAVE_ITEM_NAME), Material.RED_BED, GuiText.loreFromKey(p, Msg.LEAVE_ITEM_LORE), false);
    }

    public ItemStack getSpectatorItem(Player p) {
        return createItem(GuiText.key(p, Msg.SPECTATOR_ITEM_NAME), Material.COMPASS, GuiText.loreFromKey(p, Msg.SPECTATOR_ITEM_LORE), false);
    }

    public ItemStack getSpectatorEffectsItem(Player p) {
        return createItem(GuiText.key(p, Msg.SPECTATOR_EFFECTS_ITEM_NAME), Material.COMPARATOR, GuiText.loreFromKey(p, Msg.SPECTATOR_EFFECTS_ITEM_LORE), false);
    }
}
