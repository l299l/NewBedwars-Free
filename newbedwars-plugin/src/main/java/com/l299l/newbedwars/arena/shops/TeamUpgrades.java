package com.l299l.newbedwars.arena.shops;

import com.l299l.newbedwars.apiimpl.ApiEvents;
import com.l299l.newbedwars.arena.setup.DecoUtils;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.api.events.ShopOpenEvent;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.gui.GUISave;
import com.l299l.newbedwars.gui.configuration.game.guis.ShopGUI;
import com.l299l.newbedwars.config.data.json.JsonUtils;
import org.bukkit.Location;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public class TeamUpgrades {
    private final HashMap<Upgrade, Integer> upgrades;
    private final Location location;
    private LivingEntity npc;
    private BukkitTask npcWatchdog;
    private BukkitTask healPoolTask;
    private final UUID uuid;
    private final EntityType entityType;
    private final Team team;

    public TeamUpgrades(Location location, EntityType entityType, Team team) {
        upgrades = new HashMap<>();
        this.location = location;
        this.entityType = entityType;
        this.team = team;
        uuid = UUID.randomUUID();
    }

    public TeamUpgrades(Location location, EntityType entityType, Team team, UUID uuid) {
        upgrades = new HashMap<>();
        this.location = location;
        this.entityType = entityType;
        this.team = team;
        this.uuid = uuid;
    }

    public void start() {
        initUpgrades();
        location.getChunk().load(true);
        location.getWorld().getNearbyEntities(location, 1.5, 1.5, 1.5).stream()
                .filter(e -> e.getType() == entityType)
                .forEach(Entity::remove);
        location.getChunk().setForceLoaded(true);
        spawnNpc();
        npcWatchdog = new BukkitRunnable() {
            @Override
            public void run() {
                if (npc == null || !npc.isValid()) {
                    spawnNpc();
                } else {
                    NpcNames.refresh(npc, Msg.UPGRADES_NPC_NAME, team);
                    if (TeamShop.drifted(npc.getLocation(), location)) npc.teleport(location);
                    if (npc.getFireTicks() > 0) {
                        npc.setFireTicks(0);
                        npc.setVisualFire(false);
                    }
                }
            }
        }.runTaskTimer(NewBedwars.plugin, 20L, 20L);
    }

    private void spawnNpc() {
        if (npc != null && npc.isValid()) {
            npc.remove();
        }
        npc = (LivingEntity) location.getWorld().spawnEntity(location, entityType);
        DecoUtils.makeAdult(npc);
        npc.setInvulnerable(true);
        NpcNames.apply(npc, Msg.UPGRADES_NPC_NAME, team);
        npc.setCustomNameVisible(true);
        npc.setSilent(true);
        npc.setGravity(false);
        npc.setPersistent(true);
        npc.setAI(false);
        npc.setCollidable(false);
        npc.setCanPickupItems(false);
        npc.setVisualFire(false);
        npc.setFireTicks(0);
        npc.setRotation(location.getYaw(), 0f);
    }

    public void stop() {
        if (npcWatchdog != null) {
            npcWatchdog.cancel();
            npcWatchdog = null;
        }
        if (healPoolTask != null) {
            healPoolTask.cancel();
            healPoolTask = null;
        }
        location.getChunk().setForceLoaded(false);
        if (npc != null) {
            npc.remove();
            npc = null;
        }

        upgrades.clear();
    }

    public Integer getUpgradeLevel(Upgrade upgrade) {
        return upgrades.getOrDefault(upgrade, 0);
    }

    public Map<String, Integer> levelsSnapshot(boolean traps) {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (Upgrade upgrade : Upgrade.values()) {
            int level = getUpgradeLevel(upgrade);
            if (level > 0 && upgrade.handler().isTrap() == traps) result.put(upgrade.name(), level);
        }
        return result;
    }

    public void upgrade(Upgrade upgrade) {
        upgrades.put(upgrade, getUpgradeLevel(upgrade) + 1);
        if (!upgrade.handler().isTrap()) upgrade.handler().onPurchase(this, team, getUpgradeLevel(upgrade));
    }

    public void triggerTraps(Player enemy, IArena arena) {
        for (Upgrade upgrade : Upgrade.values()) {
            if (!upgrade.handler().isTrap() || getUpgradeLevel(upgrade) <= 0) continue;
            if (!ApiEvents.trapTrigger(arena, team, enemy, upgrade.name())) continue;
            if (getUpgradeLevel(upgrade) <= 0) continue;
            upgrades.put(upgrade, getUpgradeLevel(upgrade) - 1);
            upgrade.handler().trigger(enemy, team, arena);
        }
    }

    public boolean setLevel(Upgrade upgrade, int level) {
        int current = getUpgradeLevel(upgrade);
        if (level == current) return true;
        if (upgrade.handler().isTrap()) {
            upgrades.put(upgrade, Math.max(0, level));
            return true;
        }
        if (level < current) return false;
        for (int i = current; i < level; i++) upgrade(upgrade);
        return true;
    }

    void startHealPool() {
        if (healPoolTask != null) healPoolTask.cancel();
        healPoolTask = new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : team.getPlayers()) {
                    if (team.isInBase(player.getLocation())) {

                        PotionEffect existing = player.getPotionEffect(PotionEffectType.REGENERATION);
                        if (existing == null || existing.getDuration() <= 50) {
                            player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 200, 0, true, false));
                        }
                    }
                }
            }
        }.runTaskTimer(NewBedwars.plugin, 0L, 10L);
    }

    public void applyPlayerUpgrades(Player player) {
        for (Upgrade upgrade : Upgrade.values()) {
            int level = getUpgradeLevel(upgrade);
            if (level > 0 && upgrade.handler().reapplyOnRespawn()) upgrade.handler().apply(player, team, level);
        }
    }

    public boolean open(Player player) {
        IArena arena = ArenaRegistry.byWorld(player.getWorld());
        GUISave save = arena.getPlayer(player.getUniqueId()).getPlayerUpgradesGui();
        if (save == null) return false;
        if (!ApiEvents.shopOpen(arena, player, ShopOpenEvent.Kind.UPGRADES, arena.getTeam(player))) return false;
        ShopGUI gui = new ShopGUI(NewBedwars.plugin.getGuiManager(), player, save, null);
        player.openInventory(gui.getInventory());
        return true;
    }

    public Location getLocation() {
        return location;
    }

    public LivingEntity getNpc() {
        return npc;
    }

    public UUID getUuid() {
        return uuid;
    }

    public EntityType getEntityType() {
        return entityType;
    }

    public Team getTeam() {
        return team;
    }
    public String toJson() {
        String sb = "{" +
                "\"location\": " + JsonUtils.locationToJson(location) + "," +
                "\"uuid\": \"" + uuid + "\"," +
                "\"entityType\": \"" + entityType + "\"" +
                "}";
        return sb;
    }

    private void initUpgrades() {
        for (Upgrade up : Upgrade.values()) {
            upgrades.put(up, 0);
        }
    }
}
