package com.l299l.newbedwars.tablist;

import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.arena.team.TeamSelectorManager;
import com.l299l.newbedwars.display.DisplayText;
import com.l299l.newbedwars.text.RenderContext;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public final class TablistRenderer {
    private TablistRenderer() {
    }

    public static Component join(List<String> lines, Player viewer, IArena arena, Player target) {
        if (lines == null || lines.isEmpty()) return Component.empty();
        List<Component> rendered = new ArrayList<>(lines.size());
        for (String line : lines) rendered.add(render(line, viewer, arena, target));
        return DisplayText.join(rendered);
    }

    public static Team teamOf(IArena arena, Player target) {
        if (arena == null || target == null) return null;
        Team team = arena.getTeam(target);
        return team != null ? team : pickedTeam(arena, target);
    }

    private static Team pickedTeam(IArena arena, Player target) {
        TeamSelectorManager selector = TeamSelectorManager.get();
        if (selector == null || !selector.enabled(arena)) return null;
        GameStatus status = arena.status();
        if (status != GameStatus.waiting && status != GameStatus.starting) return null;
        String picked = selector.pickedTeam(target, arena);
        return picked == null || arena.getTeams() == null ? null : arena.getTeams().get(picked);
    }

    public static RenderContext context(Player viewer, IArena arena, Player target) {
        RenderContext ctx = target == null ? RenderContext.about(viewer, null)
                : target.equals(viewer) ? RenderContext.of(viewer) : RenderContext.about(viewer, target);
        if (arena == null) return ctx;
        ctx = ctx.arena(arena);
        Team team = teamOf(arena, target);
        return team == null ? ctx : ctx.team(team);
    }

    public static Component render(String template, Player viewer, IArena arena, Player target) {
        if (template == null) return Component.empty();
        return DisplayText.render(template, context(viewer, arena, target));
    }
}
