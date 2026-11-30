package com.l299l.newbedwars.network;

import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.common.protocol.payload.ArenaInfo;
import com.l299l.newbedwars.config.Messages;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class NetworkArenaCommands {

    public static final List<String> ALLOWED = List.of("list", "info");

    private NetworkArenaCommands() {}

    public static void perform(Player p, String sub) {
        Messages msg = NewBedwars.plugin.getMessages();
        if ("list".equalsIgnoreCase(sub)) {
            list(p);
        } else if ("info".equalsIgnoreCase(sub)) {
            for (String line : msg.getMsg(p, Msg.NETWORK_ARENA_INFO).split("\n")) p.sendMessage(line);
        } else if (sub == null) {
            msg.send(p, Msg.NETWORK_ARENA_USAGE);
        } else {
            msg.send(p, Msg.NETWORK_ARENA_ON_GAME_SERVER, RenderContext.of(p).withText("sub", sub));
        }
    }

    private static void list(Player p) {
        Messages msg = NewBedwars.plugin.getMessages();
        NetworkManager network = NetworkManager.get();
        List<RemoteArena> arenas = network == null ? List.of() : network.getRemoteArenas().all();
        if (arenas.isEmpty()) {
            msg.send(p, Msg.NETWORK_ARENA_LIST_EMPTY);
            return;
        }
        Map<String, List<RemoteArena>> byServer = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (RemoteArena a : arenas) byServer.computeIfAbsent(a.getServer(), k -> new ArrayList<>()).add(a);
        msg.send(p, Msg.NETWORK_ARENA_LIST_HEADER, RenderContext.of(p).withText("arenas", String.valueOf(arenas.size())).withText("servers", String.valueOf(byServer.size())));
        for (Map.Entry<String, List<RemoteArena>> e : byServer.entrySet()) {
            msg.send(p, Msg.NETWORK_ARENA_LIST_SERVER, RenderContext.of(p).withText("server", e.getKey()));
            for (RemoteArena a : e.getValue()) {
                ArenaInfo i = a.info();
                msg.send(p, Msg.NETWORK_ARENA_LIST_ENTRY, RenderContext.of(p).withText("arena", a.getName()).withText("group", i.group == null ? "-" : i.group).withText("state", i.state == null ? "?" : i.state.name()).withText("players", String.valueOf(i.players)).withText("max", String.valueOf(i.maxPlayers)).withText("teams", i.teams + "x" + i.maxInTeam));
            }
        }
    }
}
