package com.l299l.newbedwars.update;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.common.update.ReleaseInfo;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.text.RenderContext;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.Map;

public final class UpdateNotifier implements Listener {
    public static final String PERMISSION = "newbedwars.update.notify";
    private static final long DELAY_TICKS = 60L;

    private final NewBedwars plugin;
    private final UpdateService service;

    public UpdateNotifier(NewBedwars plugin, UpdateService service) {
        this.plugin = plugin;
        this.service = service;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        ReleaseInfo release = service.available();
        if (release == null || !Properties.Updates.notifyAdmins() || !p.hasPermission(PERMISSION)) return;
        String key = p.getUniqueId() + "/" + release.version();
        if (service.wasNotified(key)) return;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline() && service.markNotified(key)) tell(p, release, service);
        }, DELAY_TICKS);
    }

    public static void tell(Player p, ReleaseInfo release, UpdateService service) {
        RenderContext r = RenderContext.of(p)
                .withText("latest", release.version().toString())
                .withText("current", NewBedwars.plugin.getPluginMeta().getVersion());
        if (service.isDownloaded(release)) {
            NewBedwars.plugin.getMessages().send(p, Msg.UPDATE_READY, r);
            return;
        }
        NewBedwars.plugin.getMessages().send(p, Msg.UPDATE_AVAILABLE, r);
        String url = release.pageUrl();
        if (url == null) return;
        String safeUrl = url.replace("'", "%27").replace("\"", "%22").replace("<", "%3C").replace(">", "%3E");
        p.sendMessage(NewBedwars.plugin.getMessages().render(p, Msg.UPDATE_LINK, RenderContext.of(p),
                Placeholder.parsed("url", safeUrl)));
    }
}
