package com.l299l.newbedwars.api.display;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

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
 * Call the methods on the server thread.
 *
 * @since 2.9-beta
 */
public interface NametagService {
    /**
     * Sets the prefix shown before the name of {@code target}. {@code null} or an empty component removes the prefix
     * (the tag then has no prefix, even when {@code tablists.yml} defines one); use {@link #clear} to go back to
     * the configured one.
     *
     * @throws IllegalArgumentException for a {@code null} owner or target
     */
    void setPrefix(Plugin owner, Player target, Component prefix);

    /** Like {@link #setPrefix} for the text after the name. */
    void setSuffix(Plugin owner, Player target, Component suffix);

    /** Removes the prefix and suffix {@code owner} set for {@code target}. */
    void clear(Plugin owner, Player target);
}
