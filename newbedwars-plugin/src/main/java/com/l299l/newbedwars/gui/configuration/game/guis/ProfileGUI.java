package com.l299l.newbedwars.gui.configuration.game.guis;

import com.l299l.newbedwars.config.Languages;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.gui.ItemBuilder;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.gui.BasicGUI;
import com.l299l.newbedwars.gui.GUIManager;
import com.l299l.newbedwars.player.PlayerProfile;
import com.l299l.newbedwars.player.PlayerStats;
import org.bukkit.Bukkit;
import com.l299l.newbedwars.gui.GuiText;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextRenderer;
import com.l299l.newbedwars.utils.TimeUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ProfileGUI extends BasicGUI {
    private final Inventory inv;
    private final Player target;

    public ProfileGUI(GUIManager guiManager, Player viewer, Player target) {
        super(guiManager, viewer);
        this.target = target;
        inv = Bukkit.createInventory(this, 27, GuiText.bold(GuiText.color(TextRenderer.render(
                Msg.GUI_PROFILE_TITLE,
                RenderContext.of(viewer).withText("player", target.getName())), NamedTextColor.GOLD)));
        init();
    }

    private void init() {
        PlayerStats stats = NewBedwars.plugin.getPlayerManager().getStats(target.getName());

        inv.setItem(4, getGuiManager().getPlayerHead(target.getName(),
                GuiText.bold(GuiText.text(target.getName(), NamedTextColor.GOLD)),
                List.of(GuiText.field(getPlayer(), Msg.GUI_GAMES_PLAYED, GuiText.text(String.valueOf(stats.gamesPlayed()), NamedTextColor.WHITE)))));

        inv.setItem(10, statItem(Material.GREEN_STAINED_GLASS_PANE,
                GuiText.keyIn(getPlayer(), Msg.GUI_WINS, NamedTextColor.GREEN), stats.wins()));
        inv.setItem(11, statItem(Material.RED_STAINED_GLASS_PANE,
                GuiText.keyIn(getPlayer(), Msg.GUI_LOSSES, NamedTextColor.RED), stats.losses()));
        double wl = stats.losses() == 0 ? stats.wins() : (double) stats.wins() / stats.losses();
        inv.setItem(12, statItem(Material.LIME_STAINED_GLASS_PANE,
                GuiText.keyIn(getPlayer(), Msg.GUI_WIN_LOSS_RATIO, NamedTextColor.YELLOW), String.format("%.2f", wl)));
        inv.setItem(13, statItem(Material.YELLOW_STAINED_GLASS_PANE,
                GuiText.keyIn(getPlayer(), Msg.GUI_KILLS, NamedTextColor.YELLOW), stats.kills()));
        inv.setItem(14, statItem(Material.GRAY_STAINED_GLASS_PANE,
                GuiText.keyIn(getPlayer(), Msg.GUI_DEATHS, NamedTextColor.GRAY), stats.deaths()));
        double kd = stats.deaths() == 0 ? stats.kills() : (double) stats.kills() / stats.deaths();
        inv.setItem(15, statItem(Material.CYAN_STAINED_GLASS_PANE,
                GuiText.keyIn(getPlayer(), Msg.GUI_KILL_DEATH_RATIO, NamedTextColor.AQUA), String.format("%.2f", kd)));
        inv.setItem(16, statItem(Material.LIGHT_BLUE_STAINED_GLASS_PANE,
                GuiText.keyIn(getPlayer(), Msg.GUI_FINAL_KILLS, NamedTextColor.AQUA), stats.finalKills()));
        inv.setItem(17, statItem(Material.ORANGE_STAINED_GLASS_PANE,
                GuiText.keyIn(getPlayer(), Msg.GUI_BEDS_BROKEN, NamedTextColor.GOLD), stats.bedsBroken()));

        PlayerProfile ins = NewBedwars.plugin.getPlayerManager().getPlayer(target.getName());
        String langName = Languages.name(ins != null ? ins.language() : Languages.ENGLISH);
        inv.setItem(20, statItem(Material.PAPER,
                GuiText.keyIn(getPlayer(), Msg.GUI_LANGUAGE, NamedTextColor.LIGHT_PURPLE), langName));

        inv.setItem(24, ItemBuilder.of(Material.CLOCK)
                .name(GuiText.keyIn(getPlayer(), Msg.GUI_STREAKS_PLAYTIME, NamedTextColor.GREEN))
                .lore(GuiText.field(getPlayer(), Msg.GUI_WIN_STREAK, GuiText.text(String.valueOf(stats.winStreak()), NamedTextColor.WHITE)),
                        GuiText.field(getPlayer(), Msg.GUI_BEST_WIN_STREAK, GuiText.text(String.valueOf(stats.bestWinStreak()), NamedTextColor.WHITE)),
                        GuiText.field(getPlayer(), Msg.GUI_PLAYTIME, GuiText.color(TimeUtils.formatPlaytime(getPlayer(), stats.playtimeSeconds()), NamedTextColor.WHITE)))
                .build());

        if (getPlayer().equals(target)) {
            ItemStack fastBuyBtn = new ItemStack(Material.CHEST);
            ItemMeta meta = fastBuyBtn.getItemMeta();
            meta.displayName(GuiText.keyIn(getPlayer(), Msg.GUI_CUSTOMIZE_FAST_BUY, NamedTextColor.AQUA));
            meta.lore(List.of(GuiText.keyIn(getPlayer(), Msg.GUI_CUSTOMIZE_FAST_BUY_LORE, NamedTextColor.GRAY)));
            fastBuyBtn.setItemMeta(meta);
            inv.setItem(22, fastBuyBtn);
        }

        ItemStack close = new ItemStack(Material.BARRIER);
        ItemMeta closeMeta = close.getItemMeta();
        closeMeta.displayName(GuiText.keyIn(getPlayer(), Msg.GUI_CLOSE, NamedTextColor.RED));
        close.setItemMeta(closeMeta);
        inv.setItem(26, close);
    }

    private ItemStack statItem(Material mat, Component name, int value) {
        return statItem(mat, name, String.valueOf(value));
    }

    private ItemStack statItem(Material mat, Component name, String value) {
        return ItemBuilder.of(mat).name(name).lore(GuiText.text(value, NamedTextColor.WHITE)).build();
    }

    public Player getTarget() {
        return target;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inv;
    }
}
