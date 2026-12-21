package com.l299l.newbedwars.api.view;

import org.bukkit.Location;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Optional;

public interface GeneratorView {
    @NotNull GeneratorKind getKind();

    @NotNull Location getLocation();

    /**
     * The id of a {@link GeneratorKind#CUSTOM} generator in the {@code CustomGenerators} section of the
     * arena's generator file; null for the other kinds.
     *
     * @since 2.8-beta
     */
    @Nullable String getCustomId();

    /**
     * The generator's current level, starting at 1. {@code 0} for custom generators, which have no levels.
     *
     * @since 3.0.0
     */
    int getLevel();

    /**
     * The team this generator belongs to; empty for the map generators (diamond, emerald, custom).
     *
     * @since 3.0.0
     */
    @NotNull Optional<TeamView> getTeam();

    /**
     * The most one drop of each resource can contain at the current level, by material. A team generator
     * lists the resources it can spawn (a drop has a random amount from 1 to this number); the other kinds
     * drop exactly this amount. A copy; empty when the generator is not running at a level that drops anything.
     *
     * @since 3.0.0
     */
    @NotNull Map<Material, Integer> getMaxAmounts();

    /**
     * Seconds between two drops at the current level (whole seconds for the map generators).
     *
     * @since 3.0.0
     */
    double getSpawnDelay();

    /**
     * How many items this generator has dropped since the game started (the sum of the amounts; a drop an addon
     * cancelled or emptied in {@code GeneratorDropEvent} does not count, a replaced item counts with its new
     * amount). Reset when the arena resets.
     *
     * @since 3.0.0
     */
    int getDroppedItems();
}
