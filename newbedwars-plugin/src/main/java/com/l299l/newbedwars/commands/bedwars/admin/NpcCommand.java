package com.l299l.newbedwars.commands.bedwars.admin;

import com.l299l.newbedwars.arena.group.ArenaGroup;
import com.l299l.newbedwars.arena.group.ArenaGroupManager;
import com.l299l.newbedwars.network.NetworkManager;
import com.l299l.newbedwars.network.RemoteArena;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.version.VersionCompat;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import com.l299l.newbedwars.npc.CitizensBridge;
import com.l299l.newbedwars.npc.JoinNpc;
import com.l299l.newbedwars.npc.JoinNpcAction;
import com.l299l.newbedwars.npc.JoinNpcManager;
import com.l299l.newbedwars.npc.fallback.FallbackNpc;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

public class NpcCommand extends BwCommand {
    private static final List<String> SUBCOMMANDS = List.of("set", "clear", "info", "list", "create", "remove");

    @Override
    public String getName() {
        return "npc";
    }

    @Override
    public String getSyntax() {
        return "/bw npc <set|clear|info|list|create|remove> ...";
    }




    @Override
    public void perform(Player p, String[] args, IArena arena) {
        if (!p.hasPermission("newbedwars.bw.npc") && !p.isOp()) {
            msg.send(p, Msg.NO_PERMISSIONS);
            return;
        }
        JoinNpcManager manager = NewBedwars.plugin.getJoinNpcManager();
        if (args.length < 2) {
            msg.send(p, Msg.NPC_USAGE);
            return;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "set" -> set(p, args, manager);
            case "clear" -> clear(p, manager);
            case "info" -> info(p, args, manager);
            case "list" -> list(p, manager);
            case "create" -> create(p, args, manager);
            case "remove" -> remove(p, args, manager);
            default -> msg.send(p, Msg.NPC_USAGE);
        }
    }

    private void set(Player p, String[] args, JoinNpcManager manager) {
        CitizensBridge citizens = requireCitizens(p, manager);
        if (citizens == null) return;
        if (args.length < 3) {
            msg.send(p, Msg.NPC_USAGE);
            return;
        }
        JoinNpcAction action = parseAction(p, args[2], args.length > 3 ? args[3] : null);
        if (action == null) return;
        String name = citizens.selectedName(p);
        if (name == null || !citizens.attach(p, action)) {
            msg.send(p, Msg.NPC_NONE_SELECTED);
            return;
        }
        msg.send(p, Msg.NPC_SET, replace(p, name, action));
    }

    private void clear(Player p, JoinNpcManager manager) {
        CitizensBridge citizens = requireCitizens(p, manager);
        if (citizens == null) return;
        String name = citizens.selectedName(p);
        if (name == null) {
            msg.send(p, Msg.NPC_NONE_SELECTED);
            return;
        }
        if (!citizens.detach(p)) {
            msg.send(p, Msg.NPC_NOT_ATTACHED);
            return;
        }
        msg.send(p, Msg.NPC_CLEARED, replace(p, name, null));
    }

    private void info(Player p, String[] args, JoinNpcManager manager) {
        if (args.length > 2) {
            FallbackNpc npc = fallback(p, args[2], manager);
            if (npc == null) return;
            JoinNpcAction action = npc.joinAction();
            msg.send(p, Msg.NPC_INFO, replace(p, "#" + npc.id + " " + npc.entityType, action));
            return;
        }
        CitizensBridge citizens = requireCitizens(p, manager);
        if (citizens == null) return;
        String name = citizens.selectedName(p);
        if (name == null) {
            msg.send(p, Msg.NPC_NONE_SELECTED);
            return;
        }
        JoinNpc npc = citizens.selected(p);
        if (npc == null) {
            msg.send(p, Msg.NPC_NOT_ATTACHED);
            return;
        }
        msg.send(p, Msg.NPC_INFO, replace(p, name, npc.action()));
    }

    private void list(Player p, JoinNpcManager manager) {
        List<JoinNpc> npcs = manager.allNpcs();
        if (npcs.isEmpty()) {
            msg.send(p, Msg.NPC_LIST_EMPTY);
            return;
        }
        msg.send(p, Msg.NPC_LIST_HEADER, RenderContext.of(p).withText("count", String.valueOf(npcs.size())));
        for (JoinNpc npc : npcs) {
            Location loc = npc.location();
            RenderContext r = replace(p, npc.displayName(), npc.action())
                    .withText("location", loc == null ? "-" : loc.getWorld().getName() + " " + loc.getBlockX() + " " + loc.getBlockY() + " " + loc.getBlockZ());
            msg.send(p, Msg.NPC_LIST_ENTRY, r);
        }
    }

