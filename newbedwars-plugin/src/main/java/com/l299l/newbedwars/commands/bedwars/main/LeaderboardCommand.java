package com.l299l.newbedwars.commands.bedwars.main;

import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.placeholder.MessageContext;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import com.l299l.newbedwars.player.PlayerStats;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

public class LeaderboardCommand extends BwCommand {

    @Override public String getName() { return "leaderboard"; }

    @Override
    public String getSyntax() {
        return "/bw leaderboard [wins|kills|beds|fk]";
    }

    @Override
    public void perform(Player player, String[] args, IArena arena) {
        if (!player.hasPermission("newbedwars.bw.leaderboard") && !player.isOp()) {
            msg.send(player, Msg.NO_PERMISSIONS);
            return;
        }
        String category = args.length >= 2 ? args[1].toLowerCase() : "wins";
        List<Map.Entry<String, PlayerStats>> top;
        MessageKey title;
        ToIntFunction<PlayerStats> valueFunc;

        switch (category) {
            case "kills" -> {
                top = NewBedwars.plugin.getPlayerManager().getTopByKills(10);
                title = Msg.LEADERBOARD_CATEGORY_KILLS;
                valueFunc = PlayerStats::kills;
            }
            case "beds" -> {
                top = NewBedwars.plugin.getPlayerManager().getTopByBeds(10);
                title = Msg.LEADERBOARD_CATEGORY_BEDS;
                valueFunc = PlayerStats::bedsBroken;
            }
            case "fk", "finalkills" -> {
                top = NewBedwars.plugin.getPlayerManager().getTopByFinalKills(10);
                title = Msg.LEADERBOARD_CATEGORY_FINAL_KILLS;
                valueFunc = PlayerStats::finalKills;
            }
            default -> {
                top = NewBedwars.plugin.getPlayerManager().getTopByWins(10);
                title = Msg.LEADERBOARD_CATEGORY_WINS;
                valueFunc = PlayerStats::wins;
            }
        }

        msg.send(player, Msg.LEADERBOARD_HEADER, RenderContext.of(player).with("category", msg.getMsg(player, title)));
        if (top.isEmpty()) {
            msg.send(player, Msg.LEADERBOARD_EMPTY);
            return;
        }
        for (int i = 0; i < top.size(); i++) {
            Map.Entry<String, PlayerStats> entry = top.get(i);
            int rankIndex = i;
            msg.send(player, Msg.LEADERBOARD_ENTRY, RenderContext.named(player, entry.getKey()).withText("rank", String.valueOf(rankIndex + 1)).withText("player", entry.getKey()).withText("value", String.valueOf(valueFunc.applyAsInt(entry.getValue()))));
        }
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        if (args.length == 2) return List.of("wins", "kills", "beds", "fk");
        return null;
    }
}
