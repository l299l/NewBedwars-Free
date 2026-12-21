package com.l299l.newbedwars.commands.bedwars.admin.setup.advanced;

import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;

public class GameruleCommand extends BwCommand {
    private static final List<String> GAMERULE_NAMES = Arrays.asList(
            "RandomTeams", "AllowParties", "AllowSpectators", "AllowTeamChat",
            "AllowGlobalChat", "AllowPrivateChat", "AllowTeamDamage", "MakeSwordsPermanent", "MakeToolsPermanent", "AllowMultipleGolems", "SplitPartiesToStart", "MapVote", "TeamSelection", "TeamSelectionBalanced", "TeamSelectionPartyLeader", "AllowSpectatingOtherTeams", "TeamChatByDefault", "PreventVoidDrops", "NaturalRegeneration"
    );

    @Override
    public String getName() {
        return "gamerule";
    }

    @Override
    public String getSyntax() {
        return "/bw gamerule <name> <true|false>";
    }




    @Override
    public void perform(Player player, String[] args, IArena arena) {
        if (args.length != 3) {
            usage(player);
            return;
        }
        String name = args[1];
        String valueStr = args[2].toLowerCase();
        if (!valueStr.equals("true") && !valueStr.equals("false")) {
            usage(player);
            return;
        }
        boolean nameValid = GAMERULE_NAMES.stream().anyMatch(g -> g.equalsIgnoreCase(name));
        if (!nameValid) {
            msg.send(player, Msg.GAMERULE_INVALID);
            return;
        }
        String canonicalName = GAMERULE_NAMES.stream().filter(g -> g.equalsIgnoreCase(name)).findFirst().get();
        boolean value = Boolean.parseBoolean(valueStr);
        arena.getGamerules().setGamerule(canonicalName, value);
        msg.send(player, Msg.GAMERULE_SET, RenderContext.of(player).withText("gamerule", name).withText("value", String.valueOf(value)));
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        if (args.length == 2) return GAMERULE_NAMES;
        if (args.length == 3) return Arrays.asList("true", "false");
        return List.of();
    }
}
