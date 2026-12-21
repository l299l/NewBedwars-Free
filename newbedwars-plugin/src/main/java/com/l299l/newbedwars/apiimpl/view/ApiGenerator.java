package com.l299l.newbedwars.apiimpl.view;

import com.l299l.newbedwars.api.view.GeneratorKind;
import com.l299l.newbedwars.api.view.GeneratorView;
import com.l299l.newbedwars.arena.generators.CustomGenerator;
import com.l299l.newbedwars.arena.generators.Generator;
import com.l299l.newbedwars.api.view.TeamView;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.utils.SafeRead;
import org.bukkit.Location;
import org.bukkit.Material;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class ApiGenerator implements GeneratorView {
    private final Generator generator;

    public ApiGenerator(Generator generator) {
        this.generator = generator;
    }

    @Override
    public GeneratorKind getKind() {
        return switch (generator.getType()) {
            case DIAMOND -> GeneratorKind.DIAMOND;
            case EMERALD -> GeneratorKind.EMERALD;
            case OTHER -> GeneratorKind.CUSTOM;
            default -> GeneratorKind.BASIC;
        };
    }

    @Override
    public String getCustomId() {
        return generator instanceof CustomGenerator custom ? custom.getId() : null;
    }

    @Override
    public Location getLocation() {
        return generator.getLocation().clone();
    }

    @Override
    public int getLevel() {
        return generator.getLevel();
    }

    @Override
    public Optional<TeamView> getTeam() {
        Location at = generator.getLocation();
        IArena arena = at == null ? null : ArenaRegistry.byWorld(at.getWorld());
        if (arena == null) return Optional.empty();
        for (Team team : SafeRead.copy(arena.getTeams().values())) {
            if (team.getGenerator() == generator) return Optional.of(new ApiTeam(team));
        }
        return Optional.empty();
    }

    @Override
    public Map<Material, Integer> getMaxAmounts() {
        return new LinkedHashMap<>(generator.maxAmounts());
    }

    @Override
    public double getSpawnDelay() {
        return generator.spawnDelaySeconds();
    }

    @Override
    public int getDroppedItems() {
        return generator.droppedItems();
    }
}
