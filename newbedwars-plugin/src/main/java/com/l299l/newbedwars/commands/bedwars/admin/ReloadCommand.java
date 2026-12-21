package com.l299l.newbedwars.commands.bedwars.admin;

import com.l299l.newbedwars.arena.setup.SetupSessions;
import com.l299l.newbedwars.api.events.PlayerSendToLobbyEvent;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.maintenance.ArenaMaintenanceService;
import com.l299l.newbedwars.config.data.IOExecutor;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.player.LobbyService;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import com.l299l.newbedwars.world.template.ArenaResetPipeline;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.bukkit.Bukkit.getServer;

public class ReloadCommand extends BwCommand {

    @Override
    public String getName() {
        return "reload";
    }

    @Override
    public String getSyntax() {
        return "/bw reload";
    }




    @Override
    public void perform(Player p, String[] args, IArena a) {
        if (!p.hasPermission("newbedwars.bw.admin") && !p.isOp()) {
            msg.send(p, Msg.NO_PERMISSIONS);
            return;
        }
        String busy = ArenaResetPipeline.copyingArena();
        if (busy == null) busy = ArenaMaintenanceService.anyInFlight();
        for (IArena arena : ArenaRegistry.all()) {
            if (busy != null) break;
            if (arena.isEnabled() && arena.status() == GameStatus.restarting) busy = arena.getArenaName();
        }
        if (busy != null) {
            msg.send(p, Msg.RELOAD_WHILE_RESETTING, RenderContext.of(p).withText("arena", busy));
            return;
        }

        int active = 0;
        for (IArena arena : ArenaRegistry.all()) {
            if (!arena.getPlayers().isEmpty() || !arena.getSpectators().isEmpty()) active++;
            else if (!arena.getPlayersOnSetup().isEmpty()) {
                for (UUID plu : new ArrayList<>(arena.getPlayersOnSetup())) {
                    Player pl = Bukkit.getPlayer(plu);
                    if (pl == null) continue;
                    SetupSessions.leave(arena, pl);
                    LobbyService.sendToLobby(pl, PlayerSendToLobbyEvent.Reason.RELOAD);
                    pl.kick(msg.component(pl, Msg.RELOAD_KICK, RenderContext.of(pl)));
                }
            }
        }
        if (active > 0) {
            getServer().getConsoleSender().sendMessage(Component.text("[NewBedwars]: " + active + " arena(s) still active — forcing shutdown...", NamedTextColor.YELLOW));
        }
        for (IArena arena : new ArrayList<>(ArenaRegistry.all())) {
            arena.forceShutdown();
        }

        NewBedwars.plugin.getDataManager().save();
        IOExecutor.flush();
        NewBedwars.plugin.reloadAll();
        NewBedwars.plugin.getDataManager().loadArenas();
        msg.send(p, Msg.RELOAD_SUCCESS);
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        return null;
    }
}
