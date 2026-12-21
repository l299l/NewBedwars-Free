package com.l299l.newbedwars.tablist;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.display.NametagVisibility;
import com.l299l.newbedwars.api.events.NametagUpdateEvent;
import com.l299l.newbedwars.apiimpl.ApiEvents;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.display.AddonDisplay;
import com.l299l.newbedwars.display.DisplayText;
import com.l299l.newbedwars.display.HealthBoards;
import com.l299l.newbedwars.display.NametagTeams;
import com.l299l.newbedwars.display.PlayerBoard;
import com.l299l.newbedwars.display.PlayerBoards;
import com.l299l.newbedwars.display.TabSorter;
import com.l299l.newbedwars.display.TeamStyles;
import com.l299l.newbedwars.scoreboard.ScoreboardManager;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.text.animation.Animations;
import com.l299l.newbedwars.utils.ErrorOnce;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.RenderType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

public class TablistManager {
    public static final String HOLDER = "tablist";
    private static final long PERIOD_TICKS = 20L;
    private static final long DISPLAY_INTERVAL_MILLIS = 900L;

    private final TablistConfig config;
    private final Logger log;
    private final Map<UUID, String[]> applied = new HashMap<>();
    private final Map<UUID, String[]> rendered = new HashMap<>();
    private record OwnedOverride(String layoutId, String arena, Plugin owner) {
    }

    private final Map<UUID, OwnedOverride> overrides = new HashMap<>();
    private final Map<UUID, ViewerDisplay> displays = new HashMap<>();
    private final Map<UUID, IArena> lastArena = new HashMap<>();
    private final Set<UUID> healthPending = new HashSet<>();
    private final Set<String> warned = new HashSet<>();
    private final TabSorter sorter = new TabSorter();
    private final Listener healthListener = new HealthListener();
    private BukkitTask task;

    private record Tag(NametagTeams.Spec pre, NametagTeams.Spec post) {
    }

    private static final class ViewerDisplay {
        final PlayerBoard board;
        final NametagTeams teams;
        final HealthBoards health;
        final Map<UUID, Tag> tags = new HashMap<>();
        long lastSync;
        boolean belowName;
        boolean tab;

        ViewerDisplay(PlayerBoard board) {
            this.board = board;
            this.teams = new NametagTeams(board.scoreboard());
            this.health = new HealthBoards(board.scoreboard());
        }
    }

    private final class HealthListener implements Listener {
        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onDamage(EntityDamageEvent event) {
            if (event.getEntity() instanceof Player player) healthChanged(player);
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onRegain(EntityRegainHealthEvent event) {
            if (event.getEntity() instanceof Player player) healthChanged(player);
        }
    }

    public TablistManager(TablistConfig config, Logger log) {
        this.config = config == null ? TablistConfig.empty() : config;
        this.log = log;
    }

    public static TablistManager load(FileConfiguration conf, Logger log) {
        return new TablistManager(TablistConfig.parse(conf, log), log);
    }

    public TablistConfig getConfig() {
        return config;
    }

