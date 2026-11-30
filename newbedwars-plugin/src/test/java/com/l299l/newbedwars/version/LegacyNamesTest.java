package com.l299l.newbedwars.version;

import org.bukkit.entity.EntityType;
import org.bukkit.potion.PotionType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LegacyNamesTest {

    @Test
    void enchantmentOldNamesMapToModernKeys() {
        assertEquals("sharpness", LegacyNames.enchantmentKey("DAMAGE_ALL"));
        assertEquals("protection", LegacyNames.enchantmentKey("protection_environmental"));
        assertEquals("power", LegacyNames.enchantmentKey("ARROW_DAMAGE"));
        assertEquals("infinity", LegacyNames.enchantmentKey("ARROW_INFINITE"));
        assertEquals("unbreaking", LegacyNames.enchantmentKey("DURABILITY"));
        assertEquals("efficiency", LegacyNames.enchantmentKey(" DIG_SPEED "));
    }

    @Test
    void enchantmentModernNamesPassThrough() {
        assertEquals("sharpness", LegacyNames.enchantmentKey("sharpness"));
        assertEquals("sharpness", LegacyNames.enchantmentKey("Minecraft:Sharpness"));
        assertEquals("fire_aspect", LegacyNames.enchantmentKey("FIRE_ASPECT"));
        assertEquals("someplugin:thing", LegacyNames.enchantmentKey("someplugin:thing"));
        assertNull(LegacyNames.enchantmentKey(null));
        assertNull(LegacyNames.enchantmentKey("  "));
    }

    @Test
    void potionEffectOldNamesMapToModernKeys() {
        assertEquals("slowness", LegacyNames.potionEffectKey("SLOW"));
        assertEquals("haste", LegacyNames.potionEffectKey("FAST_DIGGING"));
        assertEquals("mining_fatigue", LegacyNames.potionEffectKey("SLOW_DIGGING"));
        assertEquals("jump_boost", LegacyNames.potionEffectKey("JUMP"));
        assertEquals("strength", LegacyNames.potionEffectKey("INCREASE_DAMAGE"));
        assertEquals("speed", LegacyNames.potionEffectKey("SPEED"));
        assertEquals("speed", LegacyNames.potionEffectKey("SWIFTNESS"));
        assertEquals("invisibility", LegacyNames.potionEffectKey("INVISIBILITY"));
        assertEquals("haste", LegacyNames.potionEffectKey("haste"));
    }

    @Test
    void potionTypeOldNamesMapToModernOnes() {
        assertEquals(PotionType.SWIFTNESS, LegacyNames.potionType("SPEED"));
        assertEquals(PotionType.LEAPING, LegacyNames.potionType("jump"));
        assertEquals(PotionType.HEALING, LegacyNames.potionType("INSTANT_HEAL"));
        assertEquals(PotionType.HARMING, LegacyNames.potionType("INSTANT_DAMAGE"));
        assertEquals(PotionType.REGENERATION, LegacyNames.potionType("REGEN"));
        assertEquals(PotionType.INVISIBILITY, LegacyNames.potionType("INVISIBILITY"));
        assertEquals(PotionType.SWIFTNESS, LegacyNames.potionType("SWIFTNESS"));
        assertNull(LegacyNames.potionType("NOT_A_POTION"));
        assertNull(LegacyNames.potionType(null));
    }

    @Test
    void entityOldNamesMapToModernOnes() {
        assertEquals(EntityType.MOOSHROOM, LegacyNames.entityType("MUSHROOM_COW"));
        assertEquals(EntityType.SNOW_GOLEM, LegacyNames.entityType("SNOWMAN"));
        assertEquals(EntityType.MOOSHROOM, LegacyNames.entityType("mooshroom"));
        assertEquals(EntityType.VILLAGER, LegacyNames.entityType("villager"));
        assertNull(LegacyNames.entityType("NOT_A_MOB"));
        assertNull(LegacyNames.entityType(""));
    }
}
