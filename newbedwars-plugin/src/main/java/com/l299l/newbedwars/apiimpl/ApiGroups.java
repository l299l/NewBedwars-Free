package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.api.group.GroupResult;
import com.l299l.newbedwars.arena.group.ArenaGroup;
import com.l299l.newbedwars.arena.group.ArenaGroupManager;
import com.l299l.newbedwars.arena.group.GroupActions;
import com.l299l.newbedwars.network.NetworkManager;
import org.bukkit.Material;

import java.util.function.BiFunction;

public final class ApiGroups {
    private ApiGroups() {}

    private static ArenaGroupManager manager() {
        ArenaGroupManager groups = ArenaGroupManager.get();
        return groups == null || groups.isNetworkManaged() || NetworkManager.isGame() ? null : groups;
    }

    private static GroupResult onGroup(String name, BiFunction<ArenaGroupManager, ArenaGroup, GroupResult> action) {
        ArenaGroupManager groups = manager();
        if (groups == null) return GroupResult.UNAVAILABLE;
        ArenaGroup group = name == null ? null : groups.group(name);
        return group == null ? GroupResult.NOT_FOUND : action.apply(groups, group);
    }

    public static GroupResult create(String name, Material item) {
        ArenaGroupManager groups = manager();
        if (groups == null) return GroupResult.UNAVAILABLE;
        if (name == null || name.isBlank() || name.chars().anyMatch(Character::isWhitespace)) return GroupResult.INVALID_NAME;
        if (GroupActions.isArenaName(name)) return GroupResult.NAME_IS_ARENA;
        if (item != null && (item.isAir() || !item.isItem())) return GroupResult.INVALID_ITEM;
        return groups.create(name, item == null ? ArenaGroup.DEFAULT_ITEM : item.name()) ? GroupResult.SUCCESS : GroupResult.EXISTS;
    }

    public static GroupResult delete(String name) {
        return onGroup(name, (groups, group) -> {
            groups.delete(group.getName());
            return GroupResult.SUCCESS;
        });
    }

    public static GroupResult addArena(String name, String arena) {
        return onGroup(name, (groups, group) -> arena == null
                ? GroupResult.ARENA_NOT_FOUND
                : GroupActions.add(groups, group, arena).result());
    }

    public static GroupResult removeArena(String name, String arena) {
        return onGroup(name, (groups, group) -> {
            if (arena == null || !group.remove(arena)) return GroupResult.NOT_IN_GROUP;
            groups.changed();
            return GroupResult.SUCCESS;
        });
    }
}
