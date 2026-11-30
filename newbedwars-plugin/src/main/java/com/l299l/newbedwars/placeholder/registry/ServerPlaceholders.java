package com.l299l.newbedwars.placeholder.registry;

import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.network.NetworkManager;
import com.l299l.newbedwars.utils.TimeUtils;
import org.bukkit.Bukkit;

public final class ServerPlaceholders {
    private ServerPlaceholders() {
    }

    public static void registerAll(PlaceholderRegistry r) {
        r.register("server", PlaceholderScope.SERVER, ctx -> {
            NetworkManager network = NetworkManager.get();
            return network != null ? network.getServerId() : Properties.ServerName == null ? "" : Properties.ServerName;
        });
        r.register("servername", PlaceholderScope.SERVER, ctx -> Properties.ServerName == null ? "" : Properties.ServerName);
        r.register("online", PlaceholderScope.SERVER, ctx -> Bukkit.getOnlinePlayers().size());
        r.register("datetime", PlaceholderScope.SERVER, ctx -> TimeUtils.getActualDateTime());
        r.register("date", PlaceholderScope.SERVER, ctx -> TimeUtils.getActualDate());
    }
}
