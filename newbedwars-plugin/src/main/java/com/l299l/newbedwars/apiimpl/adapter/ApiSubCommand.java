package com.l299l.newbedwars.apiimpl.adapter;

import com.l299l.newbedwars.apiimpl.view.ApiArena;
import com.l299l.newbedwars.api.command.AddonCommand;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.commands.bedwars.SubCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.List;

public final class ApiSubCommand extends SubCommand {
    private final Plugin owner;
    private final AddonCommand command;
    private final String name;

    public ApiSubCommand(Plugin owner, AddonCommand command) {
        this.owner = owner;
        this.command = command;
        this.name = command.getName();
    }

    private String key() {
        return "command " + name;
    }

    public String getPermission() {
        return AddonGuard.call(owner, key(), command::permission, null);
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getDescription() {
        return AddonGuard.call(owner, key(), command::getDescription, "");
    }

    @Override
    public String getSyntax() {
        return AddonGuard.call(owner, key(), command::getSyntax, "");
    }

    @Override
    public String getExample() {
        return AddonGuard.call(owner, key(), command::getExample, "");
    }

    @Override
    public void perform(Player player, String[] args, IArena arena) {
        AddonGuard.run(owner, key(), () -> command.perform(player, args, arena == null ? null : new ApiArena(arena)));
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        return AddonGuard.call(owner, key(), () -> command.tabComplete(player, args), List.of());
    }

    @Override
    public void performConsole(CommandSender sender, String[] args) {
        AddonGuard.run(owner, key(), () -> command.performConsole(sender, args));
    }

    @Override
    public List<String> getConsoleArguments(CommandSender sender, String[] args) {
        return AddonGuard.call(owner, key(), () -> command.tabCompleteConsole(sender, args), List.of());
    }

}
