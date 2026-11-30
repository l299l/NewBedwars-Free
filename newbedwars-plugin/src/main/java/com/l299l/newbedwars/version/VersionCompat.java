package com.l299l.newbedwars.version;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.meta.ItemMeta;

import java.lang.reflect.Field;

public final class VersionCompat {

    private VersionCompat() {}

    public static boolean isAtLeast(int major, int minor, int patch) {
        return GameVersion.isAtLeast(Bukkit.getBukkitVersion(), major, minor, patch);
    }

    public static EntityType entityType(String name) {
        return LegacyNames.entityType(name);
    }

    public static void spawnDust(World world, Location at, int count, double spreadX, double spreadY, double spreadZ,
                                 Color color, float size) {
        world.spawnParticle(Particle.DUST, at, count, spreadX, spreadY, spreadZ, 0, new Particle.DustOptions(color, size));
    }

    public static void addGlowEffect(ItemMeta meta) {
        meta.setEnchantmentGlintOverride(true);
    }

    @SuppressWarnings("unchecked")
    public static void disableLocatorBar(World world) {
        try {
            Field field = GameRule.class.getField("LOCATOR_BAR");
            GameRule<Boolean> rule = (GameRule<Boolean>) field.get(null);
            if (rule != null) {
                world.setGameRule(rule, false);
            }
        } catch (ReflectiveOperationException | ClassCastException ignored) {
        }
    }
}
