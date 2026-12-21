package com.l299l.newbedwars.api.view;

import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

/** An arena group: the maps players vote between at the end of a game. */
public interface ArenaGroupView {
    @NotNull String getName();

    /** Arena names in the order they were added. Some of them may not exist anymore. */
    @NotNull List<String> getArenaNames();

    /** Only the arenas that exist. */
    @NotNull List<ArenaView> getArenas();

    /** Icon of the group's maps in the vote menu. */
    @NotNull Material getDisplayItem();

    /** What is wrong with the group, e.g. missing arenas or different team sizes. Empty when nothing is. */
    @NotNull List<String> getProblems();

    /**
     * The open map votes of this group: one per arena of the group whose game just ended.
     *
     * @return a copy
     * @since 3.0.0
     */
    @NotNull List<MapVoteView> getVotes();

    /**
     * The open map vote that was started last; see {@link #getVotes()} when several games ended at once.
     *
     * @since 3.0.0
     */
    default @NotNull Optional<MapVoteView> getVote() {
        List<MapVoteView> votes = getVotes();
        return votes.stream().max((a, b) -> Long.compare(a.getClosesAt(), b.getClosesAt()));
    }
}
