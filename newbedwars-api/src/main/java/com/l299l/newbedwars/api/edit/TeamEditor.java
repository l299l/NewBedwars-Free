package com.l299l.newbedwars.api.edit;

import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Changes one team of an arena. The rules of {@link ArenaEditor} apply, including the main thread rule. */
public interface TeamEditor {
    @NotNull String getName();

    /**
     * Sets the team color.
     *
     * @param colorId a vanilla color name such as {@code RED} or {@code LIGHT_PURPLE}, any capitalization
     * @throws IllegalArgumentException for an unknown color
     * @since 2.9-beta
     */
    void setColorId(@NotNull String colorId);

    /**
     * Sets the name players see for this team, e.g. {@code "Lime"} after {@link #setColorId} gave the team
     * {@code Red} a lime color. {@link #getName()} stays the same, so the team keeps its setup, upgrades and
     * commands. The display name is saved with the arena like the color; {@code null} or an empty text shows
     * {@link #getName()} again. Colour codes are not allowed: the team color is used.
     *
     * @param displayName 1 to 32 characters without {@code §} colour codes or line breaks, or null
     * @throws IllegalArgumentException for an invalid display name
     * @since 2.8-beta
     */
    void setDisplayName(@Nullable String displayName);

    void setSpawn(@NotNull Location location);

    /** @param location either half of a bed that is already placed there */
    void setBed(@NotNull Location location);

    void clearBed();

    /** @param npcType the shop NPC's entity type, must be a living entity */
    void setShop(@NotNull Location location, @NotNull EntityType npcType);

    void clearShop();

    /** @param npcType the upgrades NPC's entity type, must be a living entity */
    void setUpgrades(@NotNull Location location, @NotNull EntityType npcType);

    void clearUpgrades();

    /** Sets the team's iron and gold generator. */
    void setGenerator(@NotNull Location location);

    void clearGenerator();

    /**
     * Sets the two corners of the team's base, like {@code /bw setTeamBasePos1} and {@code setTeamBasePos2}.
     *
     * @throws IllegalArgumentException when a corner is not in the arena world
     * @since 3.0.0
     */
    void setBaseRegion(@NotNull Location first, @NotNull Location second);

    /**
     * Sets the two corners of the area where nobody can place blocks, like {@code /bw setTeamBuildProtAreaPos1} and
     * {@code setTeamBuildProtAreaPos2}.
     *
     * @throws IllegalArgumentException when a corner is not in the arena world
     * @since 3.0.0
     */
    void setBuildProtection(@NotNull Location first, @NotNull Location second);
}
