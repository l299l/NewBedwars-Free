package com.l299l.newbedwars.arena.team;

import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.gui.GuiText;
import com.l299l.newbedwars.text.RenderContext;
import net.kyori.adventure.text.Component;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.utils.TeamColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TeamSelectorGUI implements InventoryHolder {
    private final TeamSelectorManager manager;
    private final Player viewer;
    private final IArena arena;
    private final Inventory inv;
    private final Map<Integer, String> slots = new HashMap<>();

    public TeamSelectorGUI(TeamSelectorManager manager, Player viewer, IArena arena) {
        this.manager = manager;
        this.viewer = viewer;
        this.arena = arena;
        int count = arena.getTeams().size() + 1;
        int size = Math.min(54, Math.max(9, (int) Math.ceil(count / 9.0) * 9));
        inv = Bukkit.createInventory(this, size, GuiText.titleKey(viewer, Msg.TEAM_SELECTOR_GUI_TITLE));
        render();
    }

    public void render() {
        inv.clear();
        slots.clear();
        String mine = manager.pickedTeam(viewer, arena);
        Map<String, Integer> counts = manager.pickedCounts(arena);
        List<Team> teams = new ArrayList<>(arena.getTeams().values());
        teams.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        int slot = 0;
        for (Team team : teams) {
            if (slot >= inv.getSize() - 1) break;
            String name = team.getName();
            int count = counts.getOrDefault(name, 0);
            ItemStack item = new ItemStack(TeamColor.wool(team.getColor()), Math.min(64, Math.max(1, count)));
            ItemMeta meta = item.getItemMeta();
            RenderContext teamCtx = RenderContext.of(viewer).with("team", team.coloredName());
            meta.displayName(GuiText.key(viewer, Msg.TEAM_SELECTOR_ENTRY_NAME, teamCtx));
            List<Component> lore = new ArrayList<>(GuiText.loreFromKey(viewer, Msg.TEAM_SELECTOR_ENTRY_LORE,
                    teamCtx.with("players", count).with("max", arena.getMaxInTeam())));
            for (Player member : manager.pickedPlayers(arena, name)) {
                lore.add(GuiText.key(viewer, Msg.TEAM_SELECTOR_MEMBER_LINE,
                        RenderContext.about(viewer, member).withText("player", member.getName())));
            }
            lore.add(Component.empty());
            MessageKey status;
            if (name.equals(mine)) {
                status = Msg.TEAM_SELECTOR_YOUR_TEAM;
            } else {
                TeamPicks.Result result = manager.check(viewer, arena, name);
                status = switch (result) {
                    case OK -> Msg.TEAM_SELECTOR_CLICK_TO_JOIN;
                    case FULL -> Msg.TEAM_SELECTOR_FULL;
                    case UNBALANCED -> Msg.TEAM_SELECTOR_UNBALANCED;
                    default -> Msg.TEAM_SELECTOR_UNKNOWN_TEAM;
                };
            }
            if (status == Msg.TEAM_SELECTOR_UNKNOWN_TEAM) {
                lore.add(GuiText.key(viewer, status, RenderContext.of(viewer).withText("team", team.getDisplayName())));
            } else {
                lore.add(GuiText.key(viewer, status));
            }
            meta.lore(lore);
            item.setItemMeta(meta);
            inv.setItem(slot, item);
            slots.put(slot, name);
            slot++;
        }
        ItemStack random = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = random.getItemMeta();
        meta.displayName(GuiText.key(viewer, Msg.TEAM_SELECTOR_RANDOM_NAME));
        meta.lore(GuiText.loreFromKey(viewer, Msg.TEAM_SELECTOR_RANDOM_LORE));
        random.setItemMeta(meta);
        inv.setItem(inv.getSize() - 1, random);
    }

    public IArena getArena() {
        return arena;
    }

    public String teamAt(int rawSlot) {
        return slots.get(rawSlot);
    }

    public boolean isRandomSlot(int rawSlot) {
        return rawSlot == inv.getSize() - 1;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inv;
    }
}
