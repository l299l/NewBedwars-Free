package com.l299l.newbedwars.placeholder.registry;

import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.arena.team.TeamSelectorManager;
import com.l299l.newbedwars.text.RenderContext;
import org.bukkit.entity.Player;

public final class PlaceholderSupport {
    private PlaceholderSupport() {
    }

    public static Team teamOf(RenderContext ctx) {
        if (ctx.team() != null) return ctx.team();
        IArena arena = ctx.arena();
        Player subject = ctx.subjectPlayer();
        if (arena == null || subject == null) return null;
        Team team = arena.getTeam(subject);
        return team != null ? team : pickedTeam(arena, subject);
    }

    static Team pickedTeam(IArena arena, Player target) {
        TeamSelectorManager selector = TeamSelectorManager.get();
        if (selector == null || !selector.enabled(arena)) return null;
        GameStatus status = arena.status();
        if (status != GameStatus.waiting && status != GameStatus.starting) return null;
        String picked = selector.pickedTeam(target, arena);
        return picked == null || arena.getTeams() == null ? null : arena.getTeams().get(picked);
    }

    static GamePlayer gamePlayer(RenderContext ctx) {
        Player subject = ctx.subjectPlayer();
        return ctx.arena() == null || subject == null ? null : ctx.arena().getPlayer(subject.getUniqueId());
    }
}
