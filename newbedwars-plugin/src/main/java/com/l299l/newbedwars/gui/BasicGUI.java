package com.l299l.newbedwars.gui;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextRenderer;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.InventoryHolder;

public abstract class BasicGUI implements InventoryHolder {
    private final GUIManager guiManager;
    private final Player player;
    private final Messages msg;

    protected BasicGUI(GUIManager guiManager, Player player) {
        this.guiManager = guiManager;
        this.player = player;
        this.msg = NewBedwars.plugin.getMessages();
    }

    protected GUIManager getGuiManager() {
        return guiManager;
    }

    protected Player getPlayer() {
        return player;
    }

    protected Component text(MessageKey key) {
        return GuiText.key(getPlayer(), key);
    }

    protected Component title(MessageKey key) {
        return TextRenderer.render(key, RenderContext.of(getPlayer()));
    }

    protected Messages getMsg() {
        return msg;
    }

}
