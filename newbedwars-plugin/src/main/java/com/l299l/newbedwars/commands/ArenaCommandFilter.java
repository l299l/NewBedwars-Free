package com.l299l.newbedwars.commands;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.game.ArenaCommandMode;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.config.properties.Properties;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public final class ArenaCommandFilter {
    public static final String BYPASS_PERMISSION = "newbedwars.commands.bypass";
    private static final String ADMIN_PERMISSION = "newbedwars.bw.admin";

    private ArenaCommandFilter() {
    }

    public static boolean isBlocked(Player player, String commandLine) {
        if (commandLine == null) return false;
        if (Properties.ArenaCommandsMode == ArenaCommandMode.OFF) return false;
        if (!inRestrictedArena(player)) return false;
        if (player.hasPermission(ADMIN_PERMISSION) || player.hasPermission(BYPASS_PERMISSION)) return false;
        String line = commandLine.trim();
        String typed = CommandLabels.root(line.startsWith("/") ? line : "/" + line);
        if (typed == null) return false;
        String fullLabel = CommandLabels.fullLabel(line);
        CommandMap map = Bukkit.getCommandMap();
        Command command = map.getCommand(fullLabel);
        if (command instanceof PluginCommand pc && pc.getPlugin() == NewBedwars.plugin) return false;
        Set<String> names = new HashSet<>();
        names.add(typed);
        if (command != null) {
            names.add(command.getName().toLowerCase(Locale.ROOT));
            for (String alias : command.getAliases()) names.add(alias.toLowerCase(Locale.ROOT));
        }
        boolean listed = false;
        for (String listedName : Properties.ArenaCommands) {
            if (names.contains(listedName) || (command != null && map.getCommand(listedName) == command)) {
                listed = true;
                break;
            }
        }
        return Properties.ArenaCommandsMode == ArenaCommandMode.BLACKLIST ? listed : !listed;
    }

    private static boolean inRestrictedArena(Player player) {
        IArena arena = ArenaRegistry.byWorld(player.getWorld());
        if (arena == null || arena.status() == GameStatus.restarting) return false;
        if (arena.getPlayersOnSetup().contains(player.getUniqueId())) return false;
        return arena.isPlayerInArena(player) || arena.getSpectators().contains(player);
    }
}
