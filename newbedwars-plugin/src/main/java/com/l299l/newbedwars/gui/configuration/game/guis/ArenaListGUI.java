package com.l299l.newbedwars.gui.configuration.game.guis;

import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import org.bukkit.Bukkit;
import com.l299l.newbedwars.gui.GuiText;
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
import java.util.function.Predicate;

public abstract class ArenaListGUI implements InventoryHolder {
    private final Inventory inv;
    private final Map<Integer, IArena> slotToArena = new HashMap<>();
    protected final Player viewer;

    protected ArenaListGUI(Player viewer, Component title, Predicate<IArena> filter) {
        this.viewer = viewer;
        List<IArena> arenas = ArenaRegistry.all().stream()
                .filter(IArena::isEnabled)
                .filter(filter)
                .sorted((a, b) -> a.getArenaName().compareToIgnoreCase(b.getArenaName()))
                .toList();

        int size = Math.min(54, Math.max(9, (int) Math.ceil(arenas.size() / 9.0) * 9));
        inv = Bukkit.createInventory(this, size, title);

        for (int i = 0; i < arenas.size() && i < size; i++) {
            IArena arena = arenas.get(i);
            inv.setItem(i, buildArenaItem(arena));
            slotToArena.put(i, arena);
        }
    }

    protected abstract ItemStack buildArenaItem(IArena arena);

    protected static Material statusMaterial(GameStatus status) {
        return switch (status) {
            case waiting -> Material.LIME_WOOL;
            case starting -> Material.YELLOW_WOOL;
            case playing -> Material.RED_WOOL;
            case ending -> Material.ORANGE_WOOL;
            default -> Material.GRAY_WOOL;
        };
    }

    protected Component statusLabel(GameStatus status) {
        return switch (status) {
            case waiting -> GuiText.keyIn(viewer, Msg.GUI_STATUS_WAITING, NamedTextColor.GREEN);
            case starting -> GuiText.keyIn(viewer, Msg.GUI_STATUS_STARTING, NamedTextColor.YELLOW);
            case playing -> GuiText.keyIn(viewer, Msg.GUI_STATUS_PLAYING, NamedTextColor.RED);
            case ending -> GuiText.keyIn(viewer, Msg.GUI_STATUS_ENDING, NamedTextColor.GOLD);
            default -> GuiText.keyIn(viewer, Msg.GUI_STATUS_RESTARTING, NamedTextColor.GRAY);
        };
    }

    protected Component text(MessageKey key) {
        return GuiText.key(viewer, key);
    }

    public IArena getArena(int slot) {
        return slotToArena.get(slot);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inv;
    }
}
