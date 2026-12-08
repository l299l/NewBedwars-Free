package com.l299l.newbedwars.display;

import com.l299l.newbedwars.apiimpl.ApiEvents;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.placeholder.PapiText;
import com.l299l.newbedwars.tablist.TablistRenderer;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;

public final class TabSorter {
    private static final long PAPI_TTL_MILLIS = 1000L;

    private record Cached(Object value, long at) {
    }

    private final LongSupplier clock;
    private final Map<String, Cached> cache = new HashMap<>();
    private final Map<UUID, Map<UUID, String[]>> ranks = new HashMap<>();

    public TabSorter() {
        this(System::currentTimeMillis);
    }

    public TabSorter(LongSupplier clock) {
        this.clock = clock;
    }

    public List<Player> order(Player viewer, IArena arena, Collection<Player> targets, List<String> rules) {
        List<Player> ordered = new ArrayList<>(targets);
        Map<Player, String> keys = new HashMap<>();
        Map<UUID, String[]> seen = rules.isEmpty() ? null : ranks.computeIfAbsent(viewer.getUniqueId(), id -> new HashMap<>());
        for (Player target : ordered) {
            if (rules.isEmpty()) {
                keys.put(target, "");
                continue;
            }
            List<Object> key = new ArrayList<>(rules.size());
            for (String rule : rules) key.add(key(rule.startsWith("-") ? rule.substring(1) : rule, viewer, arena, target));
            String standard = rankKey(rules, key);
            String[] known = seen.get(target.getUniqueId());
            if (known == null || !known[0].equals(standard)) {
                known = new String[]{standard, ApiEvents.tablistSort(viewer, target, arena, standard)};
                seen.put(target.getUniqueId(), known);
            }
            keys.put(target, known[1].toLowerCase(Locale.ROOT));
        }
        if (seen != null) {
            Set<UUID> present = new HashSet<>();
            for (Player target : ordered) present.add(target.getUniqueId());
            seen.keySet().retainAll(present);
        }
        ordered.sort((a, b) -> {
            int cmp = keys.get(a).compareTo(keys.get(b));
            if (cmp != 0) return cmp;
            int byName = a.getName().compareToIgnoreCase(b.getName());
            return byName != 0 ? byName : a.getUniqueId().compareTo(b.getUniqueId());
        });
        return ordered;
    }

    private static final double CLAMP = 1e12;
    private static final double SCALE = 1e6;
    private static final long OFFSET = 1_000_000_000_000_000_000L;

    static String rankKey(List<String> rules, List<Object> key) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < rules.size(); i++) {
            boolean reverse = rules.get(i).startsWith("-");
            Object value = key.get(i);
            if (value instanceof Double d) {
                long scaled = Math.round(Math.max(-CLAMP, Math.min(CLAMP, d)) * SCALE) + OFFSET;
                if (reverse) scaled = 2 * OFFSET - scaled;
                out.append(reverse ? '1' : '0').append(String.format("%019d", scaled));
            } else {
                String text = String.valueOf(value).toLowerCase(Locale.ROOT);
                out.append(reverse ? '0' : '1');
                if (reverse) {
                    for (int c = 0; c < text.length(); c++) out.append((char) (0xFFFF - text.charAt(c)));
                    out.append('\uFFFF');
                } else {
                    out.append(text).append('\u0000');
                }
            }
        }
        return out.toString();
    }

    public void forget(Player player) {
        String prefix = player.getUniqueId() + "|";
        cache.keySet().removeIf(k -> k.startsWith(prefix));
        ranks.remove(player.getUniqueId());
        for (Map<UUID, String[]> seen : ranks.values()) seen.remove(player.getUniqueId());
    }

    public void clear() {
        cache.clear();
        ranks.clear();
    }

    private Object key(String rule, Player viewer, IArena arena, Player target) {
        String lower = rule.toLowerCase(Locale.ROOT);
        switch (lower) {
            case "own_team": {
                if (arena == null || viewer == null) return 1d;
                Team own = TablistRenderer.teamOf(arena, viewer);
                return own != null && own.equals(TablistRenderer.teamOf(arena, target)) ? 0d : 1d;
            }
            case "team": {
                if (arena == null || arena.getTeams() == null) return 0d;
                Team team = TablistRenderer.teamOf(arena, target);
                int index = team == null ? -1 : new ArrayList<>(arena.getTeams().values()).indexOf(team);
                return index < 0 ? (double) Integer.MAX_VALUE : (double) index;
            }
            case "alive":
                return arena != null && arena.getPlayers().contains(target.getUniqueId()) && !arena.getSpectators().contains(target) ? 1d : 0d;
            case "kills": {
                GamePlayer gp = arena == null ? null : arena.getPlayer(target.getUniqueId());
                return gp == null ? 0d : (double) gp.getKills();
            }
            case "final_kills": {
                GamePlayer gp = arena == null ? null : arena.getPlayer(target.getUniqueId());
                return gp == null ? 0d : (double) gp.getFinalKills();
            }
            case "name":
                return target.getName().toLowerCase(Locale.ROOT);
            default:
                return lower.startsWith("%") ? papi(rule, target) : 0d;
        }
    }

    private Object papi(String rule, Player target) {
        String cacheKey = target.getUniqueId() + "|" + rule;
        long now = clock.getAsLong();
        Cached cached = cache.get(cacheKey);
        if (cached != null && now - cached.at() < PAPI_TTL_MILLIS) return cached.value();
        String text = PapiText.applyRaw(target, rule);
        Object value;
        if (text == null || text.equals(rule) || text.isBlank()) {
            value = "";
        } else {
            try {
                value = Double.parseDouble(text.trim());
            } catch (NumberFormatException e) {
                value = text.trim();
            }
        }
        cache.put(cacheKey, new Cached(value, now));
        return value;
    }
}
