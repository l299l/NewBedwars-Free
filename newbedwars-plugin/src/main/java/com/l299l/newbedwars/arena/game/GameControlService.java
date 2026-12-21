package com.l299l.newbedwars.arena.game;

import com.l299l.newbedwars.arena.shops.Upgrade;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.api.maintenance.MaintenanceResult.Code;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.maintenance.ArenaMaintenanceService;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.api.events.GameStartingEvent;
import com.l299l.newbedwars.arena.player.GamePlayer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import com.l299l.newbedwars.text.ChatTags;
import com.l299l.newbedwars.world.template.ArenaResetPipeline;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.BiFunction;

public final class GameControlService {
    public static final int MAX_BROADCAST_LENGTH = 256;
    public static final int MAX_PHASE_SECONDS = 86400;
    public static final int MAX_COUNTDOWN_SECONDS = 3600;

    public enum Action { START, FORCE_START, STOP, FORCE_STOP, NEXT_PHASE }

    public record Outcome(Code code, String key, String arena, Map<String, Component> values) {
        public Outcome(Code code, MessageKey key, String arena, Map<String, Component> values) {
            this(code, key.name(), arena, values);
        }

        public boolean success() {
            return code == Code.OK;
        }

        public RenderContext context(RenderContext base) {
            RenderContext ctx = base;
            for (Map.Entry<String, Component> e : values.entrySet()) ctx = ctx.with(e.getKey(), e.getValue());
            return ctx;
        }
    }

    private GameControlService() {}

    private static Outcome outcome(Code code, MessageKey key, String arena, Map<String, Component> values) {
        return new Outcome(code, key.name(), arena, values);
    }

    public static Outcome run(String arenaName, Action action, String actor) {
        IArena arena = arenaName == null ? null : ArenaRegistry.find(arenaName);
        if (arena == null) return outcome(Code.NOT_FOUND, Msg.ARENA_NOT_EXISTS, arenaName, Map.of("arenaname", Component.text(String.valueOf(arenaName))));
        return run(arena, action, actor);
    }

    public static Outcome run(IArena arena, Action action, String actor) {
        String name = arena.getArenaName();
        String adminName = actor == null ? "" : actor;
        GameStatus status = arena.status();
        switch (action) {
            case FORCE_START -> {
                if (status != GameStatus.starting && status != GameStatus.waiting) return outcome(Code.NOT_READY, Msg.GAME_NOT_WAITING, name, Map.of());
                if (arena.vetoStart(true, GameStartingEvent.Stage.START)) return outcome(Code.FAILED, Msg.ADMIN_ACTION_CANCELLED, name, Map.of());
                arena.broadcast(Msg.ADMIN_FORCED_START, viewer -> RenderContext.named(viewer, actor).withText("admin", adminName));
                arena.start();
                return outcome(Code.OK, Msg.ADMIN_FORCED_START, name, Map.of("admin", Component.text(adminName)));
            }
            case START -> {
                if (status != GameStatus.waiting) return outcome(Code.NOT_READY, Msg.GAME_NOT_WAITING, name, Map.of());
                if (arena.vetoStart(true, GameStartingEvent.Stage.COUNTDOWN)) return outcome(Code.FAILED, Msg.ADMIN_ACTION_CANCELLED, name, Map.of());
                arena.broadcast(Msg.ADMIN_FORCED_START, viewer -> RenderContext.named(viewer, actor).withText("admin", adminName));
                arena.setArenaStarting();
                return outcome(Code.OK, Msg.ADMIN_FORCED_START, name, Map.of("admin", Component.text(adminName)));
            }
            case STOP -> {
                if (status != GameStatus.playing) return outcome(Code.NOT_READY, Msg.GAME_NOT_IN_PROGRESS, name, Map.of());
                arena.endGameByAdmin();
                return outcome(Code.OK, Msg.GAME_DRAW, name, Map.of());
            }
            case FORCE_STOP -> {
                if (!canForceStop(arena, status)) return outcome(Code.BUSY, Msg.ARENA_BUSY, name, Map.of("arenaname", Component.text(name)));
                arena.broadcast(Msg.ADMIN_STOPPED_GAME, viewer -> RenderContext.named(viewer, actor).withText("admin", adminName));
                arena.stop();
                return outcome(Code.OK, Msg.ADMIN_STOPPED_GAME, name, Map.of("admin", Component.text(adminName)));
            }
            default -> {
                if (status != GameStatus.playing) return outcome(Code.NOT_READY, Msg.GAME_NOT_IN_PROGRESS, name, Map.of());
                String next = arena.getNextGamePhase();
                if (next == null || next.isEmpty()) return outcome(Code.ALREADY_DONE, Msg.ALREADY_LAST_PHASE, name, Map.of());
                arena.advancePhase();
                return outcome(Code.OK, Msg.PHASE_ADVANCED_TO, name, Map.of("phase", Component.text(next)));
            }
        }
    }

