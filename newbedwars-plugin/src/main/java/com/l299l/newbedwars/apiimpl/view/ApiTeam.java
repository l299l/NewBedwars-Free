package com.l299l.newbedwars.apiimpl.view;

import com.l299l.newbedwars.apiimpl.ApiPersistence;
import com.l299l.newbedwars.api.view.ExtraData;
import com.l299l.newbedwars.api.view.GeneratorView;
import com.l299l.newbedwars.arena.generators.Generator;
import com.l299l.newbedwars.api.view.TeamView;
import com.l299l.newbedwars.api.view.Region;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.utils.SafeRead;
import com.l299l.newbedwars.utils.TeamColor;
import com.l299l.newbedwars.arena.shops.TeamUpgrades;
import com.l299l.newbedwars.arena.shops.Upgrade;
import com.l299l.newbedwars.arena.team.Team;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class ApiTeam implements TeamView {
    private final Team team;

    public ApiTeam(Team team) {
        this.team = team;
    }

    @Override
    public Optional<GeneratorView> getGenerator() {
        Generator generator = team.getGenerator();
        return generator == null ? Optional.empty() : Optional.of(new ApiGenerator(generator));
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
        return SafeRead.copy(team.getPlayers());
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
    public List<Player> getAlivePlayers() {
        IArena arena = team.getArena();
        List<Player> members = SafeRead.copy(team.getPlayers());
        if (arena == null) return members;
        List<Player> spectators = SafeRead.copy(arena.getSpectators());
        members.removeIf(spectators::contains);
        return members;
    }

    @Override
    public List<UUID> getEliminatedPlayers() {
        IArena arena = team.getArena();
        Collection<GamePlayer> finished = arena == null ? null : arena.getFinishedPlayers();
        if (finished == null) return List.of();
        List<UUID> result = new ArrayList<>();
        for (GamePlayer gamePlayer : SafeRead.copy(finished)) {
            if (gamePlayer.getTeam() == team) result.add(gamePlayer.getPlayer().getUniqueId());
        }
        return result;
    }

    @Override
    public Map<String, Integer> getUpgradeLevels() {
        TeamUpgrades upgrades = team.getTeamUpgrades();
        return upgrades == null ? Map.of() : SafeRead.retry(() -> upgrades.levelsSnapshot(false), Map.of());
    }

    @Override
    public List<String> getQueuedTraps() {
        TeamUpgrades upgrades = team.getTeamUpgrades();
        if (upgrades == null) return List.of();
        List<String> result = new ArrayList<>();
        SafeRead.retry(() -> upgrades.levelsSnapshot(true), Map.<String, Integer>of())
                .forEach((name, level) -> {
                    for (int i = 0; i < level; i++) result.add(name);
                });
        return result;
    }

    @Override
    public Optional<Location> getShopLocation() {
        return team.getTeamShop() == null || team.getTeamShop().getLocation() == null
                ? Optional.empty() : Optional.of(team.getTeamShop().getLocation().clone());
    }

    @Override
    public Optional<Location> getUpgradesLocation() {
        return team.getTeamUpgrades() == null || team.getTeamUpgrades().getLocation() == null
                ? Optional.empty() : Optional.of(team.getTeamUpgrades().getLocation().clone());
    }

    @Override
    public Material getWoolMaterial() {
        return TeamColor.wool(team.getColor());
    }

    @Override
    public Material getBedMaterial() {
        return TeamColor.block(team.getColor(), TeamColor.Kind.BED);
    }

    @Override
    public long getBedBrokenAt() {
        return team.getTeamBed() == null ? -1 : team.getTeamBed().getBrokenAt();
    }

    @Override
    public boolean isValid() {
        IArena arena = team.getArena();
        return arena != null && ArenaRegistry.byName(arena.getArenaName()) == arena && arena.getTeam(team.getName()) == team;
    }

    private static Optional<Region> region(Location first, Location second) {
        if (first == null || second == null) return Optional.empty();
        return Optional.of(new Region(first, second));
    }

    @Override
    public Optional<Region> getBase() {
        return region(team.getTeamBasePos1(), team.getTeamBasePos2());
    }

    @Override
    public Optional<Region> getBuildProtection() {
        return region(team.getTeamBuildProtAreaPos1(), team.getTeamBuildProtAreaPos2());
    }

    @Override
    public boolean isInBase(Location location) {
        return team.isInBase(location);
    }

    @Override
    public boolean isInBuildProtection(Location location) {
        return team.isInBuildProtArea(location);
    }

    private String arenaName() {
        return team.getArena() == null ? "" : team.getArena().getArenaName();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ApiTeam other && other.team.getName().equals(team.getName())
                && other.arenaName().equals(arenaName());
    }

    @Override
    public int hashCode() {
        return Objects.hash(arenaName(), team.getName());
    }

    @Override
    public String toString() {
        return "TeamView[" + arenaName() + "/" + team.getName() + "]";
    }
}
