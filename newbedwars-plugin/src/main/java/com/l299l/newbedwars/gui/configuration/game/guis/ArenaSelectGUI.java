package com.l299l.newbedwars.gui.configuration.game.guis;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.gui.GuiText;
import com.l299l.newbedwars.gui.ItemBuilder;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.function.Predicate;

public class ArenaSelectGUI extends ArenaListGUI {

    public ArenaSelectGUI(Player player) {
        this(player, a -> true);
    }

    public ArenaSelectGUI(Player player, Predicate<IArena> filter) {
        super(player, GuiText.title(player, Msg.GUI_SELECT_ARENA_TITLE, NamedTextColor.DARK_AQUA), filter);
    }

    @Override
    protected ItemStack buildArenaItem(IArena arena) {
        GameStatus status = arena.status();
        Component action;
        if (arena.isPlayerInArena(viewer) && status == GameStatus.playing) {
            action = GuiText.keyIn(viewer, Msg.GUI_CLICK_REJOIN, NamedTextColor.GREEN);
        } else if (status == GameStatus.waiting || status == GameStatus.starting) {
            action = GuiText.keyIn(viewer, Msg.GUI_CLICK_JOIN, NamedTextColor.GREEN);
        } else {
            action = GuiText.keyIn(viewer, Msg.GUI_GAME_IN_PROGRESS, NamedTextColor.RED);
        }
        return ItemBuilder.of(statusMaterial(status))
                .name(GuiText.bold(GuiText.text(arena.getArenaName(), NamedTextColor.AQUA)))
                .lore(GuiText.field(viewer, Msg.GUI_STATUS, statusLabel(status)),
                        GuiText.field(viewer, Msg.GUI_PLAYERS, GuiText.countOf(viewer, arena.getActivePlayerCount(), arena.getMaxPlayers())),
                        GuiText.field(viewer, Msg.GUI_TEAMS, GuiText.text(String.valueOf(arena.getTeams().size()), NamedTextColor.WHITE)),
                        Component.empty(),
                        action)
                .build();
    }
}
