package com.l299l.newbedwars.commands.bedwars.admin;

import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import com.l299l.newbedwars.common.update.ReleaseInfo;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.update.UpdateNotifier;
import com.l299l.newbedwars.update.UpdateService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionException;

public class UpdateCommand extends BwCommand {
    public static final String PERMISSION = "newbedwars.bw.update";

    @Override
    public String getName() {
        return "update";
    }

    @Override
    public String getSyntax() {
        return "/bw update [check|download]";
    }




    @Override
    public void perform(Player player, String[] args, IArena arena) {
        if (!player.hasPermission(PERMISSION) && !player.isOp()) {
            msg.send(player, Msg.NO_PERMISSIONS);
            return;
        }
        if (!Properties.Updates.check()) {
            msg.send(player, Msg.UPDATE_CHECKS_DISABLED);
            return;
        }
        String action = args.length >= 2 ? args[1].toLowerCase() : "check";
        if (!action.equals("check") && !action.equals("download")) {
            usage(player);
            return;
        }
        boolean download = action.equals("download");
        UpdateService service = NewBedwars.plugin.getUpdateService();
        msg.send(player, Msg.UPDATE_CHECKING);
        service.checkNow().whenComplete((result, error) -> sync(() -> {
            if (!player.isOnline()) return;
            if (error != null || result.failed()) {
                msg.send(player, Msg.UPDATE_CHECK_FAILED, RenderContext.of(player).withText("error", error != null ? reason(error) : result.error()));
                return;
            }
            if (!result.newer()) {
                msg.send(player, Msg.UPDATE_NONE, RenderContext.of(player).withText("current", NewBedwars.plugin.getPluginMeta().getVersion()));
                return;
            }
            ReleaseInfo release = result.latest();
            if (!download || service.isDownloaded(release)) {
                UpdateNotifier.tell(player, release, service);
                if (!download) msg.send(player, Msg.UPDATE_DOWNLOAD_HINT);
                return;
            }
            startDownload(player, service, release);
        }));
    }

    private void startDownload(Player player, UpdateService service, ReleaseInfo release) {
        RenderContext r = RenderContext.of(player).withText("latest", release.version().toString());
        msg.send(player, Msg.UPDATE_DOWNLOADING, r);
        service.downloadNow(release).whenComplete((path, error) -> sync(() -> {
            if (!player.isOnline()) return;
            if (error == null) {
                msg.send(player, Msg.UPDATE_DOWNLOADED, r);
            } else if (unwrap(error) instanceof UpdateService.IncompatibleException) {
                msg.send(player, Msg.UPDATE_INCOMPATIBLE, RenderContext.of(player).withText("latest", release.version().toString()).withText("mc", String.valueOf(release.minGameVersion())));
            } else {
                msg.send(player, Msg.UPDATE_DOWNLOAD_FAILED, RenderContext.of(player).withText("error", reason(error)));
            }
        }));
    }

    private static void sync(Runnable task) {
        Bukkit.getScheduler().runTask(NewBedwars.plugin, task);
    }

    private static Throwable unwrap(Throwable error) {
        return error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
    }

    private static String reason(Throwable error) {
        Throwable cause = unwrap(error);
        return cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        return args.length == 2 ? List.of("check", "download") : null;
    }
}
