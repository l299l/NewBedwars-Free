package com.l299l.newbedwars.commands.bedwars.main;

import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.commands.bedwars.SubCommand;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextRenderer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class HelpCommand extends SubCommand {
    private static final int PER_PAGE = 8;

    private final Function<Player, Map<SubCommand, Boolean>> available;

    public HelpCommand(Function<Player, Map<SubCommand, Boolean>> available) {
        this.available = available;
    }

    @Override
    public String getName() {
        return "help";
    }

    @Override
    public String getSyntax() {
        return "/bw help [page]";
    }

    @Override
    public void perform(Player player, String[] args, IArena arena) {
        Messages msg = NewBedwars.plugin.getMessages();
        if (!player.hasPermission("newbedwars.bw.help") && !player.isOp()) {
            msg.send(player, Msg.NO_PERMISSIONS);
            return;
        }
        Map<SubCommand, Boolean> commands = available.apply(player);
        List<Map.Entry<SubCommand, Boolean>> entries = new ArrayList<>();
        for (Map.Entry<SubCommand, Boolean> entry : commands.entrySet()) {
            if (!entry.getKey().getName().equalsIgnoreCase("help")) entries.add(entry);
        }
        int pages = Math.max(1, (entries.size() + PER_PAGE - 1) / PER_PAGE);
        int page = 1;
        if (args.length > 1) {
            try {
                page = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                msg.send(player, Msg.HELP_INVALID_PAGE);
                return;
            }
            if (page < 1 || page > pages) {
                msg.send(player, Msg.HELP_INVALID_PAGE);
                return;
            }
        }

        msg.send(player, Msg.HELP_HEADER, RenderContext.of(player).withText("page", String.valueOf(page)).withText("pages", String.valueOf(pages)));
        int from = (page - 1) * PER_PAGE;
        for (int i = from; i < Math.min(entries.size(), from + PER_PAGE); i++) {
            SubCommand cmd = entries.get(i).getKey();
            boolean admin = entries.get(i).getValue();
            player.sendMessage(helpLine(msg, player, cmd, admin ? Msg.HELP_LINE_ADMIN : Msg.HELP_LINE));
        }
        msg.send(player, Msg.HELP_PARTY);
        sendNavigation(player, msg, page, pages);
    }

    public static Component helpLine(Messages msg, Player player, SubCommand cmd, MessageKey key) {
        RenderContext ctx = RenderContext.of(player)
                .with("description", TextRenderer.render(cmd.getDescription(player), RenderContext.of(player)))
                .with("syntax", Component.text(cmd.getSyntax()))
                .with("example", Component.text(cmd.getExample(player)));
        Component hover = msg.render(player, Msg.HELP_LINE_HOVER, ctx);
        return msg.render(player, key, ctx)
                .hoverEvent(HoverEvent.showText(hover))
                .clickEvent(ClickEvent.suggestCommand("/bw " + cmd.getName() + " "));
    }

    public static void sendNavigation(Player player, Messages msg, int page, int pages, String command) {
        if (pages == 1) return;
        RenderContext ctx = RenderContext.of(player);
        Component nav = Component.empty();
        if (page > 1) {
            nav = nav.append(msg.render(player, Msg.HELP_PREV_PAGE, ctx).clickEvent(ClickEvent.runCommand(command + (page - 1))));
        }
        if (page > 1 && page < pages) nav = nav.append(msg.render(player, Msg.HELP_NAV_SEPARATOR, ctx));
        if (page < pages) {
            nav = nav.append(msg.render(player, Msg.HELP_NEXT_PAGE, ctx).clickEvent(ClickEvent.runCommand(command + (page + 1))));
        }
        player.sendMessage(nav);
    }

    private void sendNavigation(Player player, Messages msg, int page, int pages) {
        sendNavigation(player, msg, page, pages, "/bw help ");
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        return null;
    }
}
