package com.l299l.newbedwars.commands.bedwars.admin.setup.normal;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import org.bukkit.entity.Player;

import java.util.List;

public class SetQuickVoidYCommand extends BwCommand {

    @Override public String getName() { return "setQuickVoidY"; }

    @Override
    public String getSyntax() {
        return "/bw setQuickVoidY (<y>)";
    }

    @Override
    public void perform(Player player, String[] args, IArena arena) {
        int y;
        if (args.length >= 2) {
            try {
                y = Integer.parseInt(args[1]);
            } catch (NumberFormatException ex) {
                usage(player);
                return;
            }
        } else {
            y = player.getLocation().getBlockY();
        }
        arena.setQuickVoidY(y);
        msg.sendValue(player, Msg.QUICK_VOID_Y_SET, y);
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        if (args.length == 2) return List.of(String.valueOf(player.getLocation().getBlockY()));
        return null;
    }
}
