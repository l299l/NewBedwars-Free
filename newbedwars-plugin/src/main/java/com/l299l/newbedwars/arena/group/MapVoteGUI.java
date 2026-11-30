package com.l299l.newbedwars.arena.group;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.join.ArenaJoinService;
import com.l299l.newbedwars.gui.GuiText;
import com.l299l.newbedwars.text.RenderContext;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import com.l299l.newbedwars.version.VersionCompat;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MapVoteGUI implements InventoryHolder {
    private final MapVoteManager manager;
    private final Player viewer;
    private final IArena host;
    private final Inventory inv;
    private final Map<Integer, VoteOption> slots = new HashMap<>();

    public MapVoteGUI(MapVoteManager manager, Player viewer, IArena host) {
        this.manager = manager;
        this.viewer = viewer;
        this.host = host;
        int count = Math.max(1, manager.allOptions(host).size());
        int size = Math.min(54, Math.max(9, (int) Math.ceil(count / 9.0) * 9));
        inv = Bukkit.createInventory(this, size, GuiText.titleKey(viewer, Msg.MAP_VOTE_GUI_TITLE));
        render();
    }

    public void render() {
        inv.clear();
        slots.clear();
        ArenaGroup group = manager.votingGroup(host);
        if (group == null) return;
        Material icon = Material.matchMaterial(group.getDisplayItem());
        if (icon == null || icon.isAir() || !icon.isItem()) icon = Material.PAPER;
        MapVote vote = manager.vote(host);
        String own = vote.voteOf(viewer.getUniqueId());
        int slot = 0;
        for (VoteOption option : manager.allOptions(host)) {
            if (slot >= inv.getSize()) break;
            boolean mine = option.matches(own);
            ItemStack item = new ItemStack(icon);
            ItemMeta meta = item.getItemMeta();
            RenderContext ctx = context(viewer, option, vote);
            meta.displayName(GuiText.key(viewer, Msg.MAP_VOTE_ENTRY_NAME, ctx));
            List<Component> lore = new ArrayList<>(GuiText.loreFromKey(viewer, Msg.MAP_VOTE_ENTRY_LORE, ctx));
            if (option.isRemote()) lore.add(GuiText.field(viewer, Msg.GUI_SERVER, GuiText.text(String.valueOf(option.server()), NamedTextColor.WHITE)));
            lore.add(GuiText.key(viewer, mine ? Msg.MAP_VOTE_YOUR_VOTE : Msg.MAP_VOTE_CLICK_TO_VOTE));
            meta.lore(lore);
            if (mine) {
                VersionCompat.addGlowEffect(meta);
            }
            item.setItemMeta(meta);
            inv.setItem(slot, item);
            slots.put(slot, option);
            slot++;
        }
    }

    private static RenderContext context(Player viewer, VoteOption option, MapVote vote) {
        return RenderContext.of(viewer).withText("arena", option.arenaName())
                .with("votes", vote.votes(option.key()))
                .with("players", option.players())
                .with("max", option.maxPlayers());
    }

    public VoteOption optionAt(int slot) {
        return slots.get(slot);
    }

    public IArena arenaAt(int slot) {
        VoteOption o = slots.get(slot);
        return o == null ? null : o.localArena();
    }

    public IArena getHost() {
        return host;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inv;
    }
}
