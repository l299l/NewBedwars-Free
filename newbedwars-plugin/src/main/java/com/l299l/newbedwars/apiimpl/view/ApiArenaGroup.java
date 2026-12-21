package com.l299l.newbedwars.apiimpl.view;

import com.l299l.newbedwars.api.view.MapVoteView;
import com.l299l.newbedwars.arena.group.MapVote;
import com.l299l.newbedwars.arena.group.MapVoteManager;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.api.view.ArenaGroupView;
import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.group.ArenaGroup;
import com.l299l.newbedwars.arena.join.ArenaJoinService;
import com.l299l.newbedwars.utils.SafeRead;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

public final class ApiArenaGroup implements ArenaGroupView {
    private final ArenaGroup group;

    public ApiArenaGroup(ArenaGroup group) {
        this.group = group;
    }

    @Override
    public String getName() {
        return group.getName();
    }

    @Override
    public List<String> getArenaNames() {
        return SafeRead.copy(group.getArenas());
    }

    @Override
    public List<ArenaView> getArenas() {
        List<ArenaView> result = new ArrayList<>();
        for (IArena a : SafeRead.retry(() -> group.resolve(ArenaRegistry::find), List.<IArena>of())) result.add(new ApiArena(a));
        return result;
    }

    @Override
    public Material getDisplayItem() {
        Material m = Material.matchMaterial(group.getDisplayItem());
        return m == null ? Material.PAPER : m;
    }

    @Override
    public List<String> getProblems() {
        return SafeRead.retry(() -> group.problems(ArenaRegistry::find), List.<String>of());
    }

    @Override
    public List<MapVoteView> getVotes() {
        MapVoteManager manager = MapVoteManager.get();
        if (manager == null) return List.of();
        List<MapVoteView> result = new ArrayList<>();
        for (IArena host : SafeRead.retry(() -> manager.hosts(group), List.<IArena>of())) {
            MapVote vote = SafeRead.retry(() -> manager.find(host), null);
            if (vote != null) result.add(new ApiMapVote(manager, host, vote));
        }
        return result;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ApiArenaGroup other && other.group == group;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(group);
    }
}
