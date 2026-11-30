package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.Optional;

/**
 * Fired when NewBedwars sorts the tab list for {@code viewer} ({@code Sort} in {@code tablists.yml}), once per
 * target, to let addons change where the target is listed. Players are listed by their rank key in ascending order
 * (compared as lower-case text, then by name); NewBedwars builds the default key from the sort rules. Replace it
 * with {@link #setRankKey(String)}, for example {@code "0"} to list a player first.
 * <p>
 * It is only fired while sorting is configured, and only when the default key of a viewer and target pair changed
 * since the last time (the result of your change is remembered until then), so a listener that depends on
 * outside state has to make the default key change itself or use a placeholder in the sort rules.
 *
 * @since 2.9-beta
 */
public class TablistSortEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player viewer;
    private final Player target;
    private final ArenaView arena;
    private String rankKey;

    public TablistSortEvent(Player viewer, Player target, ArenaView arena, String rankKey) {
        this.viewer = viewer;
        this.target = target;
        this.arena = arena;
        this.rankKey = rankKey == null ? "" : rankKey;
    }

    public Player getViewer() {
        return viewer;
    }

    public Player getTarget() {
        return target;
    }

    /** The arena of the viewer, empty in the lobby. */
    public Optional<ArenaView> getArena() {
        return Optional.ofNullable(arena);
    }

    public String getRankKey() {
        return rankKey;
    }

    /** {@code null} counts as empty. */
    public void setRankKey(String rankKey) {
        this.rankKey = rankKey == null ? "" : rankKey;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
