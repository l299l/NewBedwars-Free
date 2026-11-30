package com.l299l.newbedwars.version;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

import java.util.Locale;
import java.util.Map;

public final class LegacyNames {

    private static final Map<String, String> ENCHANTMENTS = Map.ofEntries(
            Map.entry("PROTECTION_ENVIRONMENTAL", "protection"),
            Map.entry("PROTECTION_FIRE", "fire_protection"),
            Map.entry("PROTECTION_FALL", "feather_falling"),
            Map.entry("PROTECTION_EXPLOSIONS", "blast_protection"),
            Map.entry("PROTECTION_PROJECTILE", "projectile_protection"),
            Map.entry("OXYGEN", "respiration"),
            Map.entry("WATER_WORKER", "aqua_affinity"),
            Map.entry("DAMAGE_ALL", "sharpness"),
            Map.entry("DAMAGE_UNDEAD", "smite"),
            Map.entry("DAMAGE_ARTHROPODS", "bane_of_arthropods"),
            Map.entry("LOOT_BONUS_MOBS", "looting"),
            Map.entry("DIG_SPEED", "efficiency"),
            Map.entry("DURABILITY", "unbreaking"),
            Map.entry("LOOT_BONUS_BLOCKS", "fortune"),
            Map.entry("ARROW_DAMAGE", "power"),
            Map.entry("ARROW_KNOCKBACK", "punch"),
            Map.entry("ARROW_FIRE", "flame"),
            Map.entry("ARROW_INFINITE", "infinity"),
            Map.entry("LUCK", "luck_of_the_sea"));

    private static final Map<String, String> POTION_EFFECTS = Map.ofEntries(
            Map.entry("SLOW", "slowness"),
            Map.entry("FAST_DIGGING", "haste"),
            Map.entry("SLOW_DIGGING", "mining_fatigue"),
            Map.entry("INCREASE_DAMAGE", "strength"),
            Map.entry("HEAL", "instant_health"),
            Map.entry("HARM", "instant_damage"),
            Map.entry("JUMP", "jump_boost"),
            Map.entry("CONFUSION", "nausea"),
            Map.entry("DAMAGE_RESISTANCE", "resistance"),
            Map.entry("SWIFTNESS", "speed"));

    private static final Map<String, String> POTION_TYPES = Map.of(
            "SPEED", "SWIFTNESS",
            "JUMP", "LEAPING",
            "INSTANT_HEAL", "HEALING",
            "INSTANT_DAMAGE", "HARMING",
            "REGEN", "REGENERATION");

    private static final Map<String, String> ENTITIES = Map.ofEntries(
            Map.entry("MUSHROOM_COW", "MOOSHROOM"),
            Map.entry("SNOWMAN", "SNOW_GOLEM"),
            Map.entry("ENDER_CRYSTAL", "END_CRYSTAL"),
            Map.entry("PRIMED_TNT", "TNT"),
            Map.entry("LEASH_HITCH", "LEASH_KNOT"),
            Map.entry("FIREWORK", "FIREWORK_ROCKET"),
            Map.entry("DROPPED_ITEM", "ITEM"),
            Map.entry("THROWN_EXP_BOTTLE", "EXPERIENCE_BOTTLE"),
            Map.entry("FISHING_HOOK", "FISHING_BOBBER"),
            Map.entry("LIGHTNING", "LIGHTNING_BOLT"),
            Map.entry("ENDER_SIGNAL", "EYE_OF_ENDER"));

    private LegacyNames() {}

    private static String normalize(String name) {
        return name == null ? null : name.trim().toUpperCase(Locale.ROOT);
    }

    private static String stripNamespace(String name) {
        String t = name.trim();
        return t.regionMatches(true, 0, "minecraft:", 0, 10) ? t.substring(10) : t;
    }

    public static String enchantmentKey(String name) {
        if (name == null || name.isBlank()) return null;
        String bare = stripNamespace(name);
        String alias = ENCHANTMENTS.get(normalize(bare));
        return alias != null ? alias : bare.toLowerCase(Locale.ROOT);
    }

    public static String potionEffectKey(String name) {
        if (name == null || name.isBlank()) return null;
        String bare = stripNamespace(name);
        String alias = POTION_EFFECTS.get(normalize(bare));
        return alias != null ? alias : bare.toLowerCase(Locale.ROOT);
    }

    public static String potionTypeName(String name) {
        if (name == null || name.isBlank()) return null;
        String key = normalize(stripNamespace(name));
        String alias = POTION_TYPES.get(key);
        return alias != null ? alias : key;
    }

    public static String entityTypeName(String name) {
        if (name == null || name.isBlank()) return null;
        String key = normalize(name);
        String alias = ENTITIES.get(key);
        return alias != null ? alias : key;
    }

    public static Enchantment enchantment(String name) {
        String key = enchantmentKey(name);
        if (key == null) return null;
        NamespacedKey nk = NamespacedKey.fromString(key);
        return nk == null ? null : RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT).get(nk);
    }

    public static PotionEffectType potionEffect(String name) {
        String key = potionEffectKey(name);
        if (key == null) return null;
        NamespacedKey nk = NamespacedKey.fromString(key);
        return nk == null ? null : Registry.EFFECT.get(nk);
    }

    public static PotionType potionType(String name) {
        String n = potionTypeName(name);
        if (n == null) return null;
        try {
            return PotionType.valueOf(n);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static EntityType entityType(String name) {
        String n = entityTypeName(name);
        if (n == null) return null;
        try {
            return EntityType.valueOf(n);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
