package com.l299l.newbedwars.commands.bedwars.admin.setup.normal;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.utils.TeamColor;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import com.l299l.newbedwars.utils.TeamColorId;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CreateTeamCommand extends BwCommand {

    @Override
    public String getName() {
        return "createTeam";
    }

    @Override
    public String getSyntax() {
        return "/bw createTeam <color> <name>";
    }




    @Override
    public void perform(Player player, String[] args, IArena arena) {
        if(args.length >= 2) {
            try {
                TeamColorId color = parseColor(args[1].toUpperCase());
                String name;
                if(args.length == 3) {
                    name = args[2];
                }else {
                    name = args[1];
                }
                arena.createTeam(name, color);
                msg.sendValue(player, Msg.CREATE_TEAM_SUCCESS, name);
            }catch (Exception e) {
                usage(player);
            }
        }else {
            usage(player);
        }
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        if(args.length == 2) {
            return new ArrayList<>(Arrays.asList("WHITE", "LIGHT_GRAY", "GRAY", "BLACK", "RED", "ORANGE", "YELLOW", "LIME",
                    "GREEN", "CYAN", "LIGHT_BLUE", "BLUE", "PURPLE", "PINK"));
        }
        return null;
    }

    private TeamColorId parseColor(String color) {
        return TeamColor.parse(color);
    }
}
