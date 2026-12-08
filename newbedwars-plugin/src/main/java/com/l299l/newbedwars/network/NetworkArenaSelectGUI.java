package com.l299l.newbedwars.network;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.common.protocol.payload.ArenaInfo;
import com.l299l.newbedwars.gui.GuiText;
import com.l299l.newbedwars.gui.ItemBuilder;
import org.bukkit.Bukkit;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class NetworkArenaSelectGUI implements InventoryHolder {
    private final Inventory inv;
    private final Map<Integer, RemoteArena> slotToArena = new HashMap<>();
    private final Player viewer;
    private final boolean spectate;

    public NetworkArenaSelectGUI(Player viewer, List<RemoteArena> arenas) {
        this(viewer, arenas, false);
    }

    public NetworkArenaSelectGUI(Player viewer, List<RemoteArena> arenas, boolean spectate) {
        this.viewer = viewer;
        this.spectate = spectate;
        List<RemoteArena> shown = arenas.stream()
                .filter(a -> a.info().state != ArenaInfo.State.DISABLED)
                .filter(a -> !spectate || isRunning(a))
                .toList();
        int size = Math.min(54, Math.max(9, (int) Math.ceil(shown.size() / 9.0) * 9));
        inv = Bukkit.createInventory(this, size, GuiText.title(viewer, spectate ? Msg.GUI_SPECTATE_ARENA_TITLE : Msg.GUI_SELECT_ARENA_TITLE,
                NamedTextColor.DARK_AQUA));
        for (int i = 0; i < shown.size() && i < size; i++) {
            inv.setItem(i, item(shown.get(i)));
            slotToArena.put(i, shown.get(i));
        }
    }

    private ItemStack item(RemoteArena a) {
        ArenaInfo info = a.info();
        Component action = spectate ? GuiText.keyIn(viewer, Msg.GUI_CLICK_SPECTATE, NamedTextColor.GREEN)
                : info.isJoinable() ? GuiText.keyIn(viewer, Msg.GUI_CLICK_JOIN, NamedTextColor.GREEN)
                : GuiText.keyIn(viewer, Msg.GUI_GAME_IN_PROGRESS, NamedTextColor.RED);
        return ItemBuilder.of(material(info.state))
                .name(GuiText.bold(GuiText.text(a.getName(), NamedTextColor.AQUA)))
                .lore(GuiText.field(viewer, Msg.GUI_STATUS, label(info.state)),
                        GuiText.field(viewer, Msg.GUI_PLAYERS, GuiText.countOf(viewer, info.players, info.maxPlayers)),
                        GuiText.field(viewer, Msg.GUI_TEAMS, GuiText.text(String.valueOf(info.teams), NamedTextColor.WHITE)),
                        GuiText.field(viewer, Msg.GUI_SERVER, GuiText.text(String.valueOf(a.getServer()), NamedTextColor.WHITE)),
                        Component.empty(),
                        action)
                .build();
    }

    private static Material material(ArenaInfo.State s) {
        if (s == null) return Material.GRAY_WOOL;
        return switch (s) {
            case WAITING -> Material.LIME_WOOL;
            case STARTING -> Material.YELLOW_WOOL;
            case PLAYING -> Material.RED_WOOL;
            case ENDING -> Material.ORANGE_WOOL;
            default -> Material.GRAY_WOOL;
        };
    }

    private Component label(ArenaInfo.State s) {
        if (s == null) return GuiText.keyIn(viewer, Msg.GUI_STATUS_RESTARTING, NamedTextColor.GRAY);
        return switch (s) {
            case WAITING -> GuiText.keyIn(viewer, Msg.GUI_STATUS_WAITING, NamedTextColor.GREEN);
            case STARTING -> GuiText.keyIn(viewer, Msg.GUI_STATUS_STARTING, NamedTextColor.YELLOW);
            case PLAYING -> GuiText.keyIn(viewer, Msg.GUI_STATUS_PLAYING, NamedTextColor.RED);
            case ENDING -> GuiText.keyIn(viewer, Msg.GUI_STATUS_ENDING, NamedTextColor.GOLD);
            default -> GuiText.keyIn(viewer, Msg.GUI_STATUS_RESTARTING, NamedTextColor.GRAY);
        };
    }

    static boolean isRunning(RemoteArena a) {
        return a.info().state == ArenaInfo.State.PLAYING || a.info().state == ArenaInfo.State.ENDING;
    }

    public boolean isSpectate() {
        return spectate;
    }

    public RemoteArena getArena(int slot) {
        return slotToArena.get(slot);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inv;
    }
}
