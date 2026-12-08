package com.l299l.newbedwars.commands.bedwars.admin.managearena;

import com.l299l.newbedwars.gui.GuiText;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.setup.Setup;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;

public class ListArenaCommand extends BwCommand {

    @Override
    public String getName() {
        return "list";
    }

    @Override
    public String getSyntax() {
        return "/bw arena list";
    }




    @Override
    public void perform(Player player, String[] args, IArena old) {
        Collection<IArena> arenas = ArenaRegistry.all();
        if (arenas.isEmpty()) {
            msg.send(player, Msg.ARENA_LIST_EMPTY);
            return;
        }
        msg.send(player, Msg.ARENA_LIST_HEADER, RenderContext.of(player).withText("count", String.valueOf(arenas.size())));
        for (IArena arena : arenas) {
            MessageKey statusKey = arena.isEnabled() ? Msg.ARENA_LIST_ENABLED : Msg.ARENA_LIST_DISABLED;
            Setup setup = arena.getSetupMode();
            String state = setup != null && setup != Setup.READY
                    ? setup.name().toLowerCase() : arena.status().name();
            int max = arena.getMaxPlayers();
            RenderContext ctx = RenderContext.of(player)
                    .withText("arenaname", arena.getArenaName())
                    .with("status", GuiText.key(player, statusKey))
                    .withText("state", state)
                    .withText("players", String.valueOf(arena.getPlayers().size()))
                    .withText("max", String.valueOf(max));
            player.sendMessage(msg.component(player, Msg.ARENA_LIST_ENTRY, ctx).append(msg.component(player, Msg.ARENA_LIST_DETAILS, ctx)));
            if (!arena.getLoadProblems().isEmpty()) {
                msg.send(player, Msg.ARENA_LIST_PROBLEMS, RenderContext.of(player).withText("problems", String.join("; ", arena.getLoadProblems())));
            }
        }
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        return null;
    }
}
