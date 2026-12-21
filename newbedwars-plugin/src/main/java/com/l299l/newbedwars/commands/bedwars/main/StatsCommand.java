package com.l299l.newbedwars.commands.bedwars.main;

import com.l299l.newbedwars.config.Languages;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.gui.configuration.game.guis.ProfileGUI;
import com.l299l.newbedwars.player.PlayerProfile;
import com.l299l.newbedwars.player.PlayerStats;
import com.l299l.newbedwars.utils.TimeUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;

public class StatsCommand extends BwCommand {

    @Override public String getName() { return "stats"; }

    @Override
    public String getSyntax() {
        return "/bw stats [player]";
    }

    @Override
    public void perform(Player player, String[] args, IArena arena) {
        if (!player.hasPermission("newbedwars.bw.stats") && !player.isOp()) {
            msg.send(player, Msg.NO_PERMISSIONS);
            return;
        }
        if (args.length < 2) {
            player.openInventory(new ProfileGUI(NewBedwars.plugin.getGuiManager(), player, player).getInventory());
            return;
        }
        String targetName = args[1];
        Player target = Bukkit.getPlayerExact(targetName);
        String displayName = target != null ? target.getName() : targetName;
        PlayerStats stats = NewBedwars.plugin.getPlayerManager().getStats(displayName);
        PlayerProfile ins = NewBedwars.plugin.getPlayerManager().getPlayer(displayName);
        String language = ins != null ? Languages.name(ins.language()) : null;
        sendStatsChat(player, displayName, stats, language);
    }

    public static void sendStatsChat(Player receiver, String targetName, PlayerStats stats, String language) {
        Messages msg = NewBedwars.plugin.getMessages();
        msg.send(receiver, Msg.STATS_DIVIDER);
        msg.send(receiver, Msg.STATS_HEADER, RenderContext.named(receiver, targetName).withText("player", targetName));
        if (language != null) {
            msg.send(receiver, Msg.STATS_LANGUAGE, RenderContext.of(receiver).withText("language", language));
        }
        msg.send(receiver, Msg.STATS_WINS_LOSSES, RenderContext.of(receiver).withText("wins", String.valueOf(stats.wins())).withText("losses", String.valueOf(stats.losses())));
        msg.send(receiver, Msg.STATS_WIN_STREAK, RenderContext.of(receiver).withText("streak", String.valueOf(stats.winStreak())).withText("best", String.valueOf(stats.bestWinStreak())));
        double wl = stats.losses() == 0 ? stats.wins() : (double) stats.wins() / stats.losses();
        msg.send(receiver, Msg.STATS_WL, RenderContext.of(receiver).withText("wl", String.format("%.2f", wl)));
        msg.send(receiver, Msg.STATS_KILLS_DEATHS, RenderContext.of(receiver).withText("kills", String.valueOf(stats.kills())).withText("deaths", String.valueOf(stats.deaths())));
        double kd = stats.deaths() == 0 ? stats.kills() : (double) stats.kills() / stats.deaths();
        msg.send(receiver, Msg.STATS_KD, RenderContext.of(receiver).withText("kd", String.format("%.2f", kd)));
        msg.send(receiver, Msg.STATS_FINAL_KILLS, RenderContext.of(receiver).withText("finalkills", String.valueOf(stats.finalKills())));
        msg.send(receiver, Msg.STATS_BEDS_BROKEN, RenderContext.of(receiver).withText("beds", String.valueOf(stats.bedsBroken())));
        msg.send(receiver, Msg.STATS_GAMES_PLAYED, RenderContext.of(receiver).withText("games", String.valueOf(stats.gamesPlayed())));
        msg.send(receiver, Msg.STATS_PLAYTIME, RenderContext.of(receiver).with("playtime", TimeUtils.formatPlaytime(receiver, stats.playtimeSeconds())));
        msg.send(receiver, Msg.STATS_DIVIDER);
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        if (args.length == 2) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase()))
                    .toList();
        }
        return null;
    }
}
