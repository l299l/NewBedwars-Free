package com.l299l.newbedwars.arena.generators;

import org.bukkit.Location;
import org.bukkit.Material;

import java.util.Map;

public interface Generator {
    void start();
    void stop();
    GeneratorType getType();
    Location getLocation();
    boolean upgrade();
    boolean upgrade(Integer level);

    default int getLevel() {
        return 0;
    }

    default Map<Material, Integer> maxAmounts() {
        return Map.of();
    }

    default double spawnDelaySeconds() {
        return 0;
    }

    default int droppedItems() {
        return 0;
    }
}
