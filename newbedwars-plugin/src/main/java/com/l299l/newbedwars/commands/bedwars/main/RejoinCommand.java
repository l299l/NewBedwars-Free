package com.l299l.newbedwars.commands.bedwars.main;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.join.JoinRefusal;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import com.l299l.newbedwars.network.NetworkManager;
import org.bukkit.entity.Player;

import java.util.List;

public class RejoinCommand extends BwCommand {

    @Override
    public String getName() {
        return "rejoin";
    }

    @Override
    public String getSyntax() {
        return "/bw rejoin";
    }




    @Override
    public void perform(Player p, String[] args, IArena arena) {
        if (!p.hasPermission("newbedwars.bw.rejoin") && !p.isOp()) {
            msg.send(p, Msg.NO_PERMISSIONS);
            return;
        }
        if (args.length > 1) {
            usage(p);
            return;
        }
        NetworkManager network = NetworkManager.get();
        if (network != null && NetworkManager.isLobby()) {
            network.requestRejoin(p);
            return;
        }
        IArena physicalArena = ArenaRegistry.byWorld(p.getWorld());
        if (physicalArena != null && physicalArena.isPlayerInArena(p)
                && !physicalArena.getSpectators().contains(p)) {
            msg.send(p, Msg.ALREADY_IN_ARENA);
            return;
        }

        IArena rejoinArena = findRejoinArena(p);
        if (rejoinArena == null) {
            msg.send(p, Msg.NO_ARENA_TO_REJOIN);
            return;
        }
        if (rejoinArena.rejoin(p)) {
            msg.send(p, Msg.REJOINED);
        } else if (!JoinRefusal.take(p)) {
            msg.send(p, Msg.REJOIN_FAILED);
        }
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        return null;
    }

    private IArena findRejoinArena(Player p) {
        for (IArena arena : ArenaRegistry.all()) {
            if (arena.isPlayerInArena(p)) {
                return arena;
            }
        }
        return null;
    }
}
