package com.l299l.newbedwars.api.text;

import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.TeamView;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Supplies the value of a placeholder registered with
 * {@link TextService#registerPlaceholder(org.bukkit.plugin.Plugin, String, PlaceholderScope, PlaceholderResolver)}.
 *
 * @since 2.9-beta
 */
@FunctionalInterface
public interface PlaceholderResolver {
    /**
     * Called every time a text using the placeholder is rendered, normally on the server thread, but PlaceholderAPI
     * and {@link com.l299l.newbedwars.api.text.TextService#render} can call it from another thread, so only read. Keep it fast. A resolver
     * that throws is logged once and renders as empty.
     *
     * @param viewer the player the text is about: the player whose name is listed, whose scoreboard is shown or
     *               who sends a chat message; the reader when the text is about nobody else. {@code null} in
     *               server-wide texts such as the shared boss bars of an arena
     * @param arena  the arena of the text, or {@code null}
     * @param team   the team of the text, or {@code null}
     * @return a {@link net.kyori.adventure.text.Component} (used as is), a {@code String} (parsed like any text:
     *         MiniMessage, {@code &} codes and {@code &#RRGGBB}), a {@code Number} or any other object (its
     *         {@code toString()}, as plain text); {@code null} counts as empty
     */
    @Nullable Object resolve(@Nullable Player viewer, @Nullable ArenaView arena, @Nullable TeamView team);
}
