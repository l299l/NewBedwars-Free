package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.api.chat.ChatService;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.utils.MainThread;
import org.bukkit.entity.Player;

public final class ApiChat implements ChatService {
    @Override
    public boolean isTeamChat(Player player) {
        IArena arena = player == null ? null : ArenaRegistry.byWorld(player.getWorld());
        if (arena == null || arena.getGamerules() == null) return false;
        GamePlayer gamePlayer = arena.getPlayer(player.getUniqueId());
        if (gamePlayer == null || gamePlayer.getTeam() == null) return false;
        if (!Boolean.TRUE.equals(arena.getGamerules().AllowTeamChat)) return false;
        Boolean chosen = gamePlayer.getTeamChat();
        return chosen != null ? chosen : Boolean.TRUE.equals(arena.getGamerules().TeamChatByDefault);
    }

    @Override
    public void setTeamChat(Player player, boolean teamChat) {
        MainThread.require("ChatService.setTeamChat");
        IArena arena = player == null ? null : ArenaRegistry.byWorld(player.getWorld());
        GamePlayer gamePlayer = arena == null ? null : arena.getPlayer(player.getUniqueId());
        if (gamePlayer != null) gamePlayer.setTeamChat(teamChat);
    }
}