    private static boolean canForceStop(IArena arena, GameStatus status) {
        if (!arena.isEnabled() || status == null || status == GameStatus.restarting) return false;
        String name = arena.getArenaName();
        return !ArenaMaintenanceService.inFlight(name) && !ArenaResetPipeline.isCopying(name);
    }

    private static Outcome teamAction(String arenaName, String teamName, BiFunction<IArena, Team, Outcome> action) {
        IArena arena = arenaName == null ? null : ArenaRegistry.find(arenaName);
        if (arena == null) return outcome(Code.NOT_FOUND, Msg.ARENA_NOT_EXISTS, arenaName, Map.of("arenaname", Component.text(String.valueOf(arenaName))));
        if (arena.status() != GameStatus.playing) return outcome(Code.NOT_READY, Msg.GAME_NOT_IN_PROGRESS, arena.getArenaName(), Map.of());
        Team team = findTeam(arena, teamName);
        if (team == null) return outcome(Code.NOT_FOUND, Msg.TEAM_NOT_FOUND, arena.getArenaName(), Map.of());
        return action.apply(arena, team);
    }

    private static Team findTeam(IArena arena, String teamName) {
        Team team = teamName == null ? null : arena.getTeam(teamName);
        if (team == null) {
            for (Team candidate : arena.getTeams().values()) {
                if (candidate.getName().equalsIgnoreCase(String.valueOf(teamName))) team = candidate;
            }
        }
        return team;
    }

    private static Outcome playingArena(String arenaName, Function<IArena, Outcome> action) {
        IArena arena = arenaName == null ? null : ArenaRegistry.find(arenaName);
        if (arena == null) return outcome(Code.NOT_FOUND, Msg.ARENA_NOT_EXISTS, arenaName, Map.of("arenaname", Component.text(String.valueOf(arenaName))));
        if (arena.status() != GameStatus.playing) return outcome(Code.NOT_READY, Msg.GAME_NOT_IN_PROGRESS, arena.getArenaName(), Map.of());
        return action.apply(arena);
    }

    private static String playerName(IArena arena, UUID id) {
        GamePlayer gp = id == null ? null : arena.getPlayer(id);
        if (gp == null && id != null) {
            for (GamePlayer finished : arena.getFinishedPlayers()) {
                if (id.equals(finished.getPlayer().getUniqueId())) gp = finished;
            }
        }
        if (gp != null) return gp.getPlayer().getName();
        String name = id == null ? null : Bukkit.getOfflinePlayer(id).getName();
        return name != null ? name : String.valueOf(id);
    }

    private static boolean isFinished(IArena arena, UUID id) {
        for (GamePlayer finished : arena.getFinishedPlayers()) {
            if (finished.getPlayer().getUniqueId().equals(id)) return true;
        }
        return false;
    }

    private static Map<String, Component> playerValues(IArena arena, UUID id, String actor) {
        Map<String, Component> values = new LinkedHashMap<>();
        values.put("admin", Component.text(actor == null ? "" : actor));
        values.put("player", Component.text(playerName(arena, id)));
        return values;
    }

    private static Map<String, Component> teamValues(Team team, String actor) {
        Map<String, Component> values = new LinkedHashMap<>();
        values.put("admin", Component.text(actor == null ? "" : actor));
        values.put("team", team.coloredName());
        return values;
    }

