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


public class DeleteConfirmGUI extends BasicGUI {
    private final Inventory inv;
    private final String arenaName;

    public DeleteConfirmGUI(GUIManager guiManager, Player player, String arenaName) {
        super(guiManager, player);
        this.arenaName = arenaName;
        inv = Bukkit.createInventory(this, 9, title(Msg.CONFIRM_DELETE_GUI_NAME));
        init();
    }

    public String getArenaName() {
        return arenaName;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inv;
    }

    private void init() {
        RenderContext ctx = RenderContext.of(getPlayer()).withText("arenaname", arenaName);
        for (int i = 0; i < 4; i++) {
            inv.setItem(i, getGuiManager().createItem(GuiText.yes(getPlayer(), true), Material.GREEN_STAINED_GLASS_PANE,
                    GuiText.loreFromKey(getPlayer(), Msg.DELETE_YES_LORE, ";", ctx), false));
        }

        inv.setItem(4, getGuiManager().createItem(GuiText.key(getPlayer(), Msg.DELETE_INFO, ctx), Material.BARRIER,
                GuiText.loreFromKey(getPlayer(), Msg.DELETE_INFO_LORE, ";", ctx), true));

        for (int i = 5; i < 9; i++) {
            inv.setItem(i, getGuiManager().createItem(GuiText.yes(getPlayer(), false), Material.RED_STAINED_GLASS_PANE,
                    GuiText.loreFromKey(getPlayer(), Msg.DELETE_NO_LORE, ";", ctx), false));
        }
    }
}
