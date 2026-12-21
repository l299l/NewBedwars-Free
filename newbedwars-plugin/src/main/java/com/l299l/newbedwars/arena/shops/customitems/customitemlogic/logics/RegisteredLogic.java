package com.l299l.newbedwars.arena.shops.customitems.customitemlogic.logics;

import com.l299l.newbedwars.api.registry.ItemUseContext;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.shops.customitems.customitemlogic.CustomLogic;
import com.l299l.newbedwars.arena.shops.customitems.customitemlogic.CustomLogicRegistry;
import com.l299l.newbedwars.arena.shops.customitems.customitemlogic.LogicType;
import org.bukkit.entity.Player;

public class RegisteredLogic implements CustomLogic {
    private final String key;

    public RegisteredLogic(String key) {
        this.key = CustomLogicRegistry.normalize(key);
    }

    @Override
    public boolean perform(Player player, IArena arena) {
        CustomLogic logic = CustomLogicRegistry.create(key);
        return logic != null && logic.perform(player, arena);
    }

    @Override
    public boolean perform(Player player, IArena arena, String itemName) {
        CustomLogic logic = CustomLogicRegistry.create(key);
        return logic != null && logic.perform(player, arena, itemName);
    }

    @Override
    public boolean perform(Player player, IArena arena, ItemUseContext context) {
        CustomLogic logic = CustomLogicRegistry.create(key);
        return logic != null && logic.perform(player, arena, context);
    }

    @Override
    public LogicType getType() {
        return LogicType.NONE;
    }

    @Override
    public String getKey() {
        return key;
    }
}
