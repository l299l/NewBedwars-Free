package com.l299l.newbedwars.api.scoreboard;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The sidebar scoreboards of {@code scoreboards.yml}: which ones exist, which one a player sees, per-player
 * overrides and hiding. Get it with {@link com.l299l.newbedwars.api.NewBedwarsAPI#getScoreboards()}.
 * <p>
 * Per-player overrides belong to the plugin that set them: when several addons override the scoreboard of one
 * player, the one set last wins, {@code clear*} and {@link #show} only remove the override of the {@code owner}
 * they are called with (and do nothing for another owner), and everything an addon set is removed when it is
 * disabled ({@link com.l299l.newbedwars.api.NewBedwarsAPI#unregisterAll}). The sidebar is hidden while at least
 * one addon hides it.
 * <p>
 * Methods that change something must be called on the server main thread and throw {@link IllegalStateException}
 * otherwise. Methods that only read are safe from any thread and may return a momentarily stale value.
 *
 * @since 2.8-beta
 */
public interface ScoreboardService {
    /** Ids of the scoreboards in {@code scoreboards.yml}, sorted. */
    @NotNull List<String> getScoreboards();

    /** Whether the scoreboard exists and has {@code Enabled: true}. */
    boolean isEnabled(@NotNull String id);

    /**
     * The id of the scoreboard NewBedwars shows to the player right now, or {@code null} when there is none (the
     * player is not in an arena, the scoreboard is hidden or disabled).
     */
    @Nullable String getCurrentScoreboard(@NotNull Player player);

    /**
     * Makes the player see another scoreboard instead of the one the arena state would pick. It applies inside
     * arenas only, and is removed again when the player leaves the arena, quits, or
     * {@link #clearPlayerScoreboard(Plugin, Player)} is called. A scoreboard that has {@code Enabled: false} shows
     * nothing. It replaces an override another addon set for the player.
     *
     * @throws IllegalArgumentException for an id that is not in {@code scoreboards.yml}, or a {@code null} owner or player
     */
    void setPlayerScoreboard(@NotNull Plugin owner, @NotNull Player player, @NotNull String id);

    /**
     * Removes the scoreboard {@code owner} set with {@link #setPlayerScoreboard(Plugin, Player, String)}. Does
     * nothing when the player's current override was set by another addon, or when there is none.
     */
    void clearPlayerScoreboard(@NotNull Plugin owner, @NotNull Player player);

    /**
     * Removes the NewBedwars sidebar for the player until {@link #show(Plugin, Player)} is called or the player
     * leaves the arena. Meant for addons that draw their own sidebar.
     */
    void hide(@NotNull Plugin owner, @NotNull Player player);

    /** Undoes the {@link #hide(Plugin, Player)} of {@code owner}. The sidebar stays hidden while another addon hides it. */
    void show(@NotNull Plugin owner, @NotNull Player player);

    /** Renders the player's scoreboard now and sends it if it changed. */
    void refresh(@NotNull Player player);
}
