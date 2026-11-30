package com.l299l.newbedwars.scoreboard;

import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.display.DisplayText;
import com.l299l.newbedwars.display.PlayerBoard;
import com.l299l.newbedwars.display.PlayerBoards;
import com.l299l.newbedwars.display.TeamStyles;
import com.l299l.newbedwars.network.NetworkManager;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextEffect;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.text.Tokens;
import com.l299l.newbedwars.text.animation.Animations;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;

public class ScoreboardManager {
    public static final int MAX_LINES = 15;
    public static final String WAITING = "WaitingScoreboard";
    public static final String IN_GAME = "InGameScoreboard";
    public static final String ENDING = "EndingScoreboard";

    private final HashMap<String, ScoreboardSave> scoreboards;
    private final FileConfiguration scoreboardConf;
    private final Map<UUID, NScoreboard> active = new HashMap<>();
    private final Map<UUID, NScoreboard> lobby = new HashMap<>();

    public ScoreboardManager(FileConfiguration scoreboardConf) {
        scoreboards = new HashMap<String, ScoreboardSave>();
        this.scoreboardConf = scoreboardConf;
    }

    public void loadScoreboards() {
        NewBedwars.plugin.getLogger().info("Loading scoreboards...");
        for (String key : Objects.requireNonNull(scoreboardConf.getConfigurationSection("Scoreboards")).getKeys(false)) {
            String path = "Scoreboards." + key;
            boolean enabled = scoreboardConf.getBoolean(path + ".Enabled");
            String title = scoreboardConf.getString(path + ".Title");
            String textEffect = scoreboardConf.getString(path + ".TitleEffect");
            boolean hideNumbers = scoreboardConf.getBoolean(path + ".HideNumbers", true);
            scoreboards.put(key, new ScoreboardSave(enabled, title, parseEffect(textEffect), scoreboardConf.getStringList(path + ".Lines"), hideNumbers));
        }
        NewBedwars.plugin.getLogger().info("Loaded " + scoreboards.size() + " scoreboards!");
    }

    private static TextEffect parseEffect(String name) {
        if (name == null) return TextEffect.NONE;
        try {
            return TextEffect.valueOf(name.toUpperCase());
        } catch (IllegalArgumentException e) {
            return TextEffect.NONE;
        }
    }

    public List<String> getIds() {
        List<String> ids = new ArrayList<>(scoreboards.keySet());
        Collections.sort(ids);
        return ids;
    }

    public String find(String id) {
        if (id == null) return null;
        if (scoreboards.containsKey(id)) return id;
        for (String key : scoreboards.keySet()) {
            if (key.equalsIgnoreCase(id.trim())) return key;
        }
        return null;
    }

    public boolean isEnabled(String id) {
        ScoreboardSave save = id == null ? null : scoreboards.get(id);
        return save != null && save.enabled();
    }

    public ScoreboardSave get(String id) {
        return id == null ? null : scoreboards.get(id);
    }

    public String templateFor(String defaultId, IArena arena) {
        if (arena == null) return defaultId;
        Map<String, String> chosen = arena.getScoreboardIds();
        String state = switch (defaultId) {
            case WAITING -> "Waiting";
            case IN_GAME -> "InGame";
            case ENDING -> "Ending";
            default -> null;
        };
        if (state == null || chosen == null) return defaultId;
        String id = find(chosen.get(state));
        return id == null ? defaultId : id;
    }

    public String effectiveTemplate(String base, IArena arena, Player player) {
        if (ScoreboardOverrides.isHidden(player)) return null;
        String forced = ScoreboardOverrides.get(player, arena == null ? null : arena.getArenaName());
        return forced == null ? base : forced;
    }

    public NScoreboard createPlayerScoreboard(String name, IArena arena, Player player) {
        ScoreboardSave save = scoreboards.get(name);
        if (save == null || !save.enabled()) {
            return null;
        }
        NScoreboard previous = active.remove(player.getUniqueId());
        if (previous != null) previous.kill();
        lobby.remove(player.getUniqueId());
        PlayerBoard board = PlayerBoards.acquire(player, NScoreboard.HOLDER);
        if (board == null) return null;
        NScoreboard created = new NScoreboard(name, save, this, arena, player, board);
        active.put(player.getUniqueId(), created);
        created.update();
        return created;
    }

    void forget(NScoreboard board) {
        UUID id = board.getPlayer().getUniqueId();
        if (active.get(id) == board) active.remove(id);
        if (lobby.get(id) == board) lobby.remove(id);
    }

    public void syncLobby(Player player, String id) {
        UUID uuid = player.getUniqueId();
        NScoreboard shown = lobby.get(uuid);
        String wanted = id == null ? null : find(id);
        if (wanted != null && ScoreboardOverrides.isHidden(player)) wanted = null;
        if (wanted != null && !isEnabled(wanted)) wanted = null;
        if (shown != null && (wanted == null || !shown.getName().equals(wanted))) {
            shown.kill();
            shown = null;
        }
        if (wanted == null || shown != null) return;
        if (active.containsKey(uuid)) return;
        NScoreboard created = createPlayerScoreboard(wanted, null, player);
        if (created != null) lobby.put(uuid, created);
    }

    public void dropLobby(Player player) {
        NScoreboard shown = lobby.remove(player.getUniqueId());
        if (shown != null) shown.kill();
    }

