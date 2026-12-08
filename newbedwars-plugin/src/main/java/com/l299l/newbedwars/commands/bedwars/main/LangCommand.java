package com.l299l.newbedwars.commands.bedwars.main;

import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.Component;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import com.l299l.newbedwars.config.Languages;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextRenderer;
import com.l299l.newbedwars.player.PlayerManager;
import com.l299l.newbedwars.player.PlayerProfile;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.UUID;

public class LangCommand extends BwCommand {

    private static final long COOLDOWN_MILLIS = 2000;
    private static final Map<UUID, Long> LAST_CHANGE = new HashMap<>();

    static synchronized boolean onCooldown(UUID id, long now) {
        LAST_CHANGE.values().removeIf(t -> now - t >= COOLDOWN_MILLIS);
        Long last = LAST_CHANGE.get(id);
        if (last != null && now - last < COOLDOWN_MILLIS) return true;
        LAST_CHANGE.put(id, now);
        return false;
    }

    @Override public String getName() { return "lang"; }

    @Override
    public String getSyntax() {
        return "/bw lang <" + String.join("|", Languages.codes()) + ">";
    }

    @Override
    public void perform(Player player, String[] args, IArena arena) {
        if (!player.hasPermission("newbedwars.bw.lang") && !player.isOp()) {
            msg.send(player, Msg.NO_PERMISSIONS);
            return;
        }
        if (args.length < 2) {
            msg.send(player, Msg.LANGUAGE_LIST, RenderContext.of(player).with("languages", available(player)));
            return;
        }
        String lang = Languages.resolve(args[1]);
        if (lang == null) {
            msg.send(player, Msg.LANGUAGE_INVALID, RenderContext.of(player).with("languages", available(player)));
            return;
        }
        PlayerManager players = NewBedwars.plugin.getPlayerManager();
        PlayerProfile current = players.getPlayers().get(player.getUniqueId());
        if (current == null || !lang.equals(current.language())) {
            if (onCooldown(player.getUniqueId(), System.currentTimeMillis())) {
                msg.send(player, Msg.LANGUAGE_COOLDOWN);
                return;
            }
            players.updatePlayerLanguage(player.getName(), lang);
            players.save();
        }
        msg.send(player, Msg.LANGUAGE_CHANGED, RenderContext.of(player).withText("lang", Languages.name(lang)));
    }

    private Component available(Player player) {
        List<Component> entries = new ArrayList<>();
        for (String code : Languages.codes()) {
            RenderContext ctx = RenderContext.of(player).withText("code", code).withText("name", Languages.name(code));
            entries.add(TextRenderer.render(msg.getRaw(player, Msg.LANGUAGE_ENTRY), ctx));
        }
        return Component.join(JoinConfiguration.separator(msg.component(player, Msg.LANGUAGE_SEPARATOR, RenderContext.of(player))), entries);
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        if (args.length == 2) return Languages.completions();
        return null;
    }
}
