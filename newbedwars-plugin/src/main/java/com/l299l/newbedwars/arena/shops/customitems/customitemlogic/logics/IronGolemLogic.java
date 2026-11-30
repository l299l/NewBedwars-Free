package com.l299l.newbedwars.arena.shops.customitems.customitemlogic.logics;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.shops.customitems.customitemlogic.CustomLogic;
import com.l299l.newbedwars.arena.shops.customitems.customitemlogic.LogicType;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.config.properties.Properties;
import org.bukkit.Bukkit;
import com.l299l.newbedwars.arena.shops.NpcNames;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextRenderer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class IronGolemLogic implements CustomLogic {

    public static final NamespacedKey TEAM_GOLEM_KEY =
            new NamespacedKey(NewBedwars.plugin, "team_golem");
    public static final NamespacedKey GOLEM_OWNER_KEY =
            new NamespacedKey(NewBedwars.plugin, "team_golem_owner");

    private static final long TARGET_INTERVAL = 40L;

    private static final Map<String, BukkitTask> golemTasks = new HashMap<>();

    private static final Map<String, String> teamActiveGolem = new HashMap<>();

    @Override
    public boolean perform(Player player, IArena arena) {
        Team team = arena.getTeam(player);
        if (team == null) return false;

        String pdcKey = arena.getArenaName() + ":" + team.getName();

        if (!allowsMultipleGolems(arena) && hasActiveGolem(pdcKey)) {
            NewBedwars.plugin.getMessages().send(player, Msg.GOLEM_ALREADY_ACTIVE);
            return false;
        }

        long lifetime = getGolemLifetime();

        Location spawnLoc = player.getLocation();
        IronGolem golem = (IronGolem) spawnLoc.getWorld().spawnEntity(spawnLoc, EntityType.IRON_GOLEM);
        String golemUuid = golem.getUniqueId().toString();

        golem.setCustomNameVisible(true);
        golem.setRemoveWhenFarAway(false);
        golem.getPersistentDataContainer().set(TEAM_GOLEM_KEY, PersistentDataType.STRING, pdcKey);
        golem.getPersistentDataContainer().set(GOLEM_OWNER_KEY, PersistentDataType.STRING, player.getUniqueId().toString());

        golem.customName(golemName(team, lifetime));

        new BukkitRunnable() {
            long remaining = lifetime;
            @Override
            public void run() {
                if (!golem.isValid()) { cancel(); return; }
                remaining--;
                golem.customName(golemName(team, remaining));
            }
        }.runTaskTimer(NewBedwars.plugin, 20L, 20L);

        BukkitTask targetTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (!golem.isValid()) { cleanupGolem(golemUuid); cancel(); return; }
                Player nearest = null;
                double nearestDist = Double.MAX_VALUE;
                for (Team t : arena.getTeams().values()) {
                    if (t.equals(team)) continue;
                    for (Player p : t.getPlayers()) {
                        if (!p.isOnline() || !p.getWorld().equals(golem.getWorld())) continue;
                        double dist = p.getLocation().distanceSquared(golem.getLocation());
                        if (dist < nearestDist) { nearestDist = dist; nearest = p; }
                    }
                }
                if (nearest != null) ((Mob) golem).setTarget(nearest);
            }
        }.runTaskTimer(NewBedwars.plugin, TARGET_INTERVAL, TARGET_INTERVAL);
        golemTasks.put(golemUuid, targetTask);

        if (!allowsMultipleGolems(arena)) {
            teamActiveGolem.put(pdcKey, golemUuid);
        }

        new BukkitRunnable() {
            @Override public void run() { cleanupGolem(golemUuid); }
        }.runTaskLater(NewBedwars.plugin, lifetime * 20L);

        return true;
    }

    static Component golemName(Team team, long seconds) {
        NamedTextColor timeColor = seconds > 90 ? NamedTextColor.GREEN : seconds > 30 ? NamedTextColor.YELLOW : NamedTextColor.RED;
        Messages messages = NewBedwars.plugin.getMessages();
        Component name = NpcNames.teamName(Msg.GOLEM_NAME, team);
        Component time = Component.text(seconds + messages.rawText(null, null, Msg.UNIT_SECONDS_SHORT), timeColor);
        RenderContext ctx = RenderContext.server().with("name", name).with("seconds", time);
        return TextRenderer.render(messages.rawText(null, null, Msg.GOLEM_COUNTDOWN_NAME), ctx);
    }

    private static boolean hasActiveGolem(String teamKey) {
        String golemUuid = teamActiveGolem.get(teamKey);
        if (golemUuid == null) return false;

        try {
            Entity e = Bukkit.getEntity(UUID.fromString(golemUuid));
            if (e == null || !e.isValid()) {

                teamActiveGolem.remove(teamKey);
                return false;
            }
            return true;
        } catch (IllegalArgumentException ex) {
            teamActiveGolem.remove(teamKey);
            return false;
        }
    }

    private static long getGolemLifetime() {
        Integer configured = Properties.IronGolemLifetime;
        return (configured != null && configured > 0) ? configured.longValue() : 120L;
    }

    private static boolean allowsMultipleGolems(IArena arena) {
        if (arena.getGamerules() != null && arena.getGamerules().AllowMultipleGolems != null) {
            return arena.getGamerules().AllowMultipleGolems;
        }
        return false;
    }

    public static void cleanupGolem(String golemUuid) {

        BukkitTask t = golemTasks.remove(golemUuid);
        if (t != null && !t.isCancelled()) t.cancel();

        teamActiveGolem.values().remove(golemUuid);

        try {
            Entity e = Bukkit.getEntity(UUID.fromString(golemUuid));
            if (e != null && e.isValid()) e.remove();
        } catch (IllegalArgumentException e) {
            NewBedwars.plugin.getLogger().warning("Invalid golem id '" + golemUuid + "': " + e.getMessage());
        }
    }

    public static void cleanupAllForArena(String arenaName) {
        String prefix = arenaName + ":";

        new ArrayList<>(golemTasks.keySet()).forEach(uuid -> {
            try {
                Entity e = Bukkit.getEntity(UUID.fromString(uuid));
                if (e == null) {
                    golemTasks.remove(uuid);
                    return;
                }
                String key = getGolemKey(e);
                if (key != null && key.startsWith(prefix)) {
                    cleanupGolem(uuid);
                }
            } catch (IllegalArgumentException e) {
                NewBedwars.plugin.getLogger().warning("Invalid golem id '" + uuid + "': " + e.getMessage());
            }
        });

        teamActiveGolem.keySet().removeIf(teamKey -> teamKey.startsWith(prefix));
    }

    public static String getGolemKey(Entity entity) {
        return entity.getPersistentDataContainer().get(TEAM_GOLEM_KEY, PersistentDataType.STRING);
    }

    @Override
    public LogicType getType() { return LogicType.IRON_GOLEM; }
}
