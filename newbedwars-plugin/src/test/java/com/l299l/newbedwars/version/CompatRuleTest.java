package com.l299l.newbedwars.version;

import org.bukkit.GameRule;
import org.bukkit.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CompatRuleTest {

    @Test
    void setsRuleByLegacyName() {
        World world = mock(World.class);
        CompatRule.KEEP_INVENTORY.set(world, true);
        CompatRule.DAYLIGHT_CYCLE.set(world, false);
        CompatRule.MOB_SPAWNING.set(world, false);
        verify(world).setGameRule(GameRule.KEEP_INVENTORY, true);
        verify(world).setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        verify(world).setGameRule(GameRule.DO_MOB_SPAWNING, false);
    }

    @Test
    void raidsEnabledMapsToInvertedDisableRaids() {
        World world = mock(World.class);
        CompatRule.RAIDS_ENABLED.set(world, true);
        verify(world).setGameRule(GameRule.DISABLE_RAIDS, false);
    }

    @Test
    void naturalRegenerationAndFireTick() {
        World world = mock(World.class);
        CompatRule.NATURAL_REGENERATION.set(world, false);
        CompatRule.FIRE_TICK.set(world, false);
        verify(world).setGameRule(GameRule.NATURAL_REGENERATION, false);
        verify(world).setGameRule(GameRule.DO_FIRE_TICK, false);
    }

    @Test
    void readsRuleValue() {
        World world = mock(World.class);
        when(world.getGameRuleValue(GameRule.SHOW_DEATH_MESSAGES)).thenReturn(false);
        assertEquals(Boolean.FALSE, CompatRule.SHOW_DEATH_MESSAGES.get(world));
    }

    @Test
    void unsetRuleValueIsNull() {
        World world = mock(World.class);
        when(world.getGameRuleValue(any(GameRule.class))).thenReturn(null);
        assertNull(CompatRule.SHOW_DEATH_MESSAGES.get(world));
    }

    @Test
    void everyRuleResolvesOnTheCompileTargetVersion() {
        World world = mock(World.class);
        for (CompatRule rule : CompatRule.values()) {
            rule.set(world, true);
        }
        verify(world, times(CompatRule.values().length)).setGameRule(any(GameRule.class), any());
    }
}