    private void create(Player p, String[] args, JoinNpcManager manager) {
        if (args.length < 4) {
            msg.send(p, Msg.NPC_USAGE);
            return;
        }
        EntityType type = VersionCompat.entityType(args[2]);
        if (!JoinNpcManager.isUsableEntityType(type)) {
            msg.send(p, Msg.NPC_INVALID_ENTITY);
            return;
        }
        if (ArenaRegistry.byWorld(p.getWorld()) != null) {
            msg.send(p, Msg.NPC_NOT_IN_ARENA_WORLD);
            return;
        }
        JoinNpcAction action = parseAction(p, args[3], args.length > 4 ? args[4] : null);
        if (action == null) return;
        FallbackNpc npc = manager.createFallback(p.getLocation(), type, action);
        RenderContext r = replace(p, "#" + npc.id + " " + npc.entityType, action).withText("id", String.valueOf(npc.id));
        msg.send(p, Msg.NPC_CREATED, r);
    }

    private void remove(Player p, String[] args, JoinNpcManager manager) {
        if (args.length < 3) {
            msg.send(p, Msg.NPC_USAGE);
            return;
        }
        FallbackNpc npc = fallback(p, args[2], manager);
        if (npc == null) return;
        manager.removeFallback(npc.id);
        msg.send(p, Msg.NPC_REMOVED, RenderContext.of(p).withText("id", String.valueOf(npc.id)));
    }

    private CitizensBridge requireCitizens(Player p, JoinNpcManager manager) {
        CitizensBridge citizens = manager.getCitizens();
        if (citizens == null) msg.send(p, Msg.NPC_CITIZENS_MISSING);
        return citizens;
    }

    private FallbackNpc fallback(Player p, String id, JoinNpcManager manager) {
        FallbackNpc npc = null;
        try {
            npc = manager.fallback(Integer.parseInt(id.replace("#", "")));
        } catch (NumberFormatException ignored) {
        }
        if (npc == null) msg.send(p, Msg.NPC_NOT_FOUND, RenderContext.of(p).withText("id", id));
        return npc;
    }

    private JoinNpcAction parseAction(Player p, String type, String target) {
        JoinNpcAction action;
        try {
            action = JoinNpcAction.parse(type, target);
        } catch (IllegalArgumentException e) {
            if ("target".equals(e.getMessage())) {
                msg.send(p, Msg.NPC_TARGET_REQUIRED, RenderContext.of(p).withText("action", type.toUpperCase(Locale.ROOT)));
            } else {
                msg.send(p, Msg.NPC_INVALID_ACTION);
            }
            return null;
        }
        if (action.getType() == JoinNpcAction.Type.ARENA && ArenaRegistry.find(action.getTarget()) == null) {
            msg.send(p, Msg.ARENA_NOT_EXISTS);
            return null;
        }
        return action;
    }

    private static RenderContext replace(Player p, String npc, JoinNpcAction action) {
        return RenderContext.of(p).withText("npc", npc).withText("action", action == null ? "-" : action.toString());
    }

    static List<String> networkArenaNames(NetworkManager network) {
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (RemoteArena a : network.getRemoteArenas().all()) {
            names.add(a.getName());
            names.add(a.getServer() + ":" + a.getName());
        }
        return new ArrayList<>(names);
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        if (args.length == 2) return new ArrayList<>(SUBCOMMANDS);
        String sub = args[1].toLowerCase(Locale.ROOT);
        int actionIndex = sub.equals("set") ? 2 : sub.equals("create") ? 3 : -1;
        if (sub.equals("create") && args.length == 3) {
            return Arrays.stream(EntityType.values()).filter(JoinNpcManager::isUsableEntityType)
                    .map(t -> t.name().toLowerCase(Locale.ROOT)).toList();
        }
        if (actionIndex > 0 && args.length == actionIndex + 1) {
            return Arrays.stream(JoinNpcAction.Type.values()).map(Enum::name).toList();
        }
        if (actionIndex > 0 && args.length == actionIndex + 2) {
            JoinNpcAction.Type type = JoinNpcAction.parseType(args[actionIndex]);
            if (type == null) return List.of();
            List<String> names = new ArrayList<>();
            if (type != JoinNpcAction.Type.ARENA) {
                ArenaGroupManager groups = ArenaGroupManager.get();
                if (groups != null) {
                    for (ArenaGroup g : groups.getGroups()) names.add(g.getName());
                }
            }
            if (type == JoinNpcAction.Type.ARENA) {
                for (IArena a : ArenaRegistry.all()) names.add(a.getArenaName());
                NetworkManager network = NetworkManager.get();
                if (network != null && NetworkManager.isLobby()) {
                    names.addAll(networkArenaNames(network));
                }
            }
            return names;
        }
        if ((sub.equals("remove") || sub.equals("info")) && args.length == 3) {
            return NewBedwars.plugin.getJoinNpcManager().getFallbackNpcs().stream().map(n -> String.valueOf(n.id)).toList();
        }
        return null;
    }
}
