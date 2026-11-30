package com.l299l.newbedwars.placeholder.registry;

import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.NewBedwars;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

public final class PlayerPlaceholders {
    private PlayerPlaceholders() {
    }

    public static void registerAll(PlaceholderRegistry r) {
        r.register("player", PlaceholderScope.PLAYER, ctx -> Component.text(ctx.subjectPlayer().getName()));
        r.register("player.stats.kills", PlaceholderScope.PLAYER, ctx -> kills(PlaceholderSupport.gamePlayer(ctx), 0));
        r.register("player.stats.final_kills", PlaceholderScope.PLAYER, ctx -> kills(PlaceholderSupport.gamePlayer(ctx), 1));
        r.register("player.stats.beds_broken", PlaceholderScope.PLAYER, ctx -> kills(PlaceholderSupport.gamePlayer(ctx), 2));
        r.register("kills", PlaceholderScope.ARENA, ctx -> kills(PlaceholderSupport.gamePlayer(ctx), 0));
        r.register("finalKills", PlaceholderScope.ARENA, ctx -> kills(PlaceholderSupport.gamePlayer(ctx), 1));
        r.register("bedsBroken", PlaceholderScope.ARENA, ctx -> kills(PlaceholderSupport.gamePlayer(ctx), 2));
        r.register("ping", PlaceholderScope.PLAYER, ctx -> ctx.subjectPlayer().getPing());
        r.register("health", PlaceholderScope.PLAYER, ctx -> Math.round(ctx.subjectPlayer().getHealth()));
        r.register("language", PlaceholderScope.PLAYER, ctx -> {
            if (ctx.language() != null) return ctx.language();
            Player viewer = ctx.viewer() != null ? ctx.viewer() : ctx.subjectPlayer();
            NewBedwars plugin = NewBedwars.plugin;
            return plugin == null || plugin.getMessages() == null ? "en" : plugin.getMessages().languageCode(viewer);
        });
    }

    private static int kills(GamePlayer gp, int kind) {
        if (gp == null) return 0;
        return switch (kind) {
            case 0 -> gp.getKills();
            case 1 -> gp.getFinalKills();
            default -> gp.getBedsBroken();
        };
    }
}