    public void stopAll() {
        for (NScoreboard board : new ArrayList<>(active.values())) board.kill();
        active.clear();
        lobby.clear();
    }

    public long updatePeriod(ScoreboardSave save, Player player) {
        int shortest = Animations.shortestInterval(DisplayText.lang(save.title(), player));
        for (String line : save.lines()) {
            int interval = Animations.shortestInterval(DisplayText.lang(line, player));
            if (interval > 0 && (shortest == 0 || interval < shortest)) shortest = interval;
        }
        return shortest == 0 ? 20 : Math.max(2, Math.min(20, shortest));
    }

    private static RenderContext context(IArena arena, Player player) {
        RenderContext ctx = player == null ? RenderContext.server() : RenderContext.of(player);
        return arena == null ? ctx : ctx.arena(arena);
    }

    public Component title(String name, IArena arena, Player player) {
        ScoreboardSave save = scoreboards.get(name);
        if (save == null || save.title() == null) return Component.empty();
        return DisplayText.render(save.title(), context(arena, player));
    }

    public String titleOf(String name) {
        return titleOf(name, null);
    }

    public String titleOf(String name, Player player) {
        return TextOut.legacy(title(name, null, player));
    }

    public List<SidebarRow> render(String name, IArena arena, Player player) {
        ScoreboardSave save = scoreboards.get(name);
        if (save == null || !save.enabled()) {
            return null;
        }
        RenderContext base = context(arena, player);
        List<SidebarRow> rows = new ArrayList<>();
        for (String rawLine : save.lines()) {
            String line = DisplayText.lang(rawLine, player);
            boolean optional = line.startsWith("?");
            if (optional) line = line.substring(1);
            if (line.contains("/teams/") || line.contains("{teams}")) {
                if (arena == null || arena.getTeams() == null) continue;
                for (String key : arena.getTeams().keySet()) {
                    Team team = arena.getTeam(key);
                    if (team == null) continue;
                    String expanded = Tokens.apply(line, teamTokens(player, arena, team));
                    add(rows, row(expanded, base.team(team), optional));
                }
            } else if ((line.contains("/server/") || line.contains("{server}")) && NetworkManager.get() == null) {
                continue;
            } else if (line.isEmpty()) {
                rows.add(SidebarRow.BLANK);
            } else {
                add(rows, row(line, base, optional));
            }
        }
        return fitRows(rows);
    }

    private static void add(List<SidebarRow> rows, SidebarRow row) {
        if (row != null) rows.add(row);
    }

    private static SidebarRow row(String line, RenderContext ctx, boolean optional) {
        if (optional && DisplayText.anyEmptyPlaceholder(line, ctx)) return null;
        String[] parts = DisplayText.splitRight(line);
        Component left = DisplayText.render(parts[0], ctx);
        Component right = parts[1] == null ? null : DisplayText.render(parts[1], ctx);
        return new SidebarRow(left, right);
    }

    public static List<SidebarRow> fitRows(List<SidebarRow> rows) {
        return fit(rows, SidebarRow::blank);
    }

    public static List<String> fitLines(List<String> lines) {
        return fit(lines, String::isBlank);
    }

    private static <T> List<T> fit(List<T> lines, Predicate<T> blank) {
        List<T> out = new ArrayList<>(lines);
        for (int i = out.size() - 1; i >= 0 && out.size() > MAX_LINES; i--) {
            if (blank.test(out.get(i))) out.remove(i);
        }
        while (out.size() > MAX_LINES) out.remove(out.size() - 1);
        return out;
    }

    private Map<String, String> teamTokens(Player player, IArena arena, Team team) {
        String yourTeam = "";
        Team own = player == null ? null : arena.getTeam(player);
        if (own != null && own.equals(team)) yourTeam = yourTeamText(player);
        Map<String, String> tokens = new LinkedHashMap<>();
        tokens.put("teams", teamId(player, team));
        tokens.put("bed", teamBedInfo(player, team));
        tokens.put("yourteam", yourTeam);
        return tokens;
    }

    private static String text(Player player, MessageKey key) {
        NewBedwars plugin = NewBedwars.plugin;
        String value = plugin == null || plugin.getMessages() == null ? null : plugin.getMessages().rawText(player, null, key.name());
        return value == null ? "" : value;
    }

    private String yourTeamText(Player player) {
        return Tokens.apply(text(player, Msg.SCOREBOARD_YOU_FORMAT), Map.of("you", text(player, Msg.SCOREBOARD_YOU)));
    }

    private String teamId(Player player, Team team) {
        String name = team.getDisplayName();
        String initial = TeamStyles.of(team).shortOf(name);
        return Tokens.apply(text(player, Msg.SCOREBOARD_TEAM_FORMAT), Map.of(
                "color", TeamStyles.of(team).miniTag(),
                "initial", initial,
                "name", name));
    }

    private String teamBedInfo(Player player, Team team) {
        if (team.isBedDestroyed()) {
            if (team.getPlayers().isEmpty()) {
                return text(player, Msg.SCOREBOARD_TEAM_OUT);
            }
            return Tokens.apply(text(player, Msg.SCOREBOARD_BED_GONE), Map.of("count", String.valueOf(team.getPlayers().size())));
        }
        return text(player, Msg.SCOREBOARD_BED_ALIVE);
    }
}
