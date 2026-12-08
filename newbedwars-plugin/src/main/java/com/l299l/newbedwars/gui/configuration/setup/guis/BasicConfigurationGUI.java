package com.l299l.newbedwars.gui.configuration.setup.guis;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.gui.BasicGUI;
import com.l299l.newbedwars.gui.GuiText;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.gui.GUIManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;


public class BasicConfigurationGUI extends BasicGUI {
    private final Inventory inv;

    public BasicConfigurationGUI(GUIManager guiManager, Player player) {
        super(guiManager, player);
        inv = Bukkit.createInventory(this, 27, title(Msg.CONFIGURATION_GUI_NAME));
        init();
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inv;
    }

    private void init(){
        for (int i = 0; i < 27; i++){
            if(i == 11) {
                inv.setItem(i, getGuiManager().createItem(text(Msg.NORMAL_SETUP), Material.COMPASS,
                        GuiText.loreFromKey(getPlayer(), Msg.NORMAL_SETUP_LORE, ";", RenderContext.of(getPlayer())), true));
            }else if(i == 13) {
                inv.setItem(i, getGuiManager().createItem(text(Msg.ADVANCED_SETUP), Material.NETHER_STAR,
                        GuiText.loreFromKey(getPlayer(), Msg.ADVANCED_SETUP_LORE, ";", RenderContext.of(getPlayer())), true));
            }else if(i == 15) {
                inv.setItem(i, getGuiManager().createItem(text(Msg.AUTOMATIC_SETUP), Material.REDSTONE_TORCH,
                        GuiText.loreFromKey(getPlayer(), Msg.AUTOMATIC_SETUP_LORE, ";", RenderContext.of(getPlayer())), true));
            }else {
                inv.setItem(i, new ItemStack(Material.BLACK_STAINED_GLASS_PANE, 1));
            }
        }
    }
}
