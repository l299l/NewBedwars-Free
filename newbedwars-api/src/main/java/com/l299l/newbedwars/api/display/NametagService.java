package com.l299l.newbedwars.api.display;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Name tag prefixes and suffixes set by addons. They win over the {@code Nametag} settings of
 * {@code tablists.yml}, apply for every viewer, and work while the target is in a lobby or in an arena. Get it with
 * {@link com.l299l.newbedwars.api.NewBedwarsAPI#getNametags()}.
 * <p>
 * When several addons set a prefix for the same player, the one set last wins. An addon's settings are removed when
 * it is disabled ({@link com.l299l.newbedwars.api.NewBedwarsAPI#unregisterAll}), when the target quits and when the
 * target leaves the arena it was in. To change a tag per viewer, listen to
 * {@link com.l299l.newbedwars.api.events.NametagUpdateEvent} instead.
 * <p>
 * Methods that change something must be called on the server main thread and throw {@link IllegalStateException}
 * otherwise. Methods that only read are safe from any thread and may return a momentarily stale value.
 *
 * @since 2.9-beta
 */
public interface NametagService {
    /**
     * Sets the prefix shown before the name of {@code target}. {@code null} or an empty component removes the prefix
     * (the tag then has no prefix, even when {@code tablists.yml} defines one); use {@link #clear} to go back to
     * the configured one. Passing a literal {@code null} is ambiguous between this and the {@code String}
     * overload, so call {@link #clear} instead.
     *
     * @throws IllegalArgumentException for a {@code null} owner or target
     */
    void setPrefix(@NotNull Plugin owner, @NotNull Player target, @Nullable Component prefix);

    /**
     * {@link #setPrefix(Plugin, Player, Component)} with a text that is parsed like a text of a language file:
     * MiniMessage tags, {@code &} color codes and {@code &#RRGGBB} can be mixed. Placeholders are not resolved.
     * {@code null} or an empty text removes the prefix.
     *
     * @since 3.0.0
     */
    void setPrefix(@NotNull Plugin owner, @NotNull Player target, @Nullable String prefix);

    /** Like {@link #setPrefix(Plugin, Player, Component)} for the text after the name. */
    void setSuffix(@NotNull Plugin owner, @NotNull Player target, @Nullable Component suffix);

    /**
     * {@link #setPrefix(Plugin, Player, String)} for the text after the name.
     *
     * @since 3.0.0
     */
    void setSuffix(@NotNull Plugin owner, @NotNull Player target, @Nullable String suffix);

    /** Removes the prefix and suffix {@code owner} set for {@code target}. */
    void clear(@NotNull Plugin owner, @NotNull Player target);
}
