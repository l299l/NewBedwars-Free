package com.l299l.newbedwars.config.data;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.view.NetworkMode;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.shops.upgrades.UpgradePricing;
import com.l299l.newbedwars.config.StorageType;
import com.l299l.newbedwars.config.data.json.PlayerDataJson;
import com.l299l.newbedwars.config.data.json.PlayerStatsDataJson;
import com.l299l.newbedwars.config.data.json.arenas.ArenaDataManager;
import com.l299l.newbedwars.config.data.sql.PlayerDataSql;
import com.l299l.newbedwars.config.data.yaml.guis.GUIDataManager;
import com.l299l.newbedwars.config.data.yaml.items.ItemsDataManager;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.gui.GUISave;
import com.l299l.newbedwars.player.PlayerStats;
import com.l299l.newbedwars.player.AddonData;
import com.l299l.newbedwars.player.PlayerManager;
import com.l299l.newbedwars.utils.MainThread;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.Bukkit;
import org.bukkit.World;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class DataManager {
    private final StorageType storageType;
    private final PlayerDataJson playerDataJson;
    private final PlayerStatsDataJson playerStatsDataJson;

    private final PlayerDataSql playerDataSql;
    private final ArenaDataManager arenaDataManager;
    private final ItemsDataManager itemsDataManager;
    private final GUIDataManager guiDataManager;
    private final UpgradePricing upgradePricing;

    public DataManager() {
        arenaDataManager = new ArenaDataManager();
        itemsDataManager = new ItemsDataManager();
        guiDataManager = new GUIDataManager();
        upgradePricing = new UpgradePricing();
        playerStatsDataJson = new PlayerStatsDataJson();
        this.storageType = Properties.StorageType;

        playerDataJson = new PlayerDataJson();
        playerDataSql = storageType == StorageType.MYSQL ? new PlayerDataSql(NewBedwars.plugin) : null;
    }

    public void load(Map<String, Object> legacyUpgradePrices) {
        playerDataJson.load();
        playerStatsDataJson.load();
        if (playerDataSql != null) playerDataSql.load();
        else saveAddonDataOnWrite();
        upgradePricing.load(legacyUpgradePrices);
        itemsDataManager.load();
        guiDataManager.load();
    }

    public PlayerDataSql getPlayerDataSql() {
        return playerDataSql;
    }

    private void saveAddonDataOnWrite() {
        PlayerManager players = NewBedwars.plugin.getPlayerManager();
        AddonData addons = players == null ? null : players.getAddonData();
        if (addons == null) return;
        AtomicBoolean queued = new AtomicBoolean();
        addons.onWrite(false, () -> {
            if (!queued.compareAndSet(false, true)) return;
            boolean scheduled = MainThread.run(NewBedwars.plugin, () -> {
                queued.set(false);
                if (addons.takeDirty()) playerDataJson.save();
            });
            if (!scheduled) queued.set(false);
        });
    }

    public void stop() {
        if (playerDataSql != null) {
            playerDataSql.stop();
            return;
        }
        PlayerManager players = NewBedwars.plugin == null ? null : NewBedwars.plugin.getPlayerManager();
        AddonData addons = players == null ? null : players.getAddonData();
        if (addons != null && addons.takeDirty()) {
            playerDataJson.save();
            IOExecutor.flush();
        }
    }

    public void playerChanged(String name) {
        if (playerDataSql != null) playerDataSql.savePlayer(name);
    }

    public void recordGameResult(UUID id, String name, PlayerStats delta) {
        if (playerDataSql != null) {
            playerDataSql.recordGame(id, name, delta);
            playerDataSql.refreshLeaderboards();
        }
    }

    public void loadArenas() {
        if (Properties.NetworkMode == NetworkMode.LOBBY) {

            Bukkit.getLogger().info("[NewBedwars] Network.Mode is LOBBY: arenas are not loaded on this server");
            return;
        }
        arenaDataManager.load();
    }
    public ArenaDataManager getArenaDataManager() {
        return arenaDataManager;
    }

    public void unloadArenas() {
        for (World arenaWorld : ArenaRegistry.worlds()) {
            boolean correct = Bukkit.getServer().unloadWorld(arenaWorld, false);
            if (!correct) {
                Bukkit.getServer().getLogger().severe("Could not unload arena world " + arenaWorld.getName());
            }
        }
    }

    public void save() {
        savePlayerData();
        savePlayerStats();
        arenaDataManager.save();
        unloadArenas();
    }

    public void savePlayerData() {
        if (playerDataSql != null) {
            playerDataSql.saveOnlinePlayers();
        } else {
            playerDataJson.save();
        }
    }

    public void savePlayerStats() {
        if (playerDataSql == null) playerStatsDataJson.save();
    }

    public ItemsDataManager getItemsDataManager() {
        return itemsDataManager;
    }

    public UpgradePricing getUpgradePricing() {
        return upgradePricing;
    }

    public GUIDataManager getGuiDataManager() {
        return guiDataManager;
    }

    public List<GUISave> getGuiData() {
        return guiDataManager.getGuiSaves();
    }
}