    public static Outcome destroyBed(String arenaName, String teamName, String actor) {
        return teamAction(arenaName, teamName, (arena, team) -> {
            if (team.getTeamBed() == null || team.isBedDestroyed()) {
                return outcome(Code.ALREADY_DONE, Msg.ADMIN_BED_ALREADY_DESTROYED, arena.getArenaName(), teamValues(team, actor));
            }
            if (!arena.destroyBed(team)) return outcome(Code.FAILED, Msg.ADMIN_ACTION_CANCELLED, arena.getArenaName(), Map.of());
            return outcome(Code.OK, Msg.ADMIN_DESTROYED_BED, arena.getArenaName(), teamValues(team, actor));
        });
    }

    public static Outcome eliminateTeam(String arenaName, String teamName, String actor) {
        return teamAction(arenaName, teamName, (arena, team) -> {
            if (!team.isAlive()) return outcome(Code.ALREADY_DONE, Msg.ADMIN_TEAM_ALREADY_OUT, arena.getArenaName(), teamValues(team, actor));
            if (!arena.eliminateTeam(team)) return outcome(Code.FAILED, Msg.ADMIN_ACTION_CANCELLED, arena.getArenaName(), Map.of());
            return outcome(Code.OK, Msg.ADMIN_ELIMINATED_TEAM, arena.getArenaName(), teamValues(team, actor));
        });
    }

    public static Outcome setUpgradeLevel(String arenaName, String teamName, String upgradeName, int level, String actor) {
        return teamAction(arenaName, teamName, (arena, team) -> {
            Map<String, Component> values = teamValues(team, actor);
            values.put("upgrade", Component.text(String.valueOf(upgradeName)));
            values.put("level", Component.text(String.valueOf(level)));
            Upgrade upgrade = null;
            try {
                if (upgradeName != null) upgrade = Upgrade.valueOf(upgradeName);
            } catch (IllegalArgumentException ignored) {
            }
            if (upgrade == null || team.getTeamUpgrades() == null) {
                return outcome(Code.NOT_FOUND, Msg.ADMIN_UPGRADE_NOT_FOUND, arena.getArenaName(), values);
            }
            values.put("upgrade", Component.text(upgrade.name()));
            int max = upgrade.maxLevel;
            values.put("max", Component.text(String.valueOf(max)));
            if (level < 0 || level > max) return outcome(Code.INVALID_NAME, Msg.ADMIN_UPGRADE_LEVEL_INVALID, arena.getArenaName(), values);
            if (!team.getTeamUpgrades().setLevel(upgrade, level)) {
                return outcome(Code.INVALID_NAME, Msg.ADMIN_UPGRADE_CANNOT_LOWER, arena.getArenaName(), values);
            }
            return outcome(Code.OK, Msg.ADMIN_SET_UPGRADE, arena.getArenaName(), values);
        });
    }

    public static Outcome setArmorTrim(String arenaName, String teamName, ArmorTrim trim, String actor) {
        return teamAction(arenaName, teamName, (arena, team) -> {
            if (trim == null) return outcome(Code.INVALID_NAME, Msg.ADMIN_ARMOR_TRIM_INVALID, arena.getArenaName(), teamValues(team, actor));
            team.setArmorTrimOverride(trim);
            return outcome(Code.OK, Msg.ADMIN_SET_ARMOR_TRIM, arena.getArenaName(), teamValues(team, actor));
        });
    }

    public static Outcome clearArmorTrim(String arenaName, String teamName, String actor) {
        return teamAction(arenaName, teamName, (arena, team) -> {
            team.clearArmorTrimOverride();
            return outcome(Code.OK, Msg.ADMIN_CLEARED_ARMOR_TRIM, arena.getArenaName(), teamValues(team, actor));
        });
    }

    public static Outcome broadcast(String arenaName, String actor, String message) {
        IArena arena = arenaName == null ? null : ArenaRegistry.find(arenaName);
        if (arena == null) return outcome(Code.NOT_FOUND, Msg.ARENA_NOT_EXISTS, arenaName, Map.of("arenaname", Component.text(String.valueOf(arenaName))));
        return broadcast(arena, actor, message);
    }

