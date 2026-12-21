package com.l299l.newbedwars.apiimpl.adapter;

import com.l299l.newbedwars.apiimpl.view.ApiArena;
import com.l299l.newbedwars.api.registry.ItemUseContext;
import com.l299l.newbedwars.api.registry.ShopLogic;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.shops.customitems.customitemlogic.CustomLogic;
import com.l299l.newbedwars.arena.shops.customitems.customitemlogic.LogicType;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public final class ApiShopLogic implements CustomLogic {
    private final Plugin owner;
    private final String key;
    private final ShopLogic logic;

    public ApiShopLogic(Plugin owner, String key, ShopLogic logic) {
        this.owner = owner;
        this.key = key;
        this.logic = logic;
    }

    @Override
    public boolean perform(Player player, IArena arena) {
        return AddonGuard.call(owner, "shop logic " + key, () -> logic.perform(player, new ApiArena(arena)), false);
    }

    @Override
    public boolean perform(Player player, IArena arena, String itemName) {
        return AddonGuard.call(owner, "shop logic " + key, () -> logic.perform(player, new ApiArena(arena), itemName), false);
    }

    @Override
    public boolean perform(Player player, IArena arena, ItemUseContext context) {
        return AddonGuard.call(owner, "shop logic " + key, () -> logic.perform(context), false);
    }

    @Override
    public LogicType getType() {
        return LogicType.NONE;
    }
}
