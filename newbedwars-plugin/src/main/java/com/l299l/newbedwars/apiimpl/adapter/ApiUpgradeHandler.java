package com.l299l.newbedwars.apiimpl.adapter;

import com.l299l.newbedwars.apiimpl.view.ApiArena;
import com.l299l.newbedwars.apiimpl.view.ApiTeam;
import com.l299l.newbedwars.api.registry.UpgradeDefinition;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.shops.UpgradeHandler;
import com.l299l.newbedwars.arena.team.Team;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public final class ApiUpgradeHandler implements UpgradeHandler {
    private final Plugin owner;
    private final UpgradeDefinition definition;

    public ApiUpgradeHandler(Plugin owner, UpgradeDefinition definition) {
        this.owner = owner;
        this.definition = definition;
    }

    @Override
    public void apply(Player player, Team team, int level) {
        if (definition.getEffect() == null) return;
        AddonGuard.run(owner, "upgrade effect " + definition.getName(),
                () -> definition.getEffect().apply(player, new ApiTeam(team), level));
    }

    @Override
    public boolean reapplyOnRespawn() {
        return definition.isReapplyOnRespawn();
    }

    @Override
    public boolean isTrap() {
        return definition.getTrap() != null;
    }

    @Override
    public void trigger(Player enemy, Team team, IArena arena) {
        if (definition.getTrap() == null) return;
        AddonGuard.run(owner, "trap " + definition.getName(),
                () -> definition.getTrap().trigger(enemy, new ApiTeam(team), new ApiArena(arena)));
    }
}
