package com.l299l.newbedwars.api.display;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Replaces the text shown below a player's name (the {@code BelowName} format of {@code tablists.yml}). It only
 * shows while {@code BelowName} is enabled in {@code tablists.yml}. Get it with
 * {@link com.l299l.newbedwars.api.NewBedwarsAPI#getBelowNames()}.
 * <p>
 * The text is removed when the owner is disabled, when the target quits and when the target leaves the arena it
 * was in. When several addons set a text for the same player, the one set last wins.
 *
 * @since 2.9-beta
 */
public interface BelowNameService {
    /**
     * Shows {@code text} below the name of {@code target} for every viewer instead of the configured format; the
     * health value stays the score behind it.
     *
     * @throws IllegalArgumentException for a {@code null} owner, target or text
     */
    void setText(Plugin owner, Player target, Component text);

    /** Removes the text {@code owner} set for {@code target}. */
    void clear(Plugin owner, Player target);
}
