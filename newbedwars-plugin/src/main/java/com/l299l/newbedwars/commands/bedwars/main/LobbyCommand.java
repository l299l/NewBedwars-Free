package com.l299l.newbedwars.commands.bedwars.main;

import com.l299l.newbedwars.api.events.PlayerSendToLobbyEvent;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.api.events.LeaveReason;
import com.l299l.newbedwars.player.LobbyService;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import org.bukkit.entity.Player;

import java.util.List;

public class LobbyCommand extends BwCommand {

    @Override
    public String getName() {
        return "lobby";
    }

    @Override
    public String getSyntax() {
        return "/bw lobby";
    }




    @Override
    public void perform(Player player, String[] args, IArena arena) {
        if (!player.hasPermission("newbedwars.bw.lobby") && !player.isOp()) {
            msg.send(player, Msg.NO_PERMISSIONS);
            return;
        }
        IArena playerArena = ArenaRegistry.byWorld(player.getWorld());
        if (playerArena != null && (playerArena.isPlayerInArena(player) || playerArena.getSpectators().contains(player))) {
            playerArena.leave(player, LeaveReason.COMMAND);
            return;
        }
        LobbyService.sendToLobby(player, PlayerSendToLobbyEvent.Reason.LOBBY_COMMAND);
        msg.send(player, Msg.TELEPORTED_TO_LOBBY);
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        return null;
    }
}
