package com.l299l.newbedwars.commands.bedwars.admin.setup.normal;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.shops.TeamShop;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import com.l299l.newbedwars.arena.setup.DecoUtils;
import com.l299l.newbedwars.commands.bedwars.admin.setup.TabArgsUtils;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.util.List;

public class SetTeamsShopCommand extends BwCommand {

    @Override
    public String getName() {
        return "setTeamShop";
    }

    @Override
    public String getSyntax() {
        return "/bw setTeamShop <teamName> <entityType> (<x> <y> <z>)";
    }




    @Override
    public void perform(Player player, String[] args, IArena arena) {
        if(args.length >= 3) {
            try {
                Location loc = player.getLocation();
                if (args.length == 6) {
                    loc = new Location(player.getWorld(), Integer.parseInt(args[3]), Integer.parseInt(args[4]), Integer.parseInt(args[5]));
                }
                Team team = arena.getTeams().get(args[1]);
                if (team != null) {
                    EntityType entityType = EntityType.valueOf(args[2].toUpperCase());
                    if(!(TabArgsUtils.wrongEntities().contains(entityType))) {
                        if (team.isShopSet()) DecoUtils.removeArmorStandAt(team.getTeamShop().getLocation(), DecoUtils.tag(team.textColor(), "Shop"));
                        team.setTeamShop(new TeamShop(loc, entityType, team));
                        msg.sendValue(player, Msg.SET_TEAM_SHOP_SUCCESS, team.getTeamShop().getLocation().getBlockX() + " " + team.getTeamShop().getLocation().getBlockY() + " " + team.getTeamShop().getLocation().getBlockZ());
                        DecoUtils.summonSetupArmorStand(team.getTeamShop().getLocation(), DecoUtils.tag(team.textColor(), "Shop"));
                    }else {
                        usage(player);
                    }
                } else {
                    usage(player);
                }
            }catch (Exception e) {
                usage(player);
            }
        }else {
            usage(player);
        }
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        return TabArgsUtils.getTabEntities(player, args);
    }

}
