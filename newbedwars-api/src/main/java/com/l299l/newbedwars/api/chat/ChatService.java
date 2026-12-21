package com.l299l.newbedwars.api.chat;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Chat routing of players in arenas. Get it with {@code NewBedwarsAPI#getChat()}.
 *
 * @since 3.0.0
 */
public interface ChatService {
    /**
     * Whether a message from {@code player} that does not start with {@code !} goes to the team only. It is the
     * player's own toggle when one was set with {@link #setTeamChat}, otherwise the arena's {@code TeamChatByDefault}
     * gamerule. False for players outside a running game. Safe from any thread.
     */
    boolean isTeamChat(@NotNull Player player);

    /**
     * Sets how a message without {@code !} is routed for this player: {@code true} to the team, {@code false} to
     * the whole arena. A message that starts with {@code !} is still sent the other way round. The toggle
     * lasts until the player leaves the arena (or the game ends), then the gamerule applies again. Server thread
     * only.
     */
    void setTeamChat(@NotNull Player player, boolean teamChat);
}
