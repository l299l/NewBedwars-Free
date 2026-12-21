package com.l299l.newbedwars.api.view;

import com.l299l.newbedwars.api.edit.TeamEditor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * A team of an arena. Like {@link ArenaView} it is a live proxy that you compare with {@link #equals(Object)}
 * (same arena name and same {@link #getName() team name}), never with {@code ==}, and every method that only reads
 * is safe from any thread (the result may be momentarily stale).
 */
public interface TeamView {
    /**
     * Whether the team still exists in the arena NewBedwars has loaded: {@code false} after the team or its arena
     * was deleted, unloaded, or replaced by {@code /bw reload}. See {@link ArenaView}.
     *
     * @since 3.0.0
     */
    boolean isValid();

    /**
     * The team's own (island) generator; empty when none is set up. Its {@link GeneratorView#getTeam()} is this
     * team.
     *
     * @since 3.0.0
     */
    @NotNull Optional<GeneratorView> getGenerator();

    /** The name the team was created with. It identifies the team (arena file, commands, upgrades) and never changes. */
    @NotNull String getName();

    /**
     * The name players see in chat, titles, the scoreboard, NPC names and the {@code %newbedwars_team%}
     * placeholder: the {@link TeamEditor#setDisplayName display name}, or {@link #getName()} when none is set.
     *
     * @since 2.8-beta
     */
    default @NotNull String getDisplayName() {
        return getName();
    }

    /**
     * The color players see for the team (from {@code teams.yml}, which can override the vanilla color with any
     * hex color). For a team with a gradient name this is its base color.
     *
     * @since 2.9-beta
     */
    @NotNull TextColor getTextColor();

    /**
     * The id of the team color the team was created with: the name of a vanilla color such as {@code RED} or
     * {@code LIGHT_PURPLE}. It can be passed to {@link com.l299l.newbedwars.api.edit.TeamEditor#setColorId}.
     *
     * @since 2.9-beta
     */
    @NotNull String getColorId();

    /**
     * {@link #getDisplayName()} styled like in chat: with the team color, or the gradient of {@code teams.yml}.
     *
     * @since 2.9-beta
     */
    @NotNull Component getDisplayNameComponent();

    /**
     * The short name used for {@code {teamShort}}: {@code ShortName} of {@code teams.yml}, or the first letter of
     * the display name.
     *
     * @since 2.9-beta
     */
    @NotNull String getShortName();

    /**
     * Players in the team, including ones waiting to respawn. A player leaves the team after a final kill or
     * when they leave the game.
     */
    @NotNull List<Player> getPlayers();

    /** Whether the team still has players. A team that lost its bed stays alive until its last player is out. */
    boolean isAlive();

    boolean isBedDestroyed();

    /** {@code null} while the spawn isn't set. */
    @Nullable Location getSpawn();

    /**
     * Where the bed was set (usually its head block), or {@code null} while the bed isn't set.
     *
     * @since 2.7-beta
     */
    @Nullable Location getBed();

    /**
     * The armor trim the team's armor gets in a game: the one set with
     * {@link com.l299l.newbedwars.api.game.GameControl#setArmorTrim} while it lasts, otherwise the {@code Trim} of
     * the team's color in {@code teams.yml}. Empty when the team gets no trim.
     *
     * @since 2.9-beta
     */
    @NotNull Optional<ArmorTrim> getArmorTrim();

    /** The bought level of an upgrade or trap, 0 when it isn't bought or doesn't exist. */
    int getUpgradeLevel(@NotNull String upgradeName);

    /** Data {@code owner} keeps on this team, saved with the arena file. */
    @NotNull ExtraData getExtra(@NotNull Plugin owner);

    /**
     * The team's base area (set with {@code /bw setTeamBasePos1} and {@code setTeamBasePos2} in setup; where traps and base upgrades work), empty while it isn't set.
     *
     * @since 3.0.0
     */
    @NotNull Optional<Region> getBase();

    /**
     * The area around the team's island where nobody can place blocks, empty while it isn't set.
     *
     * @since 3.0.0
     */
    @NotNull Optional<Region> getBuildProtection();

    /**
     * Whether the location is inside {@link #getBase()}. False while no base is set.
     *
     * @since 3.0.0
     */
    boolean isInBase(@NotNull Location location);

    /**
     * Whether the location is inside {@link #getBuildProtection()}. False while no area is set.
     *
     * @since 3.0.0
     */
    boolean isInBuildProtection(@NotNull Location location);

    /**
     * Members that are playing right now: {@link #getPlayers()} without the ones who are dead and waiting to respawn
     * (they are spectators until the respawn).
     *
     * @return a copy
     * @since 3.0.0
     */
    @NotNull List<Player> getAlivePlayers();

    /**
     * Members that are out of the game: eliminated by a final kill or by an admin, or who left the running game for
     * good. A player who left and can still rejoin is not listed. Empty before the game starts and after it was
     * reset.
     *
     * @return a copy of their unique ids
     * @since 3.0.0
     */
    @NotNull List<UUID> getEliminatedPlayers();

    /**
     * The bought levels of the team's upgrades (not traps) by upgrade name, only upgrades with a level above 0.
     *
     * @return a copy; empty before the game starts
     * @since 3.0.0
     */
    @NotNull Map<String, Integer> getUpgradeLevels();

    /**
     * The traps bought and not yet triggered, one entry per queued trap (the upgrade name, repeated for a level above 1).
     *
     * @return a copy; empty before the game starts
     * @since 3.0.0
     */
    @NotNull List<String> getQueuedTraps();

    /**
     * Where the item shop NPC of the team stands, empty while it isn't set.
     *
     * @return a copy
     * @since 3.0.0
     */
    @NotNull Optional<Location> getShopLocation();

    /**
     * Where the upgrade NPC of the team stands, empty while it isn't set.
     *
     * @return a copy
     * @since 3.0.0
     */
    @NotNull Optional<Location> getUpgradesLocation();

    /**
     * The wool block of the team color.
     *
     * @since 3.0.0
     */
    @NotNull Material getWoolMaterial();

    /**
     * The bed item of the team color.
     *
     * @since 3.0.0
     */
    @NotNull Material getBedMaterial();

    /**
     * When the bed was destroyed, in epoch milliseconds ({@link System#currentTimeMillis()}), or {@code -1} while the
     * bed is intact or not set. Reset when a new game starts.
     *
     * @since 3.0.0
     */
    long getBedBrokenAt();
}
