package com.l299l.newbedwars.placeholder;

import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.group.ArenaGroup;
import com.l299l.newbedwars.arena.group.ArenaGroupManager;
import com.l299l.newbedwars.arena.join.ArenaJoinService;
import com.l299l.newbedwars.common.protocol.payload.ArenaInfo;
import com.l299l.newbedwars.common.protocol.payload.TargetKind;
import com.l299l.newbedwars.network.NetworkManager;
import com.l299l.newbedwars.network.RemoteArena;
import com.l299l.newbedwars.network.RemoteArenaRegistry;

import java.util.List;
import java.util.Map;

public final class GroupPlaceholders {
    private static final String[] FIELDS = {
            "_arenas_playing", "_arenas_waiting", "_arenas_free", "_max_players", "_best_arena", "_players", "_playing", "_waiting", "_arenas"
    };

    private GroupPlaceholders() {}

    public static String resolve(String rest) {
        for (String field : FIELDS) {
            if (!rest.endsWith(field)) continue;
            String name = rest.substring(0, rest.length() - field.length());
            if (name.isEmpty()) return null;
            NetworkManager network = NetworkManager.get();
            if (network != null && NetworkManager.isLobby()) {
                return remoteValue(network.getRemoteArenas(), name, field);
            }
            ArenaGroup group = ArenaGroupManager.lookup(name);
            if (group == null) return "";
            return value(group, field);
        }
        return null;
    }

    public static String groupOf(IArena arena) {
        if (arena == null || ArenaGroupManager.get() == null) return "";
        ArenaGroup group = ArenaGroupManager.get().groupOf(arena);
        return group == null ? "" : group.getName();
    }

    private static String value(ArenaGroup group, String field) {
        List<IArena> arenas = ArenaGroupManager.arenas(group);
        int players = 0, playing = 0, waiting = 0, max = 0, free = 0, arenasPlaying = 0, arenasWaiting = 0;
        for (IArena a : arenas) {
            if (!a.isEnabled()) continue;
            int count = a.getActivePlayerCount();
            players += count;
            max += a.getMaxPlayers();
            GameStatus status = a.status();
            if (status == GameStatus.playing || status == GameStatus.ending) {
                playing += count;
                arenasPlaying++;
            } else if (status == GameStatus.waiting || status == GameStatus.starting) {
                waiting += count;
                arenasWaiting++;
                if (ArenaJoinService.freeSlots(a) > 0) free++;
            }
        }
        return switch (field) {
            case "_players" -> String.valueOf(players);
            case "_playing" -> String.valueOf(playing);
            case "_waiting" -> String.valueOf(waiting);
            case "_max_players" -> String.valueOf(max);
            case "_arenas" -> String.valueOf(arenas.size());
            case "_arenas_free" -> String.valueOf(free);
            case "_arenas_playing" -> String.valueOf(arenasPlaying);
            case "_arenas_waiting" -> String.valueOf(arenasWaiting);
            case "_best_arena" -> {
                IArena best = ArenaJoinService.findBest(arenas, a -> true, 1);
                yield best == null ? "" : best.getArenaName();
            }
            default -> null;
        };
    }

    static String remoteValue(RemoteArenaRegistry registry, String name, String field) {
        List<RemoteArena> arenas =
                registry.matching(TargetKind.GROUP, name);
        if (arenas.isEmpty()) return "";
        Map<String, Integer> t = NetworkManager.totals(arenas);
        return switch (field) {
            case "_players" -> String.valueOf(t.get("players"));
            case "_playing" -> String.valueOf(t.get("playing"));
            case "_waiting" -> String.valueOf(t.get("waiting"));
            case "_max_players" -> String.valueOf(t.get("max"));
            case "_arenas" -> String.valueOf(arenas.size());
            case "_arenas_free" -> String.valueOf(t.get("free"));
            case "_arenas_playing" -> String.valueOf(countState(arenas, ArenaInfo.State.PLAYING, ArenaInfo.State.ENDING));
            case "_arenas_waiting" -> String.valueOf(countState(arenas, ArenaInfo.State.WAITING, ArenaInfo.State.STARTING));
            case "_best_arena" -> {
                RemoteArena best = RemoteArenaRegistry.best(arenas, 1);
                yield best == null ? "" : best.getName();
            }
            default -> null;
        };
    }

    private static int countState(List<RemoteArena> arenas, ArenaInfo.State first, ArenaInfo.State second) {
        int count = 0;
        for (RemoteArena a : arenas) {
            ArenaInfo.State state = a.info().state;
            if (state == first || state == second) count++;
        }
        return count;
    }
}
