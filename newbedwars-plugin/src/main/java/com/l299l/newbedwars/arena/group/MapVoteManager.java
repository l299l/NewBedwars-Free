package com.l299l.newbedwars.arena.group;

import com.l299l.newbedwars.parties.PartyLookup;
import com.l299l.newbedwars.utils.SafeRead;
import com.l299l.newbedwars.gui.GuiText;
import com.l299l.newbedwars.network.NetworkManager;
import com.l299l.newbedwars.network.RemoteArena;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.apiimpl.ApiEvents;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.join.ArenaJoinService;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.parties.Party;
import com.l299l.newbedwars.parties.PartyManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public final class MapVoteManager implements Listener {
    private static MapVoteManager instance;
    private final Map<String, MapVote> votes = new HashMap<>();
    private final Random random = new Random();

    public MapVoteManager() {
        instance = this;
    }

    public static MapVoteManager get() {
        return instance;
    }

    public static void gameEnded(IArena arena) {
        if (instance != null) instance.onGameEnded(arena);
    }

    public static void spectatorJoined(IArena arena, Player player) {
        if (instance != null && instance.isOpen(arena)) giveItem(player);
    }

    public static void playerLeft(IArena arena, Player player) {
        if (instance != null) instance.onLeave(arena, player);
    }

    public static Runnable closeEndVote(IArena arena) {
        return instance == null ? null : instance.onClose(arena);
    }

    public static void resetArena(IArena arena) {
        if (instance != null) instance.votes.remove(key(arena));
    }

    public void clear() {
        votes.clear();
    }

    private static String key(IArena arena) {
        return arena.getArenaName().toLowerCase(Locale.ROOT);
    }

    public ArenaGroup votingGroup(IArena arena) {
        ArenaGroupManager groups = ArenaGroupManager.get();
        if (groups == null) return null;
        ArenaGroup group = groups.groupOf(arena);
        if (group == null) return null;
        if (group.getArenas().size() < 2 && !NetworkManager.isGame()) return null;
        if (arena.getGamerules() != null && Boolean.FALSE.equals(arena.getGamerules().MapVote)) return null;
        return group;
    }

    public MapVote vote(IArena ended) {
        return votes.computeIfAbsent(key(ended), k -> new MapVote());
    }

    public MapVote find(IArena ended) {
        return votes.get(key(ended));
    }

    public boolean isOpen(IArena ended) {
        MapVote v = votes.get(key(ended));
        return v != null && !v.isClosed() && ended.status() == GameStatus.ending;
    }

    public List<IArena> hosts(ArenaGroup group) {
        List<IArena> hosts = new ArrayList<>();
        for (String name : SafeRead.copy(votes.keySet())) {
            IArena host = ArenaRegistry.find(name);
            if (host != null && isOpen(host) && votingGroup(host) == group) hosts.add(host);
        }
        return hosts;
    }

    public List<IArena> options(IArena ended) {
        ArenaGroup group = votingGroup(ended);
        List<IArena> options = new ArrayList<>();
        if (group == null) return options;
        int moving = voters(ended).size();
        for (IArena a : ArenaGroupManager.arenas(group)) {
            if (a == ended || !a.isEnabled()) continue;
            if (a.status() != GameStatus.waiting && a.status() != GameStatus.starting) continue;
            if (ArenaJoinService.freeSlots(a) < moving) continue;
            options.add(a);
        }
        return options;
    }

    public List<VoteOption> allOptions(IArena ended) {
        List<VoteOption> all = new ArrayList<>();
        for (IArena a : options(ended)) all.add(VoteOption.local(a));
        ArenaGroup group = votingGroup(ended);
        NetworkManager network = NetworkManager.get();
        if (group == null || network == null || !NetworkManager.isGame()) return all;
        int moving = Math.max(1, voters(ended).size());
        for (RemoteArena r : network.getRemoteArenas().all()) {
            if (r.getServer().equalsIgnoreCase(network.getServerId())) continue;
            if (r.getGroup().isEmpty() || !r.getGroup().get().equalsIgnoreCase(group.getName())) continue;
            if (!r.info().isJoinable() || r.getFreeSlots() < moving) continue;
            all.add(VoteOption.remote(r));
        }
        return all;
    }

    private VoteOption optionFor(IArena ended, String key) {
        for (VoteOption o : allOptions(ended)) {
            if (o.matches(key)) return o;
        }
        return null;
    }

    private static List<Player> voters(IArena arena) {
        List<Player> result = new ArrayList<>();
        for (Player p : arena.getSpectators()) {
            if (p == null || !p.isOnline() || result.contains(p)) continue;
            if (arena.getArenaWorld() != null && p.getWorld() != arena.getArenaWorld()) continue;
            result.add(p);
        }
        return result;
    }

    private static List<String> names(List<IArena> arenas) {
        List<String> names = new ArrayList<>();
        for (IArena a : arenas) names.add(a.getArenaName());
        return names;
    }

    private void onGameEnded(IArena arena) {
        votes.remove(key(arena));
        if (votingGroup(arena) == null) return;
        vote(arena).setClosesAt(System.currentTimeMillis() + (Properties.AfterGameWatchTime == null ? 0 : Properties.AfterGameWatchTime) * 1000L);
        for (Player p : voters(arena)) giveItem(p);
        arena.broadcast(Msg.MAP_VOTE_OPEN);
    }

    private void onLeave(IArena arena, Player player) {
        MapVote v = votes.get(key(arena));
        if (v == null) return;
        v.removeVoter(player.getUniqueId());
        refreshMenus(arena);
    }

    private Runnable onClose(IArena ended) {
        MapVote v = votes.remove(key(ended));
        ArenaGroup group = votingGroup(ended);
        if (v == null || v.isClosed() || group == null) return null;
        v.close();
        List<Player> movers = voters(ended);
        for (Player p : movers) {
            removeItem(p);
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof MapVoteGUI) p.closeInventory();
        }
        List<String> keys = new ArrayList<>();
        for (VoteOption o : allOptions(ended)) keys.add(o.key());
        String winnerKey = v.winner(keys, random);
        VoteOption winner = winnerKey == null ? null : optionFor(ended, winnerKey);
        if (winner == null || movers.isEmpty()) {
            ended.broadcast(Msg.MAP_VOTE_NO_ARENA);
            return null;
        }
        ApiEvents.mapChosen(ended, group, winner);
        ended.broadcast(Msg.MAP_VOTE_CHOSEN, viewer -> RenderContext.of(viewer).withText("arena", winner.isRemote() ? winner.arenaName() + " (" + winner.server() + ")" : winner.arenaName()));
        if (winner.isRemote()) {

            return () -> moveAllRemote(movers, winner);
        }
        IArena target = winner.localArena();
        return () -> moveAll(movers, target);
    }

    private static void moveAllRemote(List<Player> movers, VoteOption winner) {
        NetworkManager network = NetworkManager.get();
        if (network == null) return;
        PartyManager pm = NewBedwars.plugin.getPartyManager();
        Set<UUID> handled = new HashSet<>();
        for (Player p : movers) {
            if (!p.isOnline() || !handled.add(p.getUniqueId())) continue;
            List<Player> together = new ArrayList<>(List.of(p));
            Party party = pm == null ? null : PartyLookup.of(p);
            if (party != null) {
                for (Player other : movers) {
                    if (other != p && other.isOnline() && party.contains(other.getUniqueId()) && handled.add(other.getUniqueId())) {
                        together.add(other);
                    }
                }
            }
            network.moveTo(together, winner.server(), winner.arenaName());
        }
    }

    private static void moveAll(List<Player> movers, IArena target) {
        Messages msg = NewBedwars.plugin.getMessages();
        PartyManager pm = NewBedwars.plugin.getPartyManager();
        Set<UUID> handled = new HashSet<>();
        for (Player p : movers) {
            if (!p.isOnline() || !handled.add(p.getUniqueId())) continue;
            Party party = pm == null ? null : PartyLookup.of(p);
            if (party != null && Boolean.TRUE.equals(target.getGamerules().AllowParties)) {
                List<Player> together = new ArrayList<>();
                for (Player other : movers) {
                    if (other.isOnline() && (other == p || party.contains(other.getUniqueId()))) {
                        together.add(other);
                        handled.add(other.getUniqueId());
                    }
                }
                if (!target.joinParty(together)) together.forEach(o -> msg.send(o, Msg.MAP_VOTE_NO_ROOM));
                continue;
            }
            if (!target.join(p)) msg.send(p, Msg.MAP_VOTE_NO_ROOM);
        }
    }

    public void castVote(Player player, IArena ended, IArena choice) {
        castVote(player, ended, VoteOption.local(choice));
    }

    public void castVote(Player player, IArena ended, VoteOption choice) {
        Messages msg = NewBedwars.plugin.getMessages();
        MapVote v = votes.get(key(ended));
        if (v == null || !isOpen(ended)) {
            msg.send(player, Msg.MAP_VOTE_CLOSED);
            return;
        }
        VoteOption current = optionFor(ended, choice.key());
        if (current == null) {
            msg.send(player, Msg.MAP_VOTE_UNAVAILABLE);
            return;
        }
        if (current.key().equalsIgnoreCase(v.voteOf(player.getUniqueId()))) return;
        int weight = ApiEvents.mapVote(ended, player, current);
        if (weight <= 0) return;
        v.vote(player.getUniqueId(), current.key(), weight);
        int count = v.votes(current.key());
        ended.broadcast(Msg.MAP_VOTED, viewer -> RenderContext.about(viewer, player).withText("player", player.getName()).withText("arena", current.arenaName()).withText("votes", String.valueOf(count)));
        refreshMenus(ended);
    }

    private void refreshMenus(IArena ended) {
        for (Player p : voters(ended)) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof MapVoteGUI gui) gui.render();
        }
    }

    private static Material itemMaterial() {
        Material m = Material.matchMaterial(Properties.MapVoteItemMaterial);
        return m == null || m.isAir() ? Material.PAPER : m;
    }

    private static void giveItem(Player p) {
        ItemStack item = new ItemStack(itemMaterial());
        ItemMeta meta = item.getItemMeta();
        meta.displayName(GuiText.key(p, Msg.MAP_VOTE_ITEM_NAME));
        meta.lore(GuiText.loreFromKey(p, Msg.MAP_VOTE_ITEM_LORE));
        item.setItemMeta(meta);
        p.getInventory().setItem(itemSlot(), item);
    }

    static int itemSlot() {
        int slot = Properties.MapVoteItemSlot == null ? 2 : Properties.MapVoteItemSlot;
        return slot < 0 || slot > 8 || slot == 0 || slot == 4 || slot == 8 ? 2 : slot;
    }

    private static void removeItem(Player p) {
        Material m = itemMaterial();
        for (int i = 0; i < 9; i++) {
            ItemStack item = p.getInventory().getItem(i);
            if (item != null && item.getType() == m) p.getInventory().setItem(i, null);
        }
    }

    @EventHandler
    public void onUseItem(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player p = e.getPlayer();
        IArena arena = ArenaRegistry.byWorld(p.getWorld());
        if (arena == null || !arena.getSpectators().contains(p) || !isOpen(arena)) return;
        if (p.getInventory().getItemInMainHand().getType() != itemMaterial()) return;
        e.setCancelled(true);
        p.openInventory(new MapVoteGUI(this, p, arena).getInventory());
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof MapVoteGUI gui)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || e.getClickedInventory() != e.getView().getTopInventory()) return;
        VoteOption choice = gui.optionAt(e.getRawSlot());
        if (choice != null) castVote(p, gui.getHost(), choice);
    }

    @EventHandler
    public void onMenuDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof MapVoteGUI) e.setCancelled(true);
    }
}