    public static Outcome broadcast(IArena arena, String actor, String message) {
        String text = message == null ? "" : message.trim();
        if (text.isEmpty() || text.length() > MAX_BROADCAST_LENGTH) {
            return outcome(Code.INVALID_NAME, Msg.ADMIN_BROADCAST_INVALID, arena.getArenaName(),
                    Map.of("max", Component.text(String.valueOf(MAX_BROADCAST_LENGTH))));
        }
        Map<String, Component> replacements = new LinkedHashMap<>();
        replacements.put("admin", Component.text(actor == null ? "" : actor));
        Component body = ChatTags.parseBody(text);
        replacements.put("message", body);
        arena.broadcast(Msg.ADMIN_BROADCAST, viewer -> RenderContext.named(viewer, actor).withText("admin", actor == null ? "" : actor).with("message", body));
        return outcome(Code.OK, Msg.ADMIN_BROADCAST, arena.getArenaName(), replacements);
    }

    public static Outcome endGame(String arenaName, String winnerTeam, String actor) {
        return playingArena(arenaName, arena -> {
            if (winnerTeam == null) {
                arena.endGameByAdmin();
                return outcome(Code.OK, Msg.GAME_DRAW, arena.getArenaName(), Map.of());
            }
            Team team = findTeam(arena, winnerTeam);
            if (team == null) return outcome(Code.NOT_FOUND, Msg.TEAM_NOT_FOUND, arena.getArenaName(), Map.of());
            arena.endGameWithWinner(team);
            return outcome(Code.OK, Msg.GAME_ENDED, arena.getArenaName(), teamValues(team, actor));
        });
    }

    public static Outcome setPlayerTeam(String arenaName, UUID player, String teamName, String actor) {
        return playingArena(arenaName, arena -> {
            Map<String, Component> values = playerValues(arena, player, actor);
            GamePlayer gp = player == null ? null : arena.getPlayer(player);
            if (gp == null) {
                return isFinished(arena, player)
                        ? outcome(Code.NOT_READY, Msg.ADMIN_PLAYER_ALREADY_OUT, arena.getArenaName(), values)
                        : outcome(Code.NOT_FOUND, Msg.ADMIN_PLAYER_NOT_IN_GAME, arena.getArenaName(), values);
            }
            Team team = findTeam(arena, teamName);
            if (team == null) return outcome(Code.NOT_FOUND, Msg.TEAM_NOT_FOUND, arena.getArenaName(), values);
            values.put("team", team.coloredName());
            if (gp.getTeam() == team) return outcome(Code.ALREADY_DONE, Msg.ADMIN_PLAYER_ALREADY_IN_TEAM, arena.getArenaName(), values);
            if (!team.isAlive()) return outcome(Code.NOT_READY, Msg.ADMIN_TEAM_NOT_IN_GAME, arena.getArenaName(), values);
            if (!arena.movePlayerToTeam(gp.getPlayer(), team)) return outcome(Code.NOT_READY, Msg.ADMIN_PLAYER_NOT_IN_GAME, arena.getArenaName(), values);
            return outcome(Code.OK, Msg.ADMIN_SET_PLAYER_TEAM, arena.getArenaName(), values);
        });
    }

    public static Outcome eliminatePlayer(String arenaName, UUID player, String actor) {
        return playingArena(arenaName, arena -> {
            Map<String, Component> values = playerValues(arena, player, actor);
            if (player == null || arena.getPlayer(player) == null) {
                return isFinished(arena, player)
                        ? outcome(Code.ALREADY_DONE, Msg.ADMIN_PLAYER_ALREADY_OUT, arena.getArenaName(), values)
                        : outcome(Code.NOT_FOUND, Msg.ADMIN_PLAYER_NOT_IN_GAME, arena.getArenaName(), values);
            }
            if (!arena.eliminatePlayer(player)) return outcome(Code.NOT_READY, Msg.ADMIN_PLAYER_NOT_IN_GAME, arena.getArenaName(), values);
            return outcome(Code.OK, Msg.ADMIN_ELIMINATED_PLAYER, arena.getArenaName(), values);
        });
    }

