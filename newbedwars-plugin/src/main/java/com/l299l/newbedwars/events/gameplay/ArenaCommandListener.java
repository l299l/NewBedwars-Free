package com.l299l.newbedwars.events.gameplay;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.commands.ArenaCommandFilter;
import com.l299l.newbedwars.config.lang.Msg;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

public class ArenaCommandListener implements Listener {
    private final NewBedwars plugin;

    public ArenaCommandListener(NewBedwars plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (!ArenaCommandFilter.isBlocked(event.getPlayer(), event.getMessage())) return;
        event.setCancelled(true);
        plugin.getMessages().send(event.getPlayer(), Msg.COMMAND_BLOCKED_IN_ARENA);
    }
}
