package com.l299l.newbedwars.commands.bedwars.admin.setup.normal;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import com.l299l.newbedwars.commands.bedwars.admin.setup.TabArgsUtils;
import org.bukkit.entity.Player;

import java.util.List;

public class SetMinPlayersCommand extends BwCommand {

    @Override
    public String getName() {
        return "setMinPlayers";
    }

    @Override
    public String getSyntax() {
        return "/bw setMinPlayers <value>";
    }




    @Override
    public void perform(Player player, String[] args, IArena arena) {
        if(args.length == 2) {
            try {
                arena.setMinPlayers(Integer.parseInt(args[1]));
                msg.sendValue(player, Msg.SET_MIN_PLAYERS_SUCCESS, arena.getMinPlayers());
            }catch (Exception e) {
                usage(player);
            }
        }else {
            usage(player);
        }
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        return TabArgsUtils.getCommandNums(args);
    }
}