    public void start() {
        stop();
        long period = PERIOD_TICKS;
        int animated = config.fastestAnimation();
        if (animated > 0) period = Math.max(2, Math.min(PERIOD_TICKS, animated));
        task = Bukkit.getScheduler().runTaskTimer(NewBedwars.plugin, this::updateAll, 20L, period);
        AddonDisplay.get().onChange(this::invalidateDisplays);
        if (config.belowName().enabled() || config.tabHealth() != TablistConfig.TabHealth.NONE) {
            Bukkit.getPluginManager().registerEvents(healthListener, NewBedwars.plugin);
        }
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        HandlerList.unregisterAll(healthListener);
        AddonDisplay.get().onChange(null);
        Set<UUID> ids = new HashSet<>(applied.keySet());
        ids.addAll(displays.keySet());
        for (UUID id : ids) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) restore(player);
        }
        applied.clear();
        rendered.clear();
        displays.clear();
        lastArena.clear();
        sorter.clear();
    }

    public void inheritOverrides(TablistManager old) {
        for (Map.Entry<UUID, OwnedOverride> e : old.overrides.entrySet()) {
            OwnedOverride value = e.getValue();
            TablistLayout layout = config.find(value.layoutId());
            if (layout != null) overrides.put(e.getKey(), new OwnedOverride(layout.id(), value.arena(), value.owner()));
        }
    }

    public void updateAll() {
        applied.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
        rendered.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
        overrides.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
        displays.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
        lastArena.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
        PlayerBoards.prune();
        for (Player player : Bukkit.getOnlinePlayers()) {
            errorContext = "?";
            ErrorOnce.run(log, "tablist update", () -> errorContext, () -> update(player));
        }
    }

    public boolean hasLayout(String id) {
        return config.find(id) != null;
    }

    public TablistLayout layoutFor(IArena arena) {
        return layoutFor(arena, null);
    }

    public TablistLayout layoutFor(IArena arena, Player player) {
        OwnedOverride override = player == null ? null : overrides.get(player.getUniqueId());
        TablistLayout forced = override == null ? null : config.find(override.layoutId());
        if (forced != null) return forced;
        String id = arena == null ? null : arena.getTablistId();
        if (id == null || id.isBlank()) id = Properties.DefaultTablist;
        TablistLayout layout = config.find(id);
        if (layout != null) return layout;
        if (warned.add(id) && log != null) {
            log.warning("tablists.yml has no layout '" + id + "'; using '" + TablistConfig.DEFAULT_ID + "' instead");
        }
        return config.find(TablistConfig.DEFAULT_ID);
    }

    public String effectiveLayoutId(String arenaLayout) {
        String id = arenaLayout == null || arenaLayout.isBlank() ? Properties.DefaultTablist : arenaLayout;
        TablistLayout layout = config.find(id);
        if (layout == null) layout = config.find(TablistConfig.DEFAULT_ID);
        return layout == null ? TablistConfig.DEFAULT_ID : layout.id();
    }

    public void setOverride(Plugin owner, Player player, String layoutId) {
        TablistLayout layout = config.find(layoutId);
        if (layout == null) throw new IllegalArgumentException("there is no tab list layout " + layoutId);
        IArena arena = membership(player);
        overrides.put(player.getUniqueId(), new OwnedOverride(layout.id(), arena == null ? null : arena.getArenaName(), owner));
        refresh(player);
    }

    public void clearOverride(Plugin owner, Player player) {
        OwnedOverride current = overrides.get(player.getUniqueId());
        if (current == null || !Objects.equals(current.owner(), owner)) return;
        overrides.remove(player.getUniqueId());
        refresh(player);
    }

    public void releaseOwner(Plugin owner) {
        List<UUID> affected = new ArrayList<>();
        for (Map.Entry<UUID, OwnedOverride> e : new ArrayList<>(overrides.entrySet())) {
            if (Objects.equals(e.getValue().owner(), owner)) {
                overrides.remove(e.getKey());
                affected.add(e.getKey());
            }
        }
        for (UUID id : affected) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) refresh(player);
        }
    }

    public void forget(Player player) {
        overrides.remove(player.getUniqueId());
        sorter.forget(player);
        lastArena.remove(player.getUniqueId());
        AddonDisplay.get().clearPlayer(player.getUniqueId());
    }

    private void invalidateDisplays() {
        for (ViewerDisplay display : displays.values()) display.lastSync = 0;
    }

    public void refresh(Player player) {
        if (player == null) return;
        rendered.remove(player.getUniqueId());
        ViewerDisplay display = displays.get(player.getUniqueId());
        if (display != null) display.lastSync = 0;
        update(player);
    }

    public void refresh(IArena arena) {
        if (arena == null) return;
        for (UUID id : new HashSet<>(arena.getPlayers())) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) refresh(p);
        }
        for (Player p : new ArrayList<>(arena.getSpectators())) refresh(p);
    }

    private static IArena membership(Player player) {
        IArena arena = ArenaRegistry.byWorld(player.getWorld());
        if (arena == null) return null;
        return arena.getSpectators().contains(player) || arena.getPlayers().contains(player.getUniqueId()) ? arena : null;
    }

    private String errorContext = "?";

    public void update(Player player) {
        if (player == null) return;
        IArena arena = ArenaRegistry.byWorld(player.getWorld());
        syncLobbySidebar(player, arena);
        if (!Properties.TablistEnabled) {
            restore(player);
            return;
        }
        IArena member = arena == null || !(arena.getSpectators().contains(player)
                || arena.getPlayers().contains(player.getUniqueId())) ? null : arena;
        trackArena(player, member);
        OwnedOverride override = overrides.get(player.getUniqueId());
        if (override != null && !Objects.equals(override.arena(), member == null ? null : member.getArenaName())) {
            overrides.remove(player.getUniqueId());
        }
        TablistSection section = null;
        IArena context = null;
        String layoutId = null;
        boolean lobby = false;
        if (arena != null) {
            if (member != null) {
                TablistLayout layout = layoutFor(member, player);
                if (layout != null) {
                    section = layout.resolve(stateOf(member, member.getSpectators().contains(player)));
                    context = member;
                    layoutId = layout.id();
                }
            }
        } else if (config.isLobbyEnabled() || config.isLobbyNametags()) {
            section = config.lobby();
            lobby = true;
        }
        errorContext = lobby ? "lobby" : layoutId == null ? "?" : layoutId;
        if (section == null) {
            restore(player);
            return;
        }
        if (!lobby || config.isLobbyEnabled()) {
            apply(player, context, layoutId, section);
        } else {
            restoreText(player);
        }
        syncDisplay(player, context, section, lobby);
    }

    private void syncLobbySidebar(Player player, IArena arena) {
        NewBedwars plugin = NewBedwars.plugin;
        ScoreboardManager boards = plugin == null ? null : plugin.getScoreboardManager();
        if (boards == null) return;
        boards.syncLobby(player, arena == null ? config.lobbyScoreboard() : null);
    }

    private void trackArena(Player player, IArena member) {
        IArena before = member == null ? lastArena.remove(player.getUniqueId()) : lastArena.put(player.getUniqueId(), member);
        if (before != null && before != member) {
            AddonDisplay.get().clearPlayer(player.getUniqueId());
            for (UUID id : new HashSet<>(before.getPlayers())) {
                Player other = Bukkit.getPlayer(id);
                if (other != null && !other.equals(player)) forceDisplay(other);
            }
            for (Player other : new ArrayList<>(before.getSpectators())) {
                if (!other.equals(player)) forceDisplay(other);
            }
        }
    }

    private void forceDisplay(Player viewer) {
        ViewerDisplay display = displays.get(viewer.getUniqueId());
        if (display != null) display.lastSync = 0;
    }

    public String[] preview(Player player) {
        if (player == null) return null;
        IArena arena = ArenaRegistry.byWorld(player.getWorld());
        IArena member = membership(player);
        TablistSection section = null;
        if (member != null) {
            TablistLayout layout = layoutFor(member, player);
            if (layout != null) section = layout.resolve(stateOf(member, member.getSpectators().contains(player)));
        } else if (arena == null && config.isLobbyEnabled()) {
            section = config.lobby();
        }
        if (section == null) return null;
        long tick = Animations.tick();
        return new String[]{
                TextOut.legacy(TablistRenderer.join(section.headerAt(tick), player, member, player)),
                TextOut.legacy(TablistRenderer.join(section.footerAt(tick), player, member, player)),
                section.playerFormat() == null ? null : TextOut.legacy(TablistRenderer.render(section.playerFormat(), player, member, player))};
    }

    static TablistLayout.State stateOf(IArena arena, boolean spectator) {
        if (spectator) return TablistLayout.State.SPECTATOR;
        GameStatus status = arena.status();
        return status == GameStatus.waiting || status == GameStatus.starting
                ? TablistLayout.State.WAITING : TablistLayout.State.PLAYING;
    }

    private void apply(Player player, IArena arena, String layoutId, TablistSection section) {
        long tick = Animations.tick();
        Component header = TablistRenderer.join(section.headerAt(tick), player, arena, player);
        Component footer = TablistRenderer.join(section.footerAt(tick), player, arena, player);
        Component name = section.playerFormat() == null ? null
                : TablistRenderer.render(section.playerFormat(), player, arena, player);
        String[] draft = {TextOut.legacy(header), TextOut.legacy(footer), name == null ? null : TextOut.legacy(name)};
        String[] seen = rendered.get(player.getUniqueId());
        if (seen != null && Arrays.equals(seen, draft)) return;
        rendered.put(player.getUniqueId(), draft);
        Component[] shown = ApiEvents.tablistUpdate(player, arena, layoutId, header, footer, name);
        if (shown == null) return;
        String[] now = {TextOut.legacy(shown[0]), TextOut.legacy(shown[1]), shown[2] == null ? null : TextOut.legacy(shown[2])};
        String[] before = applied.get(player.getUniqueId());
        if (before != null && Arrays.equals(before, now)) return;
        applied.put(player.getUniqueId(), now);
        player.sendPlayerListHeaderAndFooter(shown[0], shown[1]);
        player.playerListName(shown[2]);
    }

    private void syncDisplay(Player viewer, IArena arena, TablistSection section, boolean lobby) {
        NametagConfig nametag = section.nametag();
        boolean tags = lobby ? config.isLobbyNametags() : nametag.isEnabled();
        List<String> rules = lobby ? (config.isLobbyNametags() || section.sort() != null ? section.sort() == null ? List.of() : section.sort() : List.of())
                : section.sortRules();
        boolean sorting = !rules.isEmpty();
        boolean below = config.belowName().enabled();
        RenderType tabType = switch (config.tabHealth()) {
            case HEARTS -> RenderType.HEARTS;
            case INTEGER -> RenderType.INTEGER;
            case NONE -> null;
        };
        boolean custom = AddonDisplay.get().any();
        if (!tags && !sorting && !below && tabType == null && !custom) {
            releaseDisplay(viewer);
            return;
        }
        long now = System.currentTimeMillis();
        ViewerDisplay display = displays.get(viewer.getUniqueId());
        if (display != null && now - display.lastSync < DISPLAY_INTERVAL_MILLIS && viewer.getScoreboard() == display.board.scoreboard()) return;
        PlayerBoard board = PlayerBoards.acquire(viewer, HOLDER);
        if (board == null) return;
        if (display == null || display.board != board) {
            display = new ViewerDisplay(board);
            displays.put(viewer.getUniqueId(), display);
        }
        display.lastSync = now;
        List<Player> targets = targetsOf(viewer, arena, lobby);
        if (tags || sorting || custom) {
            List<Player> ordered = sorter.order(viewer, arena, targets, rules);
            List<NametagTeams.Spec> specs = new ArrayList<>(ordered.size());
            Set<UUID> present = new HashSet<>();
            for (Player target : ordered) {
                present.add(target.getUniqueId());
                specs.add(customized(display, viewer, arena, target, spec(viewer, arena, target, nametag, tags, lobby)));
            }
            display.tags.keySet().retainAll(present);
            display.teams.sync(specs);
        } else {
            display.teams.clear();
        }
        if (below) {
            Map<Player, Component> formats = new LinkedHashMap<>();
            for (Player target : targets) formats.put(target, belowFormat(viewer, arena, target));
            Component title = DisplayText.render(config.belowName().title(), TablistRenderer.context(viewer, arena, viewer));
            display.health.syncBelowName(formats, title);
        } else {
            display.health.clearBelowName();
        }
        display.belowName = below;
        display.tab = tabType != null;
        display.health.syncTab(tabType, targets);
    }

    private NametagTeams.Spec spec(Player viewer, IArena arena, Player target, NametagConfig nametag, boolean tags, boolean lobby) {
        NametagConfig.Visibility visibility = tags ? nametag.visibilityOrDefault() : NametagConfig.Visibility.ALWAYS;
        if (arena != null && arena.getSpectators().contains(target)) {
            return new NametagTeams.Spec(target.getName(), Component.empty(), Component.empty(), null, NametagConfig.Visibility.NEVER);
        }
        if (!tags) return new NametagTeams.Spec(target.getName(), Component.empty(), Component.empty(), null, NametagConfig.Visibility.ALWAYS);
        Team team = arena == null ? null : TablistRenderer.teamOf(arena, target);
        if (arena != null && team == null) {
            return new NametagTeams.Spec(target.getName(), Component.empty(), Component.empty(), null, visibility);
        }
        RenderContext ctx = TablistRenderer.context(viewer, arena, target);
        String prefixText = lobby ? (nametag.prefix() == null ? "" : nametag.prefix()) : nametag.prefixText();
        Component prefix = DisplayText.render(prefixText, ctx);
        Component suffix = DisplayText.render(nametag.suffixText(), ctx);
        return new NametagTeams.Spec(target.getName(), prefix, suffix, team == null ? null : TeamStyles.of(team).nameColor(), visibility);
    }

    private NametagTeams.Spec customized(ViewerDisplay display, Player viewer, IArena arena, Player target, NametagTeams.Spec base) {
        AddonDisplay addon = AddonDisplay.get();
        Component prefix = addon.prefix(target.getUniqueId());
        Component suffix = addon.suffix(target.getUniqueId());
        NametagTeams.Spec pre = prefix == null && suffix == null ? base : new NametagTeams.Spec(base.entry(),
                prefix == null ? base.prefix() : prefix, suffix == null ? base.suffix() : suffix, base.color(), base.visibility());
        Tag seen = display.tags.get(target.getUniqueId());
        if (seen != null && seen.pre().equals(pre)) return seen.post();
        NametagUpdateEvent event = ApiEvents.nametagUpdate(viewer, target, arena, pre.prefix(), pre.suffix(),
                NametagVisibility.valueOf(pre.visibility().name()));
        NametagTeams.Spec post = event.isCancelled()
                ? new NametagTeams.Spec(base.entry(), Component.empty(), Component.empty(), null, NametagConfig.Visibility.ALWAYS)
                : new NametagTeams.Spec(pre.entry(), event.getPrefix(), event.getSuffix(), pre.color(),
                NametagConfig.Visibility.valueOf(event.getVisibility().name()));
        display.tags.put(target.getUniqueId(), new Tag(pre, post));
        return post;
    }

    private Component belowFormat(Player viewer, IArena arena, Player target) {
        Component override = AddonDisplay.get().below(target.getUniqueId());
        if (override != null) return override;
        return DisplayText.render(config.belowName().format(), TablistRenderer.context(viewer, arena, target));
    }

    private List<Player> targetsOf(Player viewer, IArena arena, boolean lobby) {
        List<Player> targets = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        if (arena != null) {
            for (UUID id : arena.getPlayers()) {
                Player p = Bukkit.getPlayer(id);
                if (p != null && seen.add(id)) targets.add(p);
            }
            for (Player p : arena.getSpectators()) {
                if (p != null && p.isOnline() && seen.add(p.getUniqueId())) targets.add(p);
            }
        } else if (lobby) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (ArenaRegistry.byWorld(p.getWorld()) == null && seen.add(p.getUniqueId())) targets.add(p);
            }
        }
        if (seen.add(viewer.getUniqueId())) targets.add(viewer);
        return targets;
    }

    private void releaseDisplay(Player player) {
        ViewerDisplay display = displays.remove(player.getUniqueId());
        if (display == null) return;
        display.teams.clear();
        display.health.clear();
        PlayerBoards.release(player, HOLDER);
    }

    void healthChanged(Player target) {
        if (displays.isEmpty() || !healthPending.add(target.getUniqueId())) return;
        Bukkit.getScheduler().runTask(NewBedwars.plugin, () -> {
            healthPending.remove(target.getUniqueId());
            applyHealth(target);
        });
    }

    void applyHealth(Player target) {
        if (!target.isOnline()) return;
        IArena targetArena = ArenaRegistry.byWorld(target.getWorld());
        for (Map.Entry<UUID, ViewerDisplay> entry : displays.entrySet()) {
            Player viewer = Bukkit.getPlayer(entry.getKey());
            if (viewer == null) continue;
            if (ArenaRegistry.byWorld(viewer.getWorld()) != targetArena) continue;
            ViewerDisplay display = entry.getValue();
            if (display.belowName) display.health.setBelowName(target, belowFormat(viewer, targetArena, target));
            if (display.tab) display.health.setTab(target);
        }
    }

    private void restoreText(Player player) {
        rendered.remove(player.getUniqueId());
        if (applied.remove(player.getUniqueId()) == null) return;
        player.sendPlayerListHeaderAndFooter(Component.empty(), Component.empty());
        player.playerListName(null);
    }

    public void restore(Player player) {
        restoreText(player);
        releaseDisplay(player);
    }
}
