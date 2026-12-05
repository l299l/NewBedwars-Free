package com.l299l.newbedwars.placeholder.registry;

import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.display.TeamStyles;
import com.l299l.newbedwars.text.TextRenderer;
import com.l299l.newbedwars.text.RenderContext;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

public final class TeamPlaceholders {
    private TeamPlaceholders() {
    }

    public static void registerAll(PlaceholderRegistry r) {
        r.register("teamColor", PlaceholderScope.TEAM, ctx -> TeamStyles.of(PlaceholderSupport.teamOf(ctx)).text());
        r.register("teamName", PlaceholderScope.TEAM, ctx -> Component.text(PlaceholderSupport.teamOf(ctx).getDisplayName()));
        r.register("teamColored", PlaceholderScope.TEAM, ctx -> coloredName(PlaceholderSupport.teamOf(ctx)));
        r.register("teamShort", PlaceholderScope.TEAM, ctx -> {
            Team team = PlaceholderSupport.teamOf(ctx);
            return Component.text(TeamStyles.of(team).shortOf(team.getDisplayName()));
        });
        r.register("team_hex", PlaceholderScope.TEAM, ctx -> TeamStyles.of(PlaceholderSupport.teamOf(ctx)).hex());
        r.register("teamGlobalName", PlaceholderScope.TEAM, ctx -> TextRenderer.render(TeamStyles.of(PlaceholderSupport.teamOf(ctx)).nameTemplate(), ctx));
        r.register("team_players", PlaceholderScope.TEAM, ctx -> PlaceholderSupport.teamOf(ctx).getPlayers().size());
        r.register("team_players_alive", PlaceholderScope.TEAM, ctx -> alivePlayers(ctx));
    }

    private static Component alivePlayers(RenderContext ctx) {
        Team team = PlaceholderSupport.teamOf(ctx);
        IArena arena = ctx.arena();
        int count = 0;
        for (Player player : team.getPlayers()) {
            if (arena == null || !arena.getSpectators().contains(player)) count++;
        }
        return Component.text(count);
    }

    private static Component coloredName(Team team) {
        return TeamStyles.of(team).name(team.getDisplayName());
    }
}
