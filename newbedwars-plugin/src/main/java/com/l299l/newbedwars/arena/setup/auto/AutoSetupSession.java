package com.l299l.newbedwars.arena.setup.auto;

import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.setup.ArenaInfo;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.text.RenderContext;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AutoSetupSession {
    private static final Map<UUID, AutoSetupSession> SESSIONS = new ConcurrentHashMap<>();
    private static final Map<UUID, MapScanner> SCANS = new ConcurrentHashMap<>();

    public record Button(MessageKey labelKey, String command, boolean suggest) {}

    private final UUID admin;
    private final IArena arena;
    private final AreaTracker areas = new AreaTracker();
    private final Set<String> skipped = new HashSet<>();
    private SetupStep current;

    private AutoSetupSession(UUID admin, IArena arena) {
        this.admin = admin;
        this.arena = arena;
    }

    public static AutoSetupSession start(Player player, IArena arena) {
        AutoSetupSession session = new AutoSetupSession(player.getUniqueId(), arena);
        SESSIONS.put(player.getUniqueId(), session);
        return session;
    }

    public static AutoSetupSession of(Player player, IArena arena) {
        AutoSetupSession session = SESSIONS.get(player.getUniqueId());
        if (session == null) return null;
        if (session.arena != arena || !arena.getPlayersOnSetup().contains(player.getUniqueId())) {
            SESSIONS.remove(player.getUniqueId());
            return null;
        }
        return session;
    }

    public static boolean isScanning(Player player) {
        return SCANS.containsKey(player.getUniqueId());
    }

    public static void scanStarted(Player player, MapScanner scanner) {
        SCANS.put(player.getUniqueId(), scanner);
    }

    public static void scanEnded(UUID id) {
        SCANS.remove(id);
    }

    public static boolean cancel(Player player) {
        MapScanner scanner = SCANS.remove(player.getUniqueId());
        if (scanner != null) scanner.cancel();
        return SESSIONS.remove(player.getUniqueId()) != null || scanner != null;
    }

    public AreaTracker areas() {
        return areas;
    }

    public SetupStep current() {
        return current;
    }

    public SetupStep firstOpen() {
        for (SetupStep step : SetupStep.missing(arena)) {
            if (!skipped.contains(step.key())) return step;
        }
        return null;
    }

    public void prompt(Player player) {
        areas.refresh(arena);
        current = firstOpen();
        show(player);
    }

    public void afterCommand(Player player) {
        areas.refresh(arena);
        SetupStep now = firstOpen();
        if (Objects.equals(now, current)) return;
        current = now;
        show(player);
    }

    public void skip(Player player) {
        if (current != null) skipped.add(current.key());
        prompt(player);
    }

    private void show(Player player) {
        Messages msg = NewBedwars.plugin.getMessages();
        if (current == null) {
            finish(player, msg);
            return;
        }
        int left = (int) SetupStep.missing(arena).stream().filter(s -> !skipped.contains(s.key())).count();
        RenderContext ctx = RenderContext.of(player).with("team", teamLabel(current.team())).with("left", left);
        Component line = msg.render(player, "AutoSetup-Step-" + current.kind().name(), ctx);
        for (Button button : buttons(current)) {
            line = line.append(Component.space()).append(button(msg, player, button));
        }
        line = line.append(Component.space()).append(button(msg, player,
                new Button(Msg.AUTO_SETUP_BUTTON_SKIP, "/bw startAutomaticSetup skip", false)));
        player.sendMessage(line);
    }

    private void finish(Player player, Messages msg) {
        msg.sendTemplate(player, arena.canBeEnabled() ? Msg.AUTO_SETUP_FINISHED_READY : Msg.AUTO_SETUP_FINISHED_NOT_READY, RenderContext.of(player).withText("skipped", String.valueOf(skipped.size())));
        Component line = msg.render(player, Msg.AUTO_SETUP_SAVE_REMINDER, RenderContext.of(player))
                .append(Component.space())
                .append(button(msg, player, new Button(Msg.AUTO_SETUP_BUTTON_SAVE, "/bw save", false)));
        player.sendMessage(line);
        SESSIONS.remove(admin);
    }

    private Component teamLabel(String teamName) {
        if (teamName == null) return Component.empty();
        Team team = arena.getTeams().get(teamName);
        return team == null ? Component.text(teamName) : Component.text(teamName, team.textColor());
    }

    public static List<Button> buttons(SetupStep step) {
        String team = step.team();
        return switch (step.kind()) {
            case TEAMS -> List.of(new Button(Msg.AUTO_SETUP_BUTTON_CREATE_TEAM, "/bw createTeam ", true));
            case TEAM_BED -> List.of(here("/bw setTeamBed " + team));
            case TEAM_SPAWN -> List.of(here("/bw setTeamSpawn " + team));
            case TEAM_SHOP -> List.of(here("/bw setTeamShop " + team + " VILLAGER"));
            case TEAM_UPGRADES -> List.of(here("/bw setTeamUpgrades " + team + " VILLAGER"));
            case TEAM_GENERATOR -> List.of(here("/bw setGenerator BASIC " + team));
            case TEAM_BASE -> List.of(new Button(Msg.AUTO_SETUP_BUTTON_CORNER1, "/bw setTeamBasePos1 " + team, false),
                    new Button(Msg.AUTO_SETUP_BUTTON_CORNER2, "/bw setTeamBasePos2 " + team, false));
            case TEAM_PROTECTION -> List.of(new Button(Msg.AUTO_SETUP_BUTTON_CORNER1, "/bw setTeamBuildProtAreaPos1 " + team, false),
                    new Button(Msg.AUTO_SETUP_BUTTON_CORNER2, "/bw setTeamBuildProtAreaPos2 " + team, false));
            case ARENA_GENERATOR -> List.of(new Button(Msg.AUTO_SETUP_BUTTON_DIAMOND, "/bw setGenerator DIAMOND", false),
                    new Button(Msg.AUTO_SETUP_BUTTON_EMERALD, "/bw setGenerator EMERALD", false));
            case WAITING_POS1 -> List.of(here("/bw setWaitingPos1"));
            case WAITING_POS2 -> List.of(here("/bw setWaitingPos2"));
            case WAITING_SPAWN -> List.of(here("/bw setWaitingSpawn"));
            case QUICK_VOID -> List.of(here("/bw setQuickVoidY"));
        };
    }

    private static Button here(String command) {
        return new Button(Msg.AUTO_SETUP_BUTTON_HERE, command, false);
    }

    private static Component button(Messages msg, Player player, Button button) {
        Component label = msg.render(player, button.labelKey(), RenderContext.of(player));
        Component text = msg.render(player, Msg.AUTO_SETUP_BUTTON_FORMAT, RenderContext.of(player).with("label", label));
        return text.clickEvent(button.suggest() ? ClickEvent.suggestCommand(button.command()) : ClickEvent.runCommand(button.command()))
                .hoverEvent(HoverEvent.showText(Component.text(button.command())));
    }

    public static Component summaryLine(Player player, Team team) {
        Component out = Component.text(team.getName(), team.textColor()).append(Component.text(":", NamedTextColor.GRAY));
        for (ArenaInfo.TeamSetting setting : ArenaInfo.teamSettings(team)) {
            out = out.append(Component.text(" ", NamedTextColor.GRAY)).append(setting.labelText(player).colorIfAbsent(NamedTextColor.GRAY))
                    .append(Component.text(" ")).append(ArenaInfo.tickText(player, setting.set()));
        }
        return out;
    }
}
