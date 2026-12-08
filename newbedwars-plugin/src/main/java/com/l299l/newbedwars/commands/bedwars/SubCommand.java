package com.l299l.newbedwars.commands.bedwars;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.config.Messages;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

public abstract class SubCommand {
    public abstract String getName();

    public String getDescription() {
        return text(null, getName(), "Description");
    }

    public abstract String getSyntax();

    public String getExample() {
        return text(null, getName(), "Example");
    }

    public String getDescription(Player viewer) {
        String localized = text(viewer, getName(), "Description");
        return localized.isEmpty() ? getDescription() : localized;
    }

    public String getExample(Player viewer) {
        String localized = text(viewer, getName(), "Example");
        return localized.isEmpty() ? getExample() : localized;
    }

    public static String key(String commandName, String part) {
        return "Cmd-" + commandName + "-" + part;
    }

    private static String text(Player viewer, String commandName, String part) {
        NewBedwars plugin = NewBedwars.plugin;
        Messages messages = plugin == null ? null : plugin.getMessages();
        if (messages == null) return "";
        String value = messages.rawText(viewer, null, key(commandName, part));
        return value == null ? "" : value;
    }

    public abstract void perform(Player player, String[] args, IArena arena);

    public abstract List<String> getSubcommandArguments(Player player, String[] args);

    public boolean isAvailable(Player player) {
        return true;
    }

    public void performConsole(CommandSender sender, String[] args) {
    }

    public List<String> getConsoleArguments(CommandSender sender, String[] args) {
        return List.of();
    }
}
