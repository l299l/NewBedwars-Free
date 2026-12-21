package com.l299l.newbedwars.api.view;

import com.l299l.newbedwars.api.edit.TeamEditor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/** A team of an arena. */
public interface TeamView {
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
}
