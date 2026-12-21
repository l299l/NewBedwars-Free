package com.l299l.newbedwars.arena.generators;

import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.generators.leveling.CustomGeneratorSettings;
import com.l299l.newbedwars.utils.holograms.Hologram;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;


public class CustomGenerator implements Generator {
    private final Location location;
    private final String id;
    private BukkitTask task;
    private int dropped;
    private BukkitTask rotatingTask;
    private Hologram hologram;
    private GeneratorStand stand;

    public CustomGenerator(Location location, String id) {
        this.location = location;
        this.id = id;
    }

    public String getId() {
        return id;
    }

    private CustomGeneratorSettings settings() {
        IArena arena = ArenaRegistry.byWorld(location.getWorld());
        if (arena == null || arena.getGeneratorsLeveling() == null) return null;
        return arena.getGeneratorsLeveling().getCustomGenerator(id);
    }

    @Override
    public void start() {
        stopTasks();
        CustomGeneratorSettings settings = settings();
        if (settings == null) {
            NewBedwars.plugin.getLogger().warning("Custom generator " + id + " at " + location.getBlockX() + " "
                    + location.getBlockY() + " " + location.getBlockZ() + " is not defined in the generators file of its arena");
            return;
        }
        String title = GeneratorHologramText.of(NewBedwars.plugin.getMessages().rawText(null, null, Msg.CUSTOM_GENERATOR),
                settings.showNextSpawnTime());
        RenderContext named = RenderContext.server().with("name", settings.name());
        hologram = new Hologram(title, location.clone(), named.withText("delay", String.valueOf(settings.spawnDelay())));
        stand = new GeneratorStand(location, settings.display());
        final int[] remaining = {settings.spawnDelay()};
        task = new BukkitRunnable() {
            @Override
            public void run() {
                remaining[0]--;
                if (remaining[0] <= 0) {
                    remaining[0] = settings.spawnDelay();
                    ItemStack given = GeneratorDrops.drop(CustomGenerator.this, location.clone().add(0, 0.5, 0), new ItemStack(settings.item(), settings.amount()));
                    if (given != null) dropped += given.getAmount();
                }
                hologram.reload(named.withText("delay", String.valueOf(remaining[0])));
            }
        }.runTaskTimer(NewBedwars.plugin, 20, 20);
        rotatingTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (stand != null) stand.rotate();
            }
        }.runTaskTimer(NewBedwars.plugin, 0, 1);
    }

    private void stopTasks() {
        if (task != null) { task.cancel(); task = null; }
        if (rotatingTask != null) { rotatingTask.cancel(); rotatingTask = null; }
        if (hologram != null) { hologram.remove(); hologram = null; }
        if (stand != null) { stand.remove(); stand = null; }
    }

    @Override
    public Map<Material, Integer> maxAmounts() {
        CustomGeneratorSettings settings = settings();
        return settings == null ? Map.of() : Map.of(settings.item(), settings.amount());
    }

    @Override
    public double spawnDelaySeconds() {
        CustomGeneratorSettings settings = settings();
        return settings == null ? 0 : settings.spawnDelay();
    }

    @Override
    public int droppedItems() {
        return dropped;
    }

    @Override
    public void stop() {
        dropped = 0;
        stopTasks();
    }

    @Override
    public GeneratorType getType() {
        return GeneratorType.OTHER;
    }

    @Override
    public Location getLocation() {
        return location;
    }

    @Override
    public boolean upgrade() {
        return false;
    }

    @Override
    public boolean upgrade(Integer level) {
        return false;
    }
}