    public static Outcome respawnPlayer(String arenaName, UUID player, String actor) {
        return playingArena(arenaName, arena -> {
            Map<String, Component> values = playerValues(arena, player, actor);
            GamePlayer gp = player == null ? null : arena.getPlayer(player);
            if (gp == null) {
                return isFinished(arena, player)
                        ? outcome(Code.NOT_READY, Msg.ADMIN_PLAYER_ALREADY_OUT, arena.getArenaName(), values)
                        : outcome(Code.NOT_FOUND, Msg.ADMIN_PLAYER_NOT_IN_GAME, arena.getArenaName(), values);
            }
            if (!arena.respawnNow(gp.getPlayer())) return outcome(Code.NOT_READY, Msg.ADMIN_PLAYER_NOT_RESPAWNING, arena.getArenaName(), values);
            return outcome(Code.OK, Msg.ADMIN_RESPAWNED_PLAYER, arena.getArenaName(), values);
        });
    }

    public static Outcome setPhaseTime(String arenaName, int seconds, String actor) {
        return playingArena(arenaName, arena -> {
            if (seconds < 1 || seconds > MAX_PHASE_SECONDS) {
                return outcome(Code.INVALID_NAME, Msg.ADMIN_TIME_INVALID, arena.getArenaName(), Map.of("max", Component.text(String.valueOf(MAX_PHASE_SECONDS))));
            }
            if (!arena.hasPhaseTimer()) {
                String next = arena.getNextGamePhase();
                return next == null || next.isEmpty()
                        ? outcome(Code.ALREADY_DONE, Msg.ALREADY_LAST_PHASE, arena.getArenaName(), Map.of())
                        : outcome(Code.NOT_READY, Msg.GAME_NOT_IN_PROGRESS, arena.getArenaName(), Map.of());
            }
            arena.setPhaseTimeLeft(seconds);
            return outcome(Code.OK, Msg.ADMIN_SET_PHASE_TIME, arena.getArenaName(), Map.of("time", Component.text(String.valueOf(seconds))));
        });
    }

    public static Outcome setCountdown(String arenaName, int seconds, String actor) {
        IArena arena = arenaName == null ? null : ArenaRegistry.find(arenaName);
        if (arena == null) return outcome(Code.NOT_FOUND, Msg.ARENA_NOT_EXISTS, arenaName, Map.of("arenaname", Component.text(String.valueOf(arenaName))));
        if (arena.status() != GameStatus.starting) return outcome(Code.NOT_READY, Msg.ADMIN_COUNTDOWN_NOT_RUNNING, arena.getArenaName(), Map.of());
        if (seconds < 1 || seconds > MAX_COUNTDOWN_SECONDS) {
            return outcome(Code.INVALID_NAME, Msg.ADMIN_TIME_INVALID, arena.getArenaName(), Map.of("max", Component.text(String.valueOf(MAX_COUNTDOWN_SECONDS))));
        }
        if (!arena.setCountdown(seconds)) return outcome(Code.NOT_READY, Msg.ADMIN_COUNTDOWN_NOT_RUNNING, arena.getArenaName(), Map.of());
        return outcome(Code.OK, Msg.ADMIN_SET_COUNTDOWN, arena.getArenaName(), Map.of("time", Component.text(String.valueOf(seconds))));
    }

    public static Outcome forfeitRejoin(String arenaName, UUID player, String actor) {
        IArena arena = arenaName == null ? null : ArenaRegistry.find(arenaName);
        if (arena == null) return outcome(Code.NOT_FOUND, Msg.ARENA_NOT_EXISTS, arenaName, Map.of("arenaname", Component.text(String.valueOf(arenaName))));
        Map<String, Component> values = playerValues(arena, player, actor);
        if (player == null || !arena.getRejoinSlots().containsKey(player) || !arena.forfeitRejoinSlot(player)) {
            return outcome(Code.NOT_FOUND, Msg.ADMIN_NO_REJOIN_SLOT, arena.getArenaName(), values);
        }
        return outcome(Code.OK, Msg.ADMIN_FORFEITED_REJOIN, arena.getArenaName(), values);
    }
}
