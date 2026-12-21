package com.l299l.newbedwars.api.view;

import org.bukkit.Location;
import org.jetbrains.annotations.NotNull;

/**
 * A box of blocks. {@code min} and {@code max} are the two corner locations, normalised so that every
 * coordinate of {@code min} is smaller than or equal to the one of {@code max}; both corners belong to the box.
 * Only the block coordinates (and the world) are used. Locations are copies.
 *
 * @param min the corner with the lowest coordinates
 * @param max the corner with the highest coordinates
 * @since 3.0.0
 */
public record Region(@NotNull Location min, @NotNull Location max) {
    public Region {
        Location low = min.clone();
        Location high = max.clone();
        low.setX(Math.min(min.getX(), max.getX()));
        low.setY(Math.min(min.getY(), max.getY()));
        low.setZ(Math.min(min.getZ(), max.getZ()));
        high.setX(Math.max(min.getX(), max.getX()));
        high.setY(Math.max(min.getY(), max.getY()));
        high.setZ(Math.max(min.getZ(), max.getZ()));
        min = low;
        max = high;
    }

    /**
     * Whether the block of {@code location} is inside this region and in the same world as it.
     * A location without a world is compared by its coordinates only.
     */
    public boolean contains(@NotNull Location location) {
        if (min.getWorld() != null && location.getWorld() != null && !min.getWorld().equals(location.getWorld())) {
            return false;
        }
        int x = location.getBlockX();
        int y = location.getBlockY();
        int z = location.getBlockZ();
        return x >= min.getBlockX() && x <= max.getBlockX()
                && y >= min.getBlockY() && y <= max.getBlockY()
                && z >= min.getBlockZ() && z <= max.getBlockZ();
    }

    @Override
    public @NotNull Location min() {
        return min.clone();
    }

    @Override
    public @NotNull Location max() {
        return max.clone();
    }
}
