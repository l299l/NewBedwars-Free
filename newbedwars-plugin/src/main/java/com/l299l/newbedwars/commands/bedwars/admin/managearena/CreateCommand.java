package com.l299l.newbedwars.commands.bedwars.admin.managearena;

import com.l299l.newbedwars.arena.setup.SetupSessions;
import com.l299l.newbedwars.apiimpl.ApiEvents;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.Arena;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.maintenance.ArenaMaintenanceService;
import com.l299l.newbedwars.world.template.ArenaMaps;
import com.l299l.newbedwars.extensions.PluginDetector;
import com.l299l.newbedwars.world.MainWorldCreator;
import com.l299l.newbedwars.world.ArenaWorldCreator;
import com.l299l.newbedwars.world.schematic.SchematicManager;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import com.l299l.newbedwars.gui.configuration.setup.guis.BasicConfigurationGUI;
import org.bukkit.*;
import org.bukkit.entity.Player;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.regex.Pattern;

public class CreateCommand extends BwCommand {

    private final ArenaWorldCreator worldCreator;

    public CreateCommand() {
        worldCreator = new MainWorldCreator();
    }

    @Override
    public String getName() {
        return "create";
    }

    @Override
    public String getSyntax() {
        return "/bw arena create <name> (<-sche> <schematic>) (-n)";
    }




    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_\\-]{1,64}");

    @Override
    public void perform(Player player, String[] args, IArena old) {
        if (args.length < 3) {
            usage(player);
            return;
        }
        String arenaName = args[2];
        if (!VALID_NAME.matcher(arenaName).matches()) {
            msg.send(player, Msg.INVALID_ARENA_NAME);
            return;
        }
        msg.send(player, Msg.START_ARENA, RenderContext.of(player).withText("arenaname", arenaName));
        if (ArenaRegistry.byName(arenaName) != null) {
            msg.send(player, Msg.ALREADY_CREATED);
            return;
        }

        if (ArenaMaintenanceService.inFlight(arenaName)) {
            msg.send(player, Msg.ARENA_BUSY, RenderContext.of(player).withText("arenaname", arenaName));
            return;
        }

        if (Bukkit.getWorld(arenaName) != null || new File(Bukkit.getWorldContainer(), arenaName).exists()
                || Files.exists(ArenaMaps.worldFolder(arenaName))) {
            msg.send(player, Msg.ARENA_WORLD_EXISTS);
            return;
        }

        String schematic = findFlag(args, "-sche");
        boolean noTeleport = hasFlag(args, "-n");

        if (schematic != null && !PluginDetector.isWorldEditPresent()) {
            msg.send(player, Msg.WORLD_EDIT_NOT_FOUND);
            return;
        }
        if (schematic != null && !SchematicManager.isValidName(schematic)) {
            msg.send(player, Msg.SCHEMATIC_INVALID_NAME, RenderContext.of(player).withText("name", schematic));
            return;
        }

        if (createArena(arenaName, schematic)) {
            msg.send(player, Msg.ARENA_CREATED, RenderContext.of(player).withText("arenaname", arenaName));
            IArena created = ArenaRegistry.byName(arenaName);
            if (created != null) ApiEvents.arenaCreated(created);
            if (noTeleport) return;
            try {
                IArena arena = ArenaRegistry.byName(arenaName);
                arena.getArenaWorld().save();
                player.setGameMode(GameMode.CREATIVE);
                player.teleport(arena.getSetupSpawn());
                player.setAllowFlight(true);
                player.setFlying(true);
                SetupSessions.enter(arena, player);
                player.openInventory(new BasicConfigurationGUI(NewBedwars.plugin.getGuiManager(), player).getInventory());
            } catch (Exception e) {
                NewBedwars.plugin.getLogger().log(Level.WARNING, "Could not finish creating arena " + arenaName, e);
                msg.send(player, Msg.ERROR_ON_CREATE);
            }
        } else {
            if (schematic != null) {
                msg.send(player, Msg.SCHEMATIC_NOT_FOUND, RenderContext.of(player).withText("name", schematic));
            } else {
                msg.send(player, Msg.ERROR_ON_CREATE);
            }
        }
    }

    private String findFlag(String[] args, String flag) {
        for (int i = 3; i < args.length - 1; i++) {
            if (args[i].equalsIgnoreCase(flag)) return args[i + 1];
        }
        return null;
    }

    private boolean hasFlag(String[] args, String flag) {
        for (int i = 3; i < args.length; i++) {
            if (args[i].equalsIgnoreCase(flag)) return true;
        }
        return false;
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        if (args.length == 4) {
            ArrayList<String> opts = new ArrayList<>();
            if (PluginDetector.isWorldEditPresent()) opts.add("-sche");
            opts.add("-n");
            return opts;
        }

        if (args.length == 5 && args[3].equalsIgnoreCase("-sche") &&
                PluginDetector.isWorldEditPresent()) {
            return SchematicManager.listSchematics();
        }

        if (args.length == 6 && args[3].equalsIgnoreCase("-sche")) {
            return Collections.singletonList("-n");
        }

        if (args.length == 5 && args[3].equalsIgnoreCase("-n") && PluginDetector.isWorldEditPresent()) {
            return Collections.singletonList("-sche");
        }
        if (args.length == 6 && args[3].equalsIgnoreCase("-n") && args[4].equalsIgnoreCase("-sche") &&
                PluginDetector.isWorldEditPresent()) {
            return SchematicManager.listSchematics();
        }
        return null;
    }

    private boolean createArena(String arenaName, String schematic) {
        try {
            boolean ok = schematic != null
                    ? worldCreator.createWorldFromSchematic(arenaName, schematic)
                    : worldCreator.createWorld(arenaName);
            if (!ok) return false;
            new Arena(arenaName, Objects.requireNonNull(Bukkit.getWorld(arenaName)));
            return true;
        } catch (Exception e) {
            NewBedwars.plugin.getLogger().log(Level.WARNING, "Could not create arena " + arenaName, e);
            return false;
        }
    }
}
