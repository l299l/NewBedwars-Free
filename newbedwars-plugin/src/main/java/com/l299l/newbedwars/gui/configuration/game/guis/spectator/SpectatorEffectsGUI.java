package com.l299l.newbedwars.gui.configuration.game.guis.spectator;

import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.gui.BasicGUI;
import net.kyori.adventure.text.Component;
import com.l299l.newbedwars.gui.GUIManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class SpectatorEffectsGUI extends BasicGUI {
    private final Inventory inv;

    public SpectatorEffectsGUI(GUIManager guiManager, Player player) {
        super(guiManager, player);
        inv = Bukkit.createInventory(this, 9, title(Msg.SPECTATOR_EFFECTS_GUI_NAME));
        init();
    }

    private void init() {
        Player p = getPlayer();
        boolean hasNightVision = p.hasPotionEffect(PotionEffectType.NIGHT_VISION);
        boolean hasSpeed = p.hasPotionEffect(PotionEffectType.SPEED);

        inv.setItem(2, buildEffectItem(Material.GOLDEN_CARROT,
                Msg.SPECTATOR_NIGHT_VISION_NAME,
                Msg.SPECTATOR_NIGHT_VISION_LORE,
                hasNightVision));
        inv.setItem(6, buildEffectItem(Material.SUGAR,
                Msg.SPECTATOR_SPEED_NAME,
                Msg.SPECTATOR_SPEED_LORE,
                hasSpeed));
    }

    private ItemStack buildEffectItem(Material mat, MessageKey nameKey, MessageKey loreKey, boolean active) {
        MessageKey statusKey = active ? Msg.SPECTATOR_EFFECT_ENABLED : Msg.SPECTATOR_EFFECT_DISABLED;
        List<Component> loreList = List.of(text(loreKey), text(statusKey));
        return getGuiManager().createItem(text(nameKey), mat, loreList, active);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inv;
    }
}
