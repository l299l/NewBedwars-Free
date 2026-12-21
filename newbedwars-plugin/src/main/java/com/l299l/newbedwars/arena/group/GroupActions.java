package com.l299l.newbedwars.arena.group;

import com.l299l.newbedwars.api.group.GroupResult;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.common.protocol.payload.NetworkGroups;
import com.l299l.newbedwars.network.NetworkManager;
import com.l299l.newbedwars.network.RemoteArena;
import com.l299l.newbedwars.network.RemoteArenaRegistry;

import java.util.List;

public final class GroupActions {
    public record Added(GroupResult result, String entry, ArenaGroup other, String reason) {
        private static Added of(GroupResult result, String entry) {
            return new Added(result, entry, null, null);
        }
    }

    private GroupActions() {}

    public static RemoteArenaRegistry remote() {
        NetworkManager network = NetworkManager.get();
        return network != null && NetworkManager.isLobby() ? network.getRemoteArenas() : null;
    }

    public static boolean isArenaName(String name) {
        RemoteArenaRegistry remote = remote();
        return ArenaRegistry.contains(name) || ArenaRegistry.find(name) != null || (remote != null && remote.byName(name) != null);
    }

    public static ArenaGroup groupWith(ArenaGroupManager groups, String entry) {
        for (ArenaGroup g : groups.getGroups()) {
            for (String other : g.getArenas()) {
                if (NetworkGroups.overlaps(entry, other)) return g;
            }
        }
        return null;
    }

    public static Added add(ArenaGroupManager groups, ArenaGroup group, String name) {
        RemoteArenaRegistry remote = remote();
        if (remote != null) return addNetwork(groups, group, name, remote);
        IArena arena = ArenaRegistry.find(name);
        if (arena == null) return Added.of(GroupResult.ARENA_NOT_FOUND, name);
        String entry = arena.getArenaName();
        ArenaGroup current = groups.groupOf(arena);
        if (current == group) return Added.of(GroupResult.ALREADY_IN_GROUP, entry);
        if (current != null) return new Added(GroupResult.IN_OTHER_GROUP, entry, current, null);
        String reason = group.incompatibility(arena, ArenaRegistry::find);
        if (reason != null) return new Added(GroupResult.INCOMPATIBLE, entry, null, reason);
        group.add(entry);
        groups.changed();
        return Added.of(GroupResult.SUCCESS, entry);
    }

    private static Added addNetwork(ArenaGroupManager groups, ArenaGroup group, String name, RemoteArenaRegistry remote) {
        List<RemoteArena> found = remote.resolveEntry(name);
        if (found.isEmpty()) return Added.of(GroupResult.ARENA_NOT_FOUND, name);
        RemoteArena first = found.get(0);
        String entry = NetworkGroups.serverOf(name) == null ? first.getName() : first.getServer() + ":" + first.getName();
        ArenaGroup current = groupWith(groups, entry);
        if (current == group) return Added.of(GroupResult.ALREADY_IN_GROUP, entry);
        if (current != null) return new Added(GroupResult.IN_OTHER_GROUP, entry, current, null);
        String reason = group.incompatibility(remote.members(entry), remote::members);
        if (reason != null) return new Added(GroupResult.INCOMPATIBLE, entry, null, reason);
        group.add(entry);
        groups.changed();
        return Added.of(GroupResult.SUCCESS, entry);
    }
}
