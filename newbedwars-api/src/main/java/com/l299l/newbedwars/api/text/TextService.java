package com.l299l.newbedwars.api.text;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Text parsing and rendering with NewBedwars' text engine, and your own placeholders and messages. Get it with
 * {@link com.l299l.newbedwars.api.NewBedwarsAPI#getText()}.
 * <p>
 * Every {@code String} NewBedwars accepts from an addon (scoreboard lines, boss bar texts, placeholder values) is
 * parsed like a text of a language file: MiniMessage tags, {@code &} color codes and {@code &#RRGGBB} can be mixed.
 * <p>
 * Registering and unregistering (languages, placeholders) must be called on the server main thread and throws
 * {@link IllegalStateException} otherwise. Rendering and parsing are safe from any thread, but a placeholder
 * resolver then runs on that thread too, so it must only read.
 *
 * @since 2.9-beta
 */
public interface TextService {
    /**
     * Parses a text into a component without resolving placeholders. {@code null} gives an empty component.
     * <b>Never pass text a player typed</b> as it can contain tags; use {@link Component#text(String)} for that.
     */
    @NotNull Component parse(@Nullable String text);

    /**
     * Parses a text and resolves all placeholders: {@code /name/} and {@code {name}} placeholders of NewBedwars and
     * of {@link #registerPlaceholder addons}, {@code {lang:Key}} language texts and PlaceholderAPI
     * ({@code %plugin_value%}) when installed.
     *
     * @param viewer the player the text is for and about, or {@code null} for a server-wide text. A player in an
     *               arena also gives the arena and team placeholders
     */
    @NotNull Component render(@Nullable Player viewer, @NotNull String template);

    /**
     * A message of the language {@code viewer} chose: a text registered with
     * {@link #registerLanguage} or {@code NewBedwarsAPI#registerMessages}, or one of the language files. A missing
     * translation falls back to English; an unknown key gives an empty component.
     *
     * @param values placeholder values, e.g. {@code Map.of("player", Component.text(name))}; the name is used as
     *               {@code /player/} or {@code {player}} in the message. Values are inserted as components and are
     *               never parsed, so they can safely hold player input. May be {@code null}
     */
    @NotNull Component message(@Nullable Player viewer, @NotNull String key, @Nullable Map<String, Component> values);

    /** The text with {@code §} color codes ({@code §x§r§r§g§g§b§b} for RGB colors) for APIs that only take strings. */
    @NotNull String legacy(@Nullable Component component);

    /** The text without any formatting. */
    @NotNull String plain(@Nullable Component component);

    /**
     * Adds a placeholder for all texts NewBedwars renders: messages, scoreboards ({@code /name/}), tab lists
     * ({@code {name}}), boss bars, holograms, chat formats and, as {@code %newbedwars_<name>%}, PlaceholderAPI. It is
     * the only way to add a placeholder. It is removed when {@code owner} is disabled or
     * {@link com.l299l.newbedwars.api.NewBedwarsAPI#unregisterAll} is called.
     *
     * @param name letters, digits, {@code _} and {@code .}, 1 to 48 characters, without delimiters
     * @throws IllegalArgumentException for an invalid name, a built-in name (such as {@code player}) or a name that
     *                                  is already registered
     */
    void registerPlaceholder(@NotNull Plugin owner, @NotNull String name, @NotNull PlaceholderScope scope,
                             @NotNull PlaceholderResolver resolver);

    /**
     * Removes a placeholder {@code owner} registered with {@link #registerPlaceholder}.
     *
     * @return {@code false} when {@code owner} didn't register that placeholder
     * @since 3.0.0
     */
    boolean unregisterPlaceholder(@NotNull Plugin owner, @NotNull String name);

    /**
     * Adds texts for {@link #message} and {@code NewBedwarsAPI#getMessage} in one language. Unlike
     * {@code registerMessages}, texts of an earlier call for the same language are kept and only the keys given here
     * are added or replaced. Addon texts win over NewBedwars texts with the same key, so prefix your keys. They are
     * removed when {@code owner} is disabled.
     *
     * @param code {@code en}, {@code pl}, {@code de}, {@code es}, {@code fr} or {@code ru}
     * @throws IllegalArgumentException for an unknown language
     */
    void registerLanguage(@NotNull Plugin owner, @NotNull String code, @NotNull Map<String, String> texts);
}
