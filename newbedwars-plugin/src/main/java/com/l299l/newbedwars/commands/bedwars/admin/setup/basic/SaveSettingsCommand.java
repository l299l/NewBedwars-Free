package com.l299l.newbedwars.commands.bedwars.admin.setup.basic;

import com.l299l.newbedwars.arena.maintenance.ArenaMaintenanceService;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import com.l299l.newbedwars.config.data.json.arenas.ArenaDataJson;
import com.l299l.newbedwars.world.template.ArenaMaps;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.logging.Level;

public class SaveSettingsCommand extends BwCommand {
    @Override
    public String getName() {
        return "save";
    }

    @Override
    public String getSyntax() {
        return "/bw save";
    }




    @Override
    public void perform(Player player, String[] args, IArena arena) {
        try {
            ArenaDataJson arenaDataJson = new ArenaDataJson(arena);
            arenaDataJson.save();
            arena.getArenaWorld().save();
            msg.send(player, Msg.SAVE_SUCCESS, RenderContext.of(player).withText("arenaname", arena.getArenaName()));
            if (ArenaMaps.isEnabled()) {

                boolean started = ArenaMaintenanceService.saveTemplate(arena, error -> {
                    if (error == null) {
                        msg.send(player, Msg.MAP_TEMPLATE_SAVED);
                    } else {
                        NewBedwars.plugin.getLogger().warning("Could not save map template of " + arena.getArenaName() + ": " + error);
                        msg.send(player, Msg.MAP_TEMPLATE_FAILED);
                    }
                });
                if (!started) msg.send(player, Msg.ARENA_BUSY, RenderContext.of(player).withText("arenaname", arena.getArenaName()));
            }
        } catch (Exception e) {
            NewBedwars.plugin.getLogger().log(Level.WARNING, "Could not save arena " + arena.getArenaName(), e);
            msg.send(player, Msg.ARENA_SAVE_FAILED);
        }
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        return null;
    }
}
