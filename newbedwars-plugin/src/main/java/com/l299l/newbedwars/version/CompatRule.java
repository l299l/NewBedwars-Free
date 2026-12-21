package com.l299l.newbedwars.version;

import com.l299l.newbedwars.NewBedwars;
import org.bukkit.GameRule;
import org.bukkit.World;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public enum CompatRule {
    KEEP_INVENTORY("KEEP_INVENTORY", "keepInventory", "keep_inventory", v -> v),
    DAYLIGHT_CYCLE("DO_DAYLIGHT_CYCLE", "doDaylightCycle", "advance_time", v -> v),
    FIRE_TICK("DO_FIRE_TICK", "doFireTick", "fire_spread_radius_around_player", v -> v ? -1 : 0),
    RAIDS_ENABLED("DISABLE_RAIDS", "disableRaids", "raids", v -> v, true),
    TRADER_SPAWNING("DO_TRADER_SPAWNING", "doTraderSpawning", "spawn_wandering_traders", v -> v),
    PATROL_SPAWNING("DO_PATROL_SPAWNING", "doPatrolSpawning", "spawn_patrols", v -> v),
    INSOMNIA("DO_INSOMNIA", "doInsomnia", "spawn_phantoms", v -> v),
    MOB_SPAWNING("DO_MOB_SPAWNING", "doMobSpawning", "spawn_mobs", v -> v),
    WEATHER_CYCLE("DO_WEATHER_CYCLE", "doWeatherCycle", "advance_weather", v -> v),
    NATURAL_REGENERATION("NATURAL_REGENERATION", "naturalRegeneration", "natural_health_regeneration", v -> v),
    SHOW_DEATH_MESSAGES("SHOW_DEATH_MESSAGES", "showDeathMessages", "show_death_messages", v -> v);

    private record Resolved(GameRule<Object> rule, boolean legacy) {}

    private static final Map<CompatRule, Optional<Resolved>> CACHE = new ConcurrentHashMap<>();
    private static final Set<CompatRule> WARNED = ConcurrentHashMap.newKeySet();

    private final String fieldName;
    private final String legacyName;
    private final String modernName;
    private final Function<Boolean, Object> modernValue;
    private final boolean legacyInverted;

    CompatRule(String fieldName, String legacyName, String modernName, Function<Boolean, Object> modernValue) {
        this(fieldName, legacyName, modernName, modernValue, false);
    }

    CompatRule(String fieldName, String legacyName, String modernName, Function<Boolean, Object> modernValue, boolean legacyInverted) {
        this.fieldName = fieldName;
        this.legacyName = legacyName;
        this.modernName = modernName;
        this.modernValue = modernValue;
        this.legacyInverted = legacyInverted;
    }

    public void set(World world, boolean enabled) {
        Resolved resolved = resolve();
        if (resolved == null) {
            warn();
            return;
        }
        Object value = resolved.legacy() ? (legacyInverted ? !enabled : enabled) : modernValue.apply(enabled);
        world.setGameRule(resolved.rule(), value);
    }

    public Boolean get(World world) {
        Resolved resolved = resolve();
        if (resolved == null) {
            warn();
            return null;
        }
        Object value = world.getGameRuleValue(resolved.rule());
        if (!(value instanceof Boolean flag)) return null;
        return resolved.legacy() && legacyInverted ? !flag : flag;
    }

    @SuppressWarnings("unchecked")
    private Resolved resolve() {
        return CACHE.computeIfAbsent(this, rule -> {
            GameRule<?> found = field(rule.fieldName);
            if (found == null) found = lookup(rule.legacyName);
            if (found != null) return Optional.of(new Resolved((GameRule<Object>) found, true));
            found = lookup(rule.modernName);
            return found == null ? Optional.empty() : Optional.of(new Resolved((GameRule<Object>) found, false));
        }).orElse(null);
    }

    private static GameRule<?> field(String name) {
        try {
            return GameRule.class.getField(name).get(null) instanceof GameRule<?> rule ? rule : null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    private static GameRule<?> lookup(String name) {
        try {
            return GameRule.getByName(name);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    private void warn() {
        if (WARNED.add(this) && NewBedwars.plugin != null) {
            NewBedwars.plugin.getLogger().warning("Game rule '" + legacyName + "' is not available on this server version; skipping it.");
        }
    }

    static void clearCache() {
        CACHE.clear();
        WARNED.clear();
    }
}
