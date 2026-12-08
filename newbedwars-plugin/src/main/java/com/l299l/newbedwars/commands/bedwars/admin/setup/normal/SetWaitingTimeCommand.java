package com.l299l.newbedwars.commands.bedwars.admin.setup.normal;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import org.bukkit.entity.Player;

import java.util.List;

public class SetWaitingTimeCommand extends BwCommand {

    @Override
    public String getName() {
        return "setWaitingTime";
    }

    @Override
    public String getSyntax() {
        return "/bw setWaitingTime <time>";
    }




    @Override
    public void perform(Player player, String[] args, IArena arena) {
        if(args.length == 2) {
            try {
                arena.setWaitingTime(Integer.parseInt(args[1]));
                msg.sendValue(player, Msg.SET_WAITING_TIME_SUCCESS, arena.getWaitingTime());
            } catch (Exception e) {
                usage(player);
            }
        }else {
            usage(player);
        }
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        return null;
    }
}
