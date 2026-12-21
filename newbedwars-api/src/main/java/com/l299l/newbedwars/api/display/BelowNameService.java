package com.l299l.newbedwars.api.display;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Replaces the text shown below a player's name (the {@code BelowName} format of {@code tablists.yml}). It only
 * shows while {@code BelowName} is enabled in {@code tablists.yml}. Get it with
 * {@link com.l299l.newbedwars.api.NewBedwarsAPI#getBelowNames()}.
 * <p>
 * The text is removed when the owner is disabled, when the target quits and when the target leaves the arena it
 * was in. When several addons set a text for the same player, the one set last wins.
 * <p>
 * Methods that change something must be called on the server main thread and throw {@link IllegalStateException}
 * otherwise. Methods that only read are safe from any thread and may return a momentarily stale value.
 *
 * @since 2.9-beta
 */
public interface BelowNameService {
    /**
     * Shows {@code text} below the name of {@code target} for every viewer instead of the configured format; the
     * health value stays the score behind it. A {@code null} text removes the text {@code owner} set, like
     * {@link #clear}; since the {@code String} overload exists a literal {@code null} is ambiguous, so call
     * {@link #clear} instead.
     *
     * @throws IllegalArgumentException for a {@code null} owner or target
     */
    void setText(@NotNull Plugin owner, @NotNull Player target, @Nullable Component text);

    /**
     * {@link #setText(Plugin, Player, Component)} with a text that is parsed like a text of a language file:
     * MiniMessage tags, {@code &} color codes and {@code &#RRGGBB} can be mixed. Placeholders are not resolved.
     * A {@code null} text removes the text {@code owner} set.
     *
     * @since 3.0.0
     */
    void setText(@NotNull Plugin owner, @NotNull Player target, @Nullable String text);

    /** Removes the text {@code owner} set for {@code target}. */
    void clear(@NotNull Plugin owner, @NotNull Player target);
}
