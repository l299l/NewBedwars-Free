package com.l299l.newbedwars.commands;

import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.api.events.PlayerSendToLobbyEvent;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.api.events.LeaveReason;
import com.l299l.newbedwars.player.LobbyService;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.config.Messages;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class LobbyStandaloneCommand implements CommandExecutor {
    private final Messages msg;

    public LobbyStandaloneCommand() {
        msg = NewBedwars.plugin.getMessages();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(NewBedwars.plugin.getMessages().render(null, Msg.ONLY_PLAYER, RenderContext.server()));
            return true;
        }
        if (!player.hasPermission("newbedwars.bw.lobby") && !player.isOp()) {
            msg.send(player, Msg.NO_PERMISSIONS);
            return true;
        }
        IArena playerArena = ArenaRegistry.byWorld(player.getWorld());
        if (playerArena != null && (playerArena.isPlayerInArena(player) || playerArena.getSpectators().contains(player))) {
            playerArena.leave(player, LeaveReason.COMMAND);
            return true;
        }
        LobbyService.sendToLobby(player, PlayerSendToLobbyEvent.Reason.LOBBY_COMMAND);
        msg.send(player, Msg.TELEPORTED_TO_LOBBY);
        return true;
    }
}
