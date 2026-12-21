package com.l299l.newbedwars.api.bossbar;

import net.kyori.adventure.text.Component;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * The boss bars of {@code bossBars.yml} and boss bars shown by addons. Get it with
 * {@link com.l299l.newbedwars.api.NewBedwarsAPI#getBossBars()}.
 * <p>
 * Methods that change something must be called on the server main thread and throw {@link IllegalStateException}
 * otherwise. Methods that only read are safe from any thread and may return a momentarily stale value.
 *
 * @since 2.8-beta
 */
public interface BossBarService {
    /** Ids of the boss bars in {@code bossBars.yml}, sorted. */
    @NotNull List<String> getBossBars();

    /** Whether the boss bar exists and has {@code Enabled: true}. */
    boolean isEnabled(@NotNull String id);

    /**
     * Shows a boss bar to one player. The text supports {@code &} color codes, the {@code /name/} placeholders
     * of {@code bossBars.yml}, placeholders registered with
     * {@link com.l299l.newbedwars.api.text.TextService#registerPlaceholder} and PlaceholderAPI when it is installed;
     * a text with placeholders is resolved again every second.
     * <p>
     * The bar is removed when the player quits, leaves or changes the arena (when it was shown while the player
     * was in one), when {@code owner} is disabled or
     * {@link com.l299l.newbedwars.api.NewBedwarsAPI#unregisterAll} is called, and when NewBedwars is disabled.
     *
     * @param progress the fill, clamped to {@code 0..1}
     * @throws IllegalArgumentException for a {@code null} owner, player, color or style
     */
    @NotNull AddonBossBar show(@NotNull Plugin owner, @NotNull Player player, @NotNull String text, @NotNull BarColor color,
                               @NotNull BarStyle style, double progress);

    /**
     * Shows a boss bar with a finished component as text. Placeholders in it are not resolved, so the text stays
     * as it is until {@link AddonBossBar#setText(Component)} changes it. Otherwise like
     * {@link #show(Plugin, Player, String, BarColor, BarStyle, double)}.
     *
     * @since 2.9-beta
     */
    @NotNull AddonBossBar show(@NotNull Plugin owner, @NotNull Player player, @NotNull Component text, @NotNull BarColor color,
                               @NotNull BarStyle style, double progress);
}
