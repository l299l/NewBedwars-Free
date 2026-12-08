package com.l299l.newbedwars.gui.configuration.setup.guis;

import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.setup.ArenaInfo;
import com.l299l.newbedwars.gui.ItemBuilder;
import com.l299l.newbedwars.arena.team.Team;
import org.bukkit.Bukkit;
import com.l299l.newbedwars.gui.GuiText;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ArenaInfoTeamGUI implements InventoryHolder {
    private final Inventory inv;
    private final Team team;
    private final IArena arena;
    private final Player viewer;

    public ArenaInfoTeamGUI(Player viewer, IArena arena, Team team) {
        this.viewer = viewer;
        this.arena = arena;
        this.team = team;
        inv = Bukkit.createInventory(this, 27, GuiText.bold(Component.text(team.getName(), team.textColor()))
                .append(Component.text(" - ", NamedTextColor.GRAY))
                .append(ArenaInfo.text(viewer, Msg.INFO_TEAM_DETAILS).colorIfAbsent(NamedTextColor.GRAY)));
        init();
    }

    private void init() {
        for (int i = 0; i < 9; i++) inv.setItem(i, new ItemStack(Material.BLACK_STAINED_GLASS_PANE));
        for (int i = 18; i < 27; i++) inv.setItem(i, new ItemStack(Material.BLACK_STAINED_GLASS_PANE));
        inv.setItem(9, new ItemStack(Material.BLACK_STAINED_GLASS_PANE));
        inv.setItem(11, new ItemStack(Material.BLACK_STAINED_GLASS_PANE));
        inv.setItem(17, new ItemStack(Material.BLACK_STAINED_GLASS_PANE));
        inv.setItem(19, new ItemStack(Material.BLACK_STAINED_GLASS_PANE));
        inv.setItem(26, new ItemStack(Material.BLACK_STAINED_GLASS_PANE));

        int slot = 10;

        for (ArenaInfo.TeamSetting setting : ArenaInfo.teamSettings(team)) {
            if (slot >= 27) break;
            List<Component> lore = !setting.set() ? List.of(ArenaInfo.notSet(viewer))
                    : setting.area() ? List.of(detail(Msg.INFO_POS1, setting.pos1()), detail(Msg.INFO_POS2, setting.pos2()))
                    : List.of(detail(Msg.INFO_LOCATION, setting.pos1()));
            NamedTextColor color = setting.set() ? NamedTextColor.GREEN : NamedTextColor.RED;
            inv.setItem(slot++, ItemBuilder.of(setting.icon())
                    .name(GuiText.line(setting.labelText(viewer).colorIfAbsent(color), Component.text(" "), ArenaInfo.tickText(viewer, setting.set())))
                    .lore(lore)
                    .build());
        }

        inv.setItem(22, ItemBuilder.of(Material.ARROW).name(ArenaInfo.text(viewer, Msg.INFO_BACK).colorIfAbsent(NamedTextColor.GRAY)).build());
    }

    private Component detail(MessageKey key, Location location) {
        return GuiText.line(ArenaInfo.text(viewer, key).colorIfAbsent(NamedTextColor.GRAY), Component.text(": ", NamedTextColor.GRAY),
                ArenaInfo.loc(viewer, location));
    }

    public Team getTeam() {
        return team;
    }

    public IArena getArena() {
        return arena;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inv;
    }
}
