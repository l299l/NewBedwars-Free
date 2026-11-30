package com.l299l.newbedwars.placeholder.registry;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.text.TextRenderer;
import com.l299l.newbedwars.utils.TimeUtils;
import net.kyori.adventure.text.Component;

public final class ArenaPlaceholders {
    private ArenaPlaceholders() {
    }

    public static void registerAll(PlaceholderRegistry r) {
        r.register("arena", PlaceholderScope.ARENA, ctx -> Component.text(ctx.arena().getArenaName()));
        r.alias("map", "arena");
        r.alias("arena_name", "arena");
        r.register("players", PlaceholderScope.ARENA, ctx -> ctx.arena().getActivePlayerCount());
        r.register("maxPlayers", PlaceholderScope.ARENA, ctx -> ctx.arena().getMaxPlayers());
        r.register("minPlayers", PlaceholderScope.ARENA, ctx -> ctx.arena().getMinPlayers());
        r.register("phase", PlaceholderScope.ARENA, ctx -> Component.text(String.valueOf(ctx.arena().getNextGamePhase())));
        r.register("currentPhase", PlaceholderScope.ARENA, ctx -> Component.text(String.valueOf(ctx.arena().getCurrentGamePhase())));
        r.register("phaseTime", PlaceholderScope.ARENA, ctx -> TimeUtils.formatTime(ctx.arena().getPhaseTime()));
        r.register("gameTime", PlaceholderScope.ARENA, ctx -> TimeUtils.formatTime(ctx.arena().getGameTime()));
        r.register("time", PlaceholderScope.ARENA, ctx -> TimeUtils.formatTime(ctx.arena().getPhaseTime()));
        r.register("status", PlaceholderScope.ARENA, ctx -> TextRenderer.render(statusKey(ctx.arena().status()), ctx));
    }

    private static MessageKey statusKey(GameStatus status) {
        return switch (status) {
            case waiting -> Msg.SCOREBOARD_STATUS_WAITING;
            case starting -> Msg.SCOREBOARD_STATUS_STARTING;
            case playing -> Msg.SCOREBOARD_STATUS_PLAYING;
            case ending -> Msg.SCOREBOARD_STATUS_ENDING;
            case restarting -> Msg.SCOREBOARD_STATUS_RESTARTING;
        };
    }
}
