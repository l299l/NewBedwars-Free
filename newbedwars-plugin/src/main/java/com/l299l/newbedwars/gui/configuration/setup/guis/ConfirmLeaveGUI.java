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
import org.jetbrains.annotations.NotNull;


public class ConfirmLeaveGUI extends BasicGUI {
    private final Inventory inv;
    private final Boolean all;

    public ConfirmLeaveGUI(GUIManager guiManager, Player player, Boolean all) {
        super(guiManager, player);
        this.all = all;
        inv = Bukkit.createInventory(this, 9, title(Msg.CONFIRM_LEAVE_GUI_NAME));
        init();
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inv;
    }

    public Boolean getAll() {
        return all;
    }

    private void init() {
        RenderContext ctx = RenderContext.of(getPlayer());
        for (int i = 0; i < 4; i++) {
            inv.setItem(i, getGuiManager().createItem(GuiText.yes(getPlayer(), true), Material.GREEN_STAINED_GLASS_PANE,
                    GuiText.loreFromKey(getPlayer(), Msg.YES_LORE, ";", ctx), false));
        }
        inv.setItem(4, getGuiManager().createItem(text(Msg.LEAVE_INFO), Material.ENCHANTED_BOOK,
                GuiText.loreFromKey(getPlayer(), Msg.LEAVE_INFO_LORE, ";", ctx), true));
        for (int i = 5; i < 9; i++) {
            inv.setItem(i, getGuiManager().createItem(GuiText.yes(getPlayer(), false), Material.RED_STAINED_GLASS_PANE,
                    GuiText.loreFromKey(getPlayer(), Msg.NO_LORE, ";", ctx), false));
        }
    }
}
