package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.text.TextBridge;
import com.l299l.newbedwars.api.view.ArenaView;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Fired just before NewBedwars sends a changed sidebar scoreboard (title or lines) to a player. It is not fired
 * while nothing changed. Change the content with the setters; whatever is set afterwards is shown. A title you
 * change replaces the animated {@code TitleEffect} of the scoreboard. Cancelling it sends nothing for this change;
 * the next change fires it again, or use
 * {@link com.l299l.newbedwars.api.scoreboard.ScoreboardService#refresh(Player)}.
 *
 * @since 2.8-beta
 */
public class ScoreboardUpdateEvent extends Event implements Cancellable {
    /** The most lines a sidebar can show. */
    public static final int MAX_LINES = 15;

    /** Separates the left and the right-aligned part of a line in the string methods. */
    public static final String RIGHT = "{right}";

    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final ArenaView arena;
    private final String scoreboard;
    private Component title;
    private List<Component> lines;
    private List<Component> rights;
    private boolean cancelled;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public ScoreboardUpdateEvent(@NotNull Player player,
                                 @Nullable ArenaView arena,
                                 @NotNull String scoreboard,
                                 @Nullable String title,
                                 @NotNull List<String> lines) {
        this.player = player;
        this.arena = arena;
        this.scoreboard = scoreboard;
        this.title = TextBridge.parse(title);
        this.lines = new ArrayList<>();
        this.rights = new ArrayList<>();
        for (String line : lines) addRow(line);
    }

    /**
     * @param rows the rows, top to bottom: the left (main) part of each
     * @param rights the right-aligned part of each row, {@code null} entries for rows without one; the same size as
     *               {@code rows}, or {@code null} for none
     * @since 2.9-beta
     * <p>
     * Not part of the API contract: only NewBedwars builds events, addons must not.
     */
    @ApiStatus.Internal
    public ScoreboardUpdateEvent(@NotNull Player player,
                                 @Nullable ArenaView arena,
                                 @NotNull String scoreboard,
                                 @Nullable Component title,
                                 @NotNull List<Component> rows,
                                 @Nullable List<@Nullable Component> rights) {
        this.player = player;
        this.arena = arena;
        this.scoreboard = scoreboard;
        this.title = title == null ? Component.empty() : title;
        this.lines = new ArrayList<>(rows);
        this.rights = new ArrayList<>(rights == null ? Collections.nCopies(rows.size(), (Component) null) : rights);
    }

    private void addRow(String line) {
        int at = line.indexOf(RIGHT);
        if (at < 0) {
            lines.add(TextBridge.parse(line));
            rights.add(null);
        } else {
            lines.add(TextBridge.parse(line.substring(0, at)));
            rights.add(TextBridge.parse(line.substring(at + RIGHT.length())));
        }
    }

    /** The player whose scoreboard changes. */
    public @NotNull Player getPlayer() {
        return player;
    }

    /** The arena the player plays or spectates in. */
    public @NotNull Optional<ArenaView> getArena() {
        return Optional.ofNullable(arena);
    }

    /** The id of the scoreboard in {@code scoreboards.yml}. */
    public @NotNull String getScoreboard() {
        return scoreboard;
    }

    /** The title as a string with {@code §} colors. {@link #getTitleComponent()} keeps RGB colors and gradients. */
    public @NotNull String getTitle() {
        return TextBridge.legacy(title);
    }

    /** {@code null} counts as empty. The text is parsed: MiniMessage, {@code &} codes and {@code §} codes can be mixed. */
    public void setTitle(@Nullable String title) {
        this.title = TextBridge.parse(title);
    }

    /** @since 2.9-beta */
    public @NotNull Component getTitleComponent() {
        return title;
    }

    /**
     * {@code null} counts as empty.
     *
     * @since 2.9-beta
     */
    public void setTitle(@Nullable Component title) {
        this.title = title == null ? Component.empty() : title;
    }

    /**
     * A copy of the lines, top to bottom, with {@code §} colors. A line with a right-aligned part contains
     * {@link #RIGHT} between both parts. Changing the list does nothing; use the setter.
     */
    public @NotNull List<String> getLines() {
        List<String> out = new ArrayList<>(lines.size());
        for (int i = 0; i < lines.size(); i++) {
            String left = TextBridge.legacy(lines.get(i));
            out.add(rights.get(i) == null ? left : left + RIGHT + TextBridge.legacy(rights.get(i)));
        }
        return out;
    }

    /**
     * The left (main) part of each line, a copy. The right-aligned parts are in {@link #getRightComponents()}.
     *
     * @since 2.9-beta
     */
    public @NotNull List<Component> getLineComponents() {
        return new ArrayList<>(lines);
    }

    /**
     * The right-aligned part of each line, a copy of the same size as {@link #getLineComponents()}; {@code null}
     * for lines without one.
     *
     * @since 2.9-beta
     */
    public @NotNull List<@Nullable Component> getRightComponents() {
        return new ArrayList<>(rights);
    }

    /**
     * Replaces the lines (copied) and removes all right-aligned parts. Lines that are equal are made unique
     * automatically.
     *
     * @throws IllegalArgumentException for {@code null}, a {@code null} line or more than {@link #MAX_LINES} lines
     * @since 2.9-beta
     */
    public void setLineComponents(@NotNull List<Component> lines) {
        setRows(lines, null);
    }

    /**
     * Replaces the lines with a left part and an optional right-aligned part each.
     *
     * @param rights the same size as {@code lines}, {@code null} entries for lines without a right part; {@code null}
     *               for none
     * @throws IllegalArgumentException for {@code null} or {@code null} lines, more than {@link #MAX_LINES} lines or
     *                                  lists of different sizes
     * @since 2.9-beta
     */
    public void setRows(@NotNull List<Component> lines, @Nullable List<@Nullable Component> rights) {
        if (lines == null) throw new IllegalArgumentException("lines is null");
        if (lines.size() > MAX_LINES) throw new IllegalArgumentException("a scoreboard has at most " + MAX_LINES + " lines");
        for (Component line : lines) {
            if (line == null) throw new IllegalArgumentException("a line is null");
        }
        if (rights != null && rights.size() != lines.size()) throw new IllegalArgumentException("rights must have one entry per line");
        this.lines = new ArrayList<>(lines);
        this.rights = new ArrayList<>(rights == null ? Collections.nCopies(lines.size(), (Component) null) : rights);
    }

    /**
     * Replaces the lines (copied); they are parsed like any text, {@link #RIGHT} splits a line into a left and a
     * right-aligned part. Lines that are equal are made unique automatically.
     *
     * @throws IllegalArgumentException for {@code null}, a {@code null} line or more than {@link #MAX_LINES} lines
     */
    public void setLines(@NotNull List<String> lines) {
        if (lines == null) throw new IllegalArgumentException("lines is null");
        if (lines.size() > MAX_LINES) throw new IllegalArgumentException("a scoreboard has at most " + MAX_LINES + " lines");
        for (String line : lines) {
            if (line == null) throw new IllegalArgumentException("a line is null");
        }
        this.lines = new ArrayList<>();
        this.rights = new ArrayList<>();
        for (String line : lines) addRow(line);
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
