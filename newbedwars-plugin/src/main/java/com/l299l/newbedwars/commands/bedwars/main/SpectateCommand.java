package com.l299l.newbedwars.commands.bedwars.main;

import com.l299l.newbedwars.arena.join.ArenaJoinService;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import com.l299l.newbedwars.gui.configuration.game.guis.SpectateSelectGUI;

import java.util.ArrayList;
import java.util.List;

import com.l299l.newbedwars.network.NetworkManager;
import org.bukkit.entity.Player;

public class SpectateCommand extends BwCommand {

    @Override public String getName() { return "spectate"; }

    @Override
    public String getSyntax() {
        return "/bw spectate <arena>";
    }

    @Override
    public void perform(Player player, String[] args, IArena arena) {
        if (!player.hasPermission("newbedwars.bw.spectate") && !player.isOp()) {
            msg.send(player, Msg.NO_PERMISSIONS);
            return;
        }
        NetworkManager network = NetworkManager.get();
        if (network != null && NetworkManager.isLobby()) {

            network.requestSpectate(player, args.length < 2 ? null : args[1], null);
            return;
        }
        if (args.length < 2) {
            player.openInventory(new SpectateSelectGUI(player).getInventory());
            return;
        }
        String arenaName = args[1];
        IArena target = ArenaRegistry.byName(arenaName);
        if (target == null) {
            msg.send(player, Msg.ARENA_NOT_EXISTS);
            return;
        }
        ArenaJoinService.spectate(player, target);
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        if (args.length == 2) {
            List<String> names = new ArrayList<>();
            for (IArena a : ArenaRegistry.all()) {
                if ((a.status() == GameStatus.playing || a.status() == GameStatus.ending)
                        && a.getGamerules() != null && a.getGamerules().AllowSpectators) {
                    names.add(a.getArenaName());
                }
            }
            return names;
        }
        return null;
    }
}
