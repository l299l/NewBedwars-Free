package com.l299l.newbedwars.gui.configuration.game.guis;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.gui.GuiText;
import com.l299l.newbedwars.gui.ItemBuilder;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class SpectateSelectGUI extends ArenaListGUI {

    public SpectateSelectGUI(Player player) {
        super(player, GuiText.title(player, Msg.GUI_SPECTATE_ARENA_TITLE, NamedTextColor.DARK_AQUA), a -> true);
    }

    private boolean canSpectate(IArena arena) {
        return (arena.status() == GameStatus.playing || arena.status() == GameStatus.ending)
                && arena.getGamerules() != null && arena.getGamerules().AllowSpectators;
    }

    @Override
    protected ItemStack buildArenaItem(IArena arena) {
        GameStatus status = arena.status();
        boolean spectatable = canSpectate(arena);
        Component action;
        if (spectatable) {
            action = GuiText.keyIn(viewer, Msg.GUI_CLICK_SPECTATE, NamedTextColor.GREEN);
        } else if (arena.getGamerules() == null || !arena.getGamerules().AllowSpectators) {
            action = GuiText.keyIn(viewer, Msg.GUI_SPECTATING_DISABLED, NamedTextColor.RED);
        } else {
            action = GuiText.keyIn(viewer, Msg.GUI_GAME_NOT_STARTED, NamedTextColor.RED);
        }
        return ItemBuilder.of(spectatable ? statusMaterial(status) : Material.GRAY_WOOL)
                .name(spectatable
                        ? GuiText.bold(GuiText.text(arena.getArenaName(), NamedTextColor.AQUA))
                        : GuiText.text(arena.getArenaName(), NamedTextColor.DARK_GRAY).decorate(TextDecoration.STRIKETHROUGH))
                .lore(GuiText.field(viewer, Msg.GUI_STATUS, statusLabel(status)),
                        GuiText.field(viewer, Msg.GUI_PLAYERS, GuiText.countOf(viewer, arena.getActivePlayerCount(), arena.getMaxPlayers())),
                        GuiText.field(viewer, Msg.GUI_SPECTATORS, GuiText.text(String.valueOf(arena.getSpectators().size()), NamedTextColor.WHITE)),
                        Component.empty(),
                        action)
                .build();
    }
}
