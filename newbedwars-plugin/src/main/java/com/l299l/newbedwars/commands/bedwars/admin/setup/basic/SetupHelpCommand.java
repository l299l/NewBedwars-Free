package com.l299l.newbedwars.commands.bedwars.admin.setup.basic;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.commands.bedwars.SubCommand;
import com.l299l.newbedwars.commands.bedwars.main.HelpCommand;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextRenderer;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class SetupHelpCommand extends SubCommand {
    private static final int PER_PAGE = 8;
    private final Function<IArena, List<SubCommand>> available;
    private final Function<Player, IArena> arenaOf;

    public SetupHelpCommand(Function<IArena, List<SubCommand>> available, Function<Player, IArena> arenaOf) {
        this.available = available;
        this.arenaOf = arenaOf;
    }

    @Override
    public String getName() {
        return "setupHelp";
    }

    @Override
    public String getSyntax() {
        return "/bw setupHelp (<page>) (<command>)";
    }




    @Override
    public void perform(Player player, String[] args, IArena arena) {
        Messages msg = NewBedwars.plugin.getMessages();
        List<SubCommand> commands = available.apply(arena);
        if (args.length == 1) {
            printHelp(player, msg, commands, 1);
        } else if (args.length == 2) {
            try {
                printHelp(player, msg, commands, Integer.parseInt(args[1]));
            } catch (NumberFormatException e) {
                printCommandHelp(player, msg, commands, args[1]);
            }
        } else {
            msg.sendUsage(player, getSyntax());
        }
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        if (args.length != 2) return null;
        List<String> ans = new ArrayList<>();
        IArena arena = arenaOf.apply(player);
        if (arena == null) return ans;
        List<SubCommand> commands = available.apply(arena);
        int pages = Math.max(1, (commands.size() + PER_PAGE - 1) / PER_PAGE);
        for (int i = 1; i <= pages; i++) ans.add(String.valueOf(i));
        for (SubCommand command : commands) ans.add(command.getName());
        return ans;
    }

    private void printHelp(Player player, Messages msg, List<SubCommand> commands, int page) {
        int pages = Math.max(1, (commands.size() + PER_PAGE - 1) / PER_PAGE);
        if (page < 1 || page > pages) {
            msg.send(player, Msg.HELP_INVALID_PAGE);
            return;
        }
        msg.send(player, Msg.SETUP_HELP_HEADER, RenderContext.of(player).withText("page", String.valueOf(page)).withText("pages", String.valueOf(pages)));
        int from = (page - 1) * PER_PAGE;
        for (int i = from; i < Math.min(commands.size(), from + PER_PAGE); i++) {
            player.sendMessage(HelpCommand.helpLine(msg, player, commands.get(i), Msg.HELP_LINE));
        }
        HelpCommand.sendNavigation(player, msg, page, pages, "/bw setupHelp ");
    }

    private void printCommandHelp(Player player, Messages msg, List<SubCommand> commands, String name) {
        for (SubCommand command : commands) {
            if (!command.getName().equalsIgnoreCase(name)) continue;
            RenderContext ctx = RenderContext.of(player)
                    .with("description", TextRenderer.render(command.getDescription(player), RenderContext.of(player)))
                    .with("syntax", Component.text(command.getSyntax()))
                    .with("example", Component.text(command.getExample(player)));
            msg.send(player, Msg.SETUP_HELP_COMMAND_HEADER, RenderContext.of(player).withText("command", command.getName()));
            msg.sendTemplate(player, Msg.SETUP_HELP_DESCRIPTION, ctx);
            msg.sendTemplate(player, Msg.SETUP_HELP_SYNTAX_LINE, ctx);
            msg.sendTemplate(player, Msg.SETUP_HELP_EXAMPLE_LINE, ctx);
            return;
        }
        msg.send(player, Msg.COMMAND_DOESNT_EXISTS);
    }
}
