package com.l299l.newbedwars.events.lifecycle;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.config.Languages;
import com.l299l.newbedwars.player.PlayerProfile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class LanguageEvent implements Listener {
    private final NewBedwars plugin;

    public LanguageEvent(NewBedwars plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        plugin.getPlayerManager().identify(event.getPlayer().getUniqueId(), event.getPlayer().getName());
        PlayerProfile profile = plugin.getPlayerManager().getPlayer(event.getPlayer().getUniqueId());
        if (profile == null) {
            plugin.getPlayerManager().addPlayer(event.getPlayer(), Languages.initialFor(event.getPlayer().locale()));
        } else if (profile.language() == null) {
            plugin.getPlayerManager().updatePlayerLanguage(event.getPlayer().getName(), Languages.initialFor(event.getPlayer().locale()));
        }
    }
}
