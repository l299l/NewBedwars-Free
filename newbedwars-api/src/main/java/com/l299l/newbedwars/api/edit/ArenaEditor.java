package com.l299l.newbedwars.api.edit;

import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.ArenaState;
import com.l299l.newbedwars.api.view.GeneratorKind;
import com.l299l.newbedwars.api.view.Gamerule;
import org.bukkit.Location;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Changes an arena's setup: teams, spawns, beds, shops, upgrade NPCs and generators.
 * <p>
 * Only works while the arena is {@link ArenaState#WAITING}; otherwise every method throws
 * {@link IllegalStateException}. Invalid input throws {@link IllegalArgumentException}, for example a
 * location outside the arena's world. Changes are written to the arena file shortly after, or right away
 * with {@link #save()}. Every method must be called on the server main thread and throws
 * {@link IllegalStateException} otherwise.
 */
public interface ArenaEditor {
    /** @param minPlayers at least 1 */
    void setMinPlayers(int minPlayers);

    /** @param maxInTeam at least 1 */
    void setMaxInTeam(int maxInTeam);

    void setWaitingSpawn(@NotNull Location location);

    /**
     * Adds a team.
     *
     * @param colorId a vanilla color name such as {@code RED}, any capitalization
     * @throws IllegalArgumentException when the name is blank, the color is unknown or a team with that name exists
     * @since 2.9-beta
     */
    @NotNull TeamEditor createTeam(@NotNull String name, @NotNull String colorId);

    @NotNull Optional<TeamEditor> getTeam(@NotNull String name);

    /** Returns {@code false} when there is no such team. */
    boolean removeTeam(@NotNull String name);

    /**
     * Adds a diamond or emerald generator. Team generators are set with {@link TeamEditor#setGenerator}.
     *
     * @param kind {@link GeneratorKind#DIAMOND} or {@link GeneratorKind#EMERALD}
     */
    void addGenerator(@NotNull GeneratorKind kind, @NotNull Location location);

    /**
     * Removes a diamond or emerald generator.
     *
     * @param index position in {@link ArenaView#getGenerators()}
     * @return {@code false} for an invalid index
     */
    boolean removeGenerator(int index);

    /**
     * Sets the GUI the item shop opens.
     *
     * @throws IllegalArgumentException when there is no GUI with that id
     * @since 2.7-beta
     */
    void setShopGui(@NotNull String guiId);

    /**
     * Sets the tab list layout ({@code tablists.yml}) of the arena and refreshes the tab list of its players.
     *
     * @param layoutId a layout id (any capitalization), or {@code null} to use the server default
     * @throws IllegalArgumentException when there is no layout with that id
     * @since 2.8-beta
     */
    void setTablist(@Nullable String layoutId);

    /**
     * Sets the GUI the team upgrade shop opens.
     *
     * @throws IllegalArgumentException when there is no GUI with that id
     * @since 2.7-beta
     */
    void setUpgradeGui(@NotNull String guiId);

    /**
     * Sets a game rule, like {@code /bw arena gamerule}. Needs a waiting arena like every edit; the change is
     * written to the arena file shortly after.
     *
     * @since 3.0.0
     */
    void setGamerule(@NotNull Gamerule rule, boolean value);

    /**
     * Adds a {@link com.l299l.newbedwars.api.view.GeneratorKind#CUSTOM} generator, like
     * {@code /bw setGenerator OTHER <id>}.
     *
     * @param id an id from {@link ArenaView#getCustomGeneratorIds()} (case does not matter)
     * @throws IllegalArgumentException when the arena's generator file has no custom generator with that id
     * @since 2.8-beta
     */
    void addCustomGenerator(@NotNull String id, @NotNull Location location);

    /**
     * Sets the two corners of the waiting area, like {@code /bw setWaitingPos1} and {@code setWaitingPos2}.
     *
     * @throws IllegalArgumentException when a corner is not in the arena world
     * @since 3.0.0
     */
    void setWaitingRegion(@NotNull Location first, @NotNull Location second);

    /**
     * Sets the countdown before the game starts, like {@code /bw setWaitingTime}.
     *
     * @throws IllegalArgumentException when negative
     * @since 3.0.0
     */
    void setWaitingTime(int seconds);

    /**
     * Sets how long a player waits to respawn.
     *
     * @throws IllegalArgumentException when negative
     * @since 3.0.0
     */
    void setRespawnTime(int seconds);

    /**
     * Sets the height below which players in the void die at once, like {@code /bw setQuickVoidY}.
     *
     * @param y the height, or {@code null} to remove it
     * @since 3.0.0
     */
    void setQuickVoidY(@Nullable Integer y);

    /**
     * Sets the phase list of {@code config.yml}, like {@code /bw setGamePhases}.
     *
     * @param id a phase list id, any capitalization
     * @throws IllegalArgumentException when there is no phase list with that id
     * @since 3.0.0
     */
    void setGamePhases(@NotNull String id);

    /**
     * Sets the generator file, like {@code /bw setGeneratorLeveling}.
     *
     * @param id a generator config id (exact)
     * @throws IllegalArgumentException when there is no generator config with that id
     * @since 3.0.0
     */
    void setGeneratorConfig(@NotNull String id);

    /**
     * Chooses the sidebar scoreboard of {@code scoreboards.yml} the arena uses in one state.
     *
     * @param state {@code Waiting}, {@code InGame} or {@code Ending}, any capitalization
     * @param id    a scoreboard id (any capitalization), or {@code null} for the default
     * @throws IllegalArgumentException for an unknown state or scoreboard
     * @since 3.0.0
     */
    void setScoreboard(@NotNull String state, @Nullable String id);

    /**
     * Sets the arena's resource pack, like {@code /bw setResourcePack}.
     *
     * @param url  the download link, or {@code null} to remove the pack
     * @param hash the SHA-1 of the pack as 40 hex characters, or {@code null}
     * @throws IllegalArgumentException for a hash that is not 40 hex characters, or a hash without a link
     * @since 3.0.0
     */
    void setResourcePack(@Nullable String url, @Nullable String hash);

    /** Writes the arena file now. */
    void save();
}
