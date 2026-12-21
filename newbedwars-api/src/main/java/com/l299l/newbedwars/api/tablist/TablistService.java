package com.l299l.newbedwars.api.tablist;

import com.l299l.newbedwars.api.view.ArenaView;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The custom tab list ({@code tablists.yml}): which layout applies and per-player layouts. Get it with
 * {@link com.l299l.newbedwars.api.NewBedwarsAPI#getTablists()}. Your own placeholders for it are registered with
 * {@link com.l299l.newbedwars.api.text.TextService#registerPlaceholder}.
 * <p>
 * Per-player layouts belong to the plugin that set them: when several addons set a layout for one player, the one
 * set last wins, {@link #clearPlayerLayout} only removes the layout of the {@code owner} it is called with, and an
 * addon's layouts are removed when it is disabled ({@link com.l299l.newbedwars.api.NewBedwarsAPI#unregisterAll}).
 * <p>
 * Methods that change something must be called on the server main thread and throw {@link IllegalStateException}
 * otherwise. Methods that only read are safe from any thread and may return a momentarily stale value.
 *
 * @since 2.8-beta
 */
public interface TablistService {
    /** Whether the tab list feature is on ({@code Tablist.Enabled} in config.yml). */
    boolean isEnabled();

    /** Ids of the layouts in {@code tablists.yml}, sorted. */
    @NotNull List<String> getLayouts();

    /** The layout arenas use when they have none of their own ({@code DefaultTablist} in config.yml). */
    @NotNull String getDefaultLayout();

    /**
     * The layout players of {@code arena} get when nothing overrides it per player: the arena's own layout
     * ({@link ArenaView#getTablist()}), else {@link #getDefaultLayout()}; a layout that doesn't exist falls back to
     * {@code Default}.
     *
     * @param arena the arena, or {@code null} for the default
     */
    @NotNull String getEffectiveLayout(@Nullable ArenaView arena);

    /** Whether the {@code Lobby} section of {@code tablists.yml} is on, i.e. players outside arenas get a tab list. */
    boolean isLobbyEnabled();

    /**
     * Makes {@code player} see another layout, which wins over the arena's and the default one. It applies inside
     * arenas only, and is removed again when the player leaves the arena, quits, or
     * {@link #clearPlayerLayout(Plugin, Player)} is called. It replaces a layout another addon set for the player.
     *
     * @throws IllegalArgumentException for a layout that doesn't exist, or a {@code null} owner or player
     */
    void setPlayerLayout(@NotNull Plugin owner, @NotNull Player player, @NotNull String layoutId);

    /**
     * Removes the layout {@code owner} set with {@link #setPlayerLayout(Plugin, Player, String)}. Does nothing when
     * the player's current layout was set by another addon, or when there is none.
     */
    void clearPlayerLayout(@NotNull Plugin owner, @NotNull Player player);

    /** Renders the player's tab list now, and sends it if it changed. */
    void refresh(@NotNull Player player);

    /** {@link #refresh(Player)} for everyone who plays or spectates in the arena. */
    void refresh(@NotNull ArenaView arena);
}
