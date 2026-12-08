package com.l299l.newbedwars.npc;

import com.l299l.newbedwars.common.protocol.payload.TargetKind;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.join.ArenaJoinService;
import com.l299l.newbedwars.network.NetworkManager;
import com.l299l.newbedwars.network.RemoteArena;
import com.l299l.newbedwars.network.RemoteArenaRegistry;
import com.l299l.newbedwars.text.LangTokens;
import com.l299l.newbedwars.text.RenderContext;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public final class NpcHologramText {
    private NpcHologramText() {}

    public static RenderContext replacements(JoinNpcAction action, Collection<IArena> arenas) {
        List<IArena> matched = arenas.stream()
                .filter(a -> a.isEnabled())
                .filter(action::matches)
                .toList();
        int playing = 0;
        int waiting = 0;
        int free = 0;
        for (IArena a : matched) {
            GameStatus status = a.status();
            if (status == GameStatus.playing || status == GameStatus.ending) {
                playing += a.getActivePlayerCount();
            } else if (status == GameStatus.waiting || status == GameStatus.starting) {
                waiting += a.getActivePlayerCount();
                if (ArenaJoinService.freeSlots(a) > 0) free++;
            }
        }
        IArena shown;
        if (action.getType() == JoinNpcAction.Type.ARENA) {
            shown = arenas.stream().filter(action::matches).findFirst().orElse(null);
        } else {
            shown = ArenaJoinService.findBest(matched, a -> true, 1);
        }

        RenderContext r = RenderContext.server();
        r = r.withText("group", action.getTarget() != null ? action.getTarget() : "*");
        r = r.withText("arena", shown != null ? shown.getArenaName()
                : action.getType() == JoinNpcAction.Type.ARENA ? action.getTarget() : "-");
        r = r.withText("playing", String.valueOf(playing));
        r = r.withText("waiting", String.valueOf(waiting));
        r = r.withText("arenas_free", String.valueOf(free));
        r = r.withText("players", shown != null ? String.valueOf(shown.getActivePlayerCount()) : "0");
        r = r.withText("max", shown != null ? String.valueOf(shown.getMaxPlayers()) : "0");
        r = r.with("status", shown != null ? statusName(shown) : "-");
        return r;
    }

    private static String statusName(IArena arena) {
        if (!arena.isEnabled()) return statusText("Disabled");
        return statusText(arena.status().name());
    }

    private static String statusText(String state) {
        return LangTokens.lookup(null, Msg.GUI_STATUS.name() + Character.toUpperCase(state.charAt(0)) + state.substring(1).toLowerCase());
    }

    public static RenderContext remoteReplacements(JoinNpcAction action, RemoteArenaRegistry registry) {
        TargetKind kind = switch (action.getType()) {
            case ARENA -> TargetKind.ARENA;
            default -> action.getTarget() == null
                    ? TargetKind.ANY
                    : TargetKind.GROUP;
        };
        List<RemoteArena> matched = kind == TargetKind.ARENA
                ? registry.resolveEntry(action.getTarget())
                : registry.matching(kind, action.getTarget());
        Map<String, Integer> totals = NetworkManager.totals(matched);
        RemoteArena shown = kind == TargetKind.ARENA
                ? (matched.isEmpty() ? null : matched.get(0))
                : RemoteArenaRegistry.best(matched, 1);
        RenderContext r = RenderContext.server();
        r = r.withText("group", action.getTarget() != null ? action.getTarget() : "*");
        r = r.withText("arena", shown != null ? shown.getName()
                : kind == TargetKind.ARENA ? action.getTarget() : "-");
        r = r.withText("playing", String.valueOf(totals.get("playing")));
        r = r.withText("waiting", String.valueOf(totals.get("waiting")));
        r = r.withText("arenas_free", String.valueOf(totals.get("free")));
        r = r.withText("players", shown != null ? String.valueOf(shown.getPlayerCount()) : "0");
        r = r.withText("max", shown != null ? String.valueOf(shown.getMaxPlayers()) : "0");
        r = r.with("status", shown == null ? "-" : statusText(shown.info().state == null ? "Disabled" : shown.info().state.name()));
        return r;
    }
}
