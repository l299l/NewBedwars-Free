package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.maintenance.MaintenanceResult;
import com.l299l.newbedwars.api.maintenance.MaintenanceResult.Code;
import com.l299l.newbedwars.config.data.DataManager;
import com.l299l.newbedwars.config.data.sql.PlayerDataSql;
import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.player.PlayerManager;
import com.l299l.newbedwars.player.PlayerStats;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextOut;
import org.bukkit.Bukkit;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

final class ApiStatsAdmin {

    CompletableFuture<MaintenanceResult> set(UUID player, String stat, long value, String actor) {
        return ApiMaintenance.onMain(() -> {
            if (player == null) throw new IllegalArgumentException("player is null");
            if (stat == null || !PlayerStats.COLUMNS.contains(stat)) {
                return done(Code.INVALID_NAME, Msg.ADMIN_UNKNOWN_STAT, player, String.valueOf(stat), null);
            }
            if (!PlayerStats.fits(stat, value)) {
                return done(Code.INVALID_NAME, Msg.ADMIN_STAT_VALUE_INVALID, player, Long.toString(value), null);
            }
            return change(player, stat, value, actor);
        });
    }

    CompletableFuture<MaintenanceResult> reset(UUID player, String actor) {
        return ApiMaintenance.onMain(() -> {
            if (player == null) throw new IllegalArgumentException("player is null");
            return change(player, null, 0, actor);
        });
    }

    private CompletableFuture<MaintenanceResult> change(UUID player, String stat, long value, String actor) {
        PlayerManager players = NewBedwars.plugin.getPlayerManager();
        DataManager data = NewBedwars.plugin.getDataManager();
        String name = players.nameOf(player);
        if (name == null && Bukkit.getServer() != null) name = Bukkit.getOfflinePlayer(player).getName();
        String shown = name != null ? name : player.toString();
        String info = stat == null ? shown : stat + " = " + value + " (" + shown + ")";
        MessageKey success = stat == null ? Msg.ADMIN_RESET_STATS : Msg.ADMIN_SET_STAT;
        PlayerDataSql sql = data == null ? null : data.getPlayerDataSql();
        if (sql == null) {
            if (stat == null && !players.getAllStats().containsKey(player)) {
                return done(Code.NOT_FOUND, Msg.ADMIN_NO_STATS, player, shown, null);
            }
            players.replaceStats(player, name, stat == null ? PlayerStats.empty() : players.getStats(player).with(stat, value));
            if (data != null) data.savePlayerStats();
            log(actor, info, stat);
            return done(Code.OK, success, player, info, null);
        }
        return sql.changeStats(player, name, stat, value).handle((found, error) -> {
            if (error != null) return result(Code.FAILED, Msg.ADMIN_STATS_NOT_SAVED, player, shown, error.getMessage());
            if (!found) return result(Code.NOT_FOUND, Msg.ADMIN_NO_STATS, player, shown, null);
            log(actor, info, stat);
            return result(Code.OK, success, player, info, null);
        });
    }

    private static void log(String actor, String info, String stat) {
        NewBedwars.plugin.getLogger().info(actor + (stat == null ? " reset the stats of " : " set the stat ") + info);
    }

    private static CompletableFuture<MaintenanceResult> done(Code code, MessageKey key, UUID player, String info, String detail) {
        return CompletableFuture.completedFuture(result(code, key, player, info, detail));
    }

    private static MaintenanceResult result(Code code, MessageKey key, UUID player, String info, String detail) {
        String text = TextOut.plain(NewBedwars.plugin.getMessages()
                .render(null, key, RenderContext.server().withText("info", info)));
        return new MaintenanceResult(code, player.toString(), text, detail);
    }
}
