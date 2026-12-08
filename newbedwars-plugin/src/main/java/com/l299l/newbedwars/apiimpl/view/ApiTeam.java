package com.l299l.newbedwars.apiimpl.view;

import com.l299l.newbedwars.apiimpl.ApiPersistence;
import com.l299l.newbedwars.api.view.ExtraData;
import com.l299l.newbedwars.api.view.TeamView;
import com.l299l.newbedwars.arena.shops.Upgrade;
import com.l299l.newbedwars.arena.team.Team;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ApiTeam implements TeamView {
    private final Team team;

    public ApiTeam(Team team) {
        this.team = team;
    }

    @Override
    public String getName() {
        return team.getName();
    }

    @Override
    public String getDisplayName() {
        return team.getDisplayName();
    }

    @Override
    @Deprecated
    public ChatColor getColor() {
        return ChatColor.valueOf(team.getColor().name());
    }

    @Override
    public TextColor getTextColor() {
        return team.style().text();
    }

    @Override
    public String getColorId() {
        return team.getColor().name();
    }

    @Override
    public Component getDisplayNameComponent() {
        return team.coloredName();
    }

    @Override
    public String getShortName() {
        return team.style().shortOf(team.getDisplayName());
    }

    @Override
    public List<Player> getPlayers() {
        return new ArrayList<>(team.getPlayers());
    }

    @Override
    public boolean isAlive() {
        return team.isAlive();
    }

    @Override
    public boolean isBedDestroyed() {
        return team.isBedDestroyed();
    }

    @Override
    public Location getSpawn() {
        return team.getTeamSpawn();
    }

    @Override
    public Location getBed() {
        return team.getTeamBed() == null ? null : team.getTeamBed().getLocation();
    }

    @Override
    public int getUpgradeLevel(String upgradeName) {
        if (team.getTeamUpgrades() == null) return 0;
        try {
            return team.getTeamUpgrades().getUpgradeLevel(Upgrade.valueOf(upgradeName));
        } catch (IllegalArgumentException e) {
            return 0;
        }
    }

    @Override
    public Optional<ArmorTrim> getArmorTrim() {
        return Optional.ofNullable(team.getArmorTrim());
    }

    @Override
    public ExtraData getExtra(Plugin owner) {
        return new ApiExtra(team::getExtra, owner.getName(), () -> {
            if (team.getArena() != null) ApiPersistence.requestSave(team.getArena());
        });
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ApiTeam other && other.team == team;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(team);
    }
}
