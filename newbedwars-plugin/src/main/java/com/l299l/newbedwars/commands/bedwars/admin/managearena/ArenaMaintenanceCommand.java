package com.l299l.newbedwars.commands.bedwars.admin.managearena;

import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.maintenance.ArenaMaintenanceService;
import com.l299l.newbedwars.arena.maintenance.ArenaMaintenanceService.Outcome;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import com.l299l.newbedwars.commands.bedwars.admin.ArenaCommand;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

public class ArenaMaintenanceCommand extends BwCommand {
    public enum Action {
        BACKUP("backup", 3, 3, "/bw arena backup <arenaName>"),
        BACKUPS("backups", 3, 3, "/bw arena backups <arenaName>"),
        RESTORE("restore", 3, 4, "/bw arena restore <arenaName> [backupId]"),
        EXPORT("export", 3, 3, "/bw arena export <arenaName>"),
        IMPORT("import", 3, 3, "/bw arena import <fileName>"),
        COPY("copy", 4, 4, "/bw arena copy <arenaName> <newArenaName>"),
        RESETMAP("resetmap", 3, 3, "/bw arena resetmap <arenaName>");

        final String command;
        final int minArgs;
        final int maxArgs;
        final String syntax;

        Action(String command, int minArgs, int maxArgs, String syntax) {
            this.command = command;
            this.minArgs = minArgs;
            this.maxArgs = maxArgs;
            this.syntax = syntax;
        }
    }

    private final Action action;

    public ArenaMaintenanceCommand(Action action) {
        this.action = action;
    }

    @Override
    public String getName() {
        return action.command;
    }

    @Override
    public String getSyntax() {
        return action.syntax;
    }

    @Override
    public void perform(Player player, String[] args, IArena old) {
        if (!ArenaCommand.canUse(player, action.command)) {
            msg.send(player, Msg.NO_PERMISSIONS);
            return;
        }
        if (args.length < action.minArgs || args.length > action.maxArgs) {
            usage(player);
            return;
        }
        String target = args[2];
        switch (action) {
            case IMPORT -> reply(player, ArenaMaintenanceService.importArena(target));
            case BACKUP -> reply(player, ArenaMaintenanceService.backup(target));
            case BACKUPS -> list(player, target);
            case RESTORE -> reply(player, ArenaMaintenanceService.restore(target, args.length == 4 ? args[3] : null));
            case EXPORT -> reply(player, ArenaMaintenanceService.export(target));
            case COPY -> reply(player, ArenaMaintenanceService.copy(target, args[3]));
            case RESETMAP -> reply(player, ArenaMaintenanceService.resetMap(target));
        }
    }

    private void reply(Player player, CompletableFuture<Outcome> result) {
        result.thenAccept(outcome -> reply(player, outcome));
    }

    private void reply(Player player, Outcome outcome) {
        msg.sendTemplate(player, outcome.key(), outcome.context(RenderContext.of(player)));
    }

    private void list(Player player, String arenaName) {
        IArena arena = ArenaRegistry.byName(arenaName);
        if (arena == null) {
            msg.send(player, Msg.ARENA_NOT_EXISTS);
            return;
        }
        String name = arena.getArenaName();
        try {
            List<ArenaMaintenanceService.Backup> backups = ArenaMaintenanceService.backups(name);
            if (backups.isEmpty()) {
                msg.send(player, Msg.BACKUP_LIST_EMPTY, RenderContext.of(player).withText("arenaname", name));
                return;
            }
            msg.send(player, Msg.BACKUP_LIST_HEADER, RenderContext.of(player).withText("arenaname", name));
            for (ArenaMaintenanceService.Backup b : backups) {
                msg.send(player, Msg.BACKUP_LIST_ENTRY, RenderContext.of(player).withText("id", b.id()).withText("parts", (b.hasArenaFile() ? "arena" : "") + (b.hasArenaFile() && b.hasMap() ? " + " : "")
                                + (b.hasMap() ? "map" : "")));
            }
        } catch (IOException e) {
            msg.send(player, Msg.BACKUP_FAILED, RenderContext.of(player).withText("arenaname", name).withText("info", String.valueOf(e.getMessage())));
        }
    }

    void doImport(Player player, String fileName) {
        reply(player, ArenaMaintenanceService.importArena(fileName));
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        if (args.length == 3) {
            if (action == Action.IMPORT) return ArenaMaintenanceService.exportFiles();
            return new ArrayList<>(ArenaRegistry.names());
        }
        if (args.length == 4 && action == Action.COPY) {
            return List.of(args[2] + "2");
        }
        if (args.length == 4 && action == Action.RESTORE && ArenaRegistry.contains(args[2])) {
            try {
                return new ArrayList<>(ArenaMaintenanceService.backupIds(args[2]));
            } catch (IOException e) {
                NewBedwars.plugin.getLogger().log(Level.WARNING, "Could not list the backups of " + args[2], e);
            }
        }
        return null;
    }
}
