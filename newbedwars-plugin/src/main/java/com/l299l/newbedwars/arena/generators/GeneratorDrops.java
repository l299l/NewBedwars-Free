package com.l299l.newbedwars.arena.generators;

import com.l299l.newbedwars.apiimpl.ApiEvents;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;

public final class GeneratorDrops {
    private GeneratorDrops() {}

    public static ItemStack drop(Generator generator, Location at, ItemStack item) {
        IArena arena = ArenaRegistry.byWorld(generator.getLocation().getWorld());
        ItemStack result = ApiEvents.generatorDrop(arena, generator, item);
        if (result == null || result.getType().isAir() || result.getAmount() < 1) return null;
        at.getWorld().dropItem(at, result);
        return result;
    }
}
