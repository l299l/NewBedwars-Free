package com.l299l.newbedwars.apiimpl;

import com.google.gson.JsonObject;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.view.ExtraData;
import com.l299l.newbedwars.config.data.DataManager;
import com.l299l.newbedwars.config.data.sql.PlayerDataSql;
import com.l299l.newbedwars.player.AddonData;
import com.l299l.newbedwars.player.PlayerManager;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ApiPlayerDataTest {
    private final PlayerManager players = new PlayerManager();
    private final AddonData data = players.getAddonData();
    private final ApiPlayerData api = new ApiPlayerData();
    private final UUID id = UUID.randomUUID();
    private final Player player = mock(Player.class);
    private final DataManager dataManager = mock(DataManager.class);
    private MockedStatic<Bukkit> bukkit;

    @BeforeEach
    void setUp() {
        NewBedwars plugin = mock(NewBedwars.class);
        when(plugin.getPlayerManager()).thenReturn(players);
        when(plugin.getDataManager()).thenReturn(dataManager);
        NewBedwars.plugin = plugin;
        when(player.getUniqueId()).thenReturn(id);
        when(player.isOnline()).thenReturn(true);
        BukkitScheduler scheduler = mock(BukkitScheduler.class);
        when(scheduler.runTaskLater(any(Plugin.class), any(Runnable.class), anyLong())).thenReturn(mock(BukkitTask.class));
        bukkit = mockStatic(Bukkit.class);
        bukkit.when(Bukkit::getServer).thenReturn(mock(Server.class));
        bukkit.when(Bukkit::isPrimaryThread).thenReturn(true);
        bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
    }

    @AfterEach
    void tearDown() {
        bukkit.close();
        NewBedwars.plugin = null;
    }

    private static Plugin addon(String name) {
        Plugin plugin = mock(Plugin.class);
        when(plugin.getName()).thenReturn(name);
        return plugin;
    }

    @Test
    void addonsHaveTheirOwnNamespace() {
        ExtraData perks = api.of(addon("Perks"), player);
        perks.set("coins", 5);
        assertEquals(5, api.of(addon("Perks"), player).getInt("coins", 0));
        assertEquals(0, api.of(addon("Other"), player).getInt("coins", 0));
        assertTrue(data.takeDirty());
        perks.remove("coins");
        assertFalse(perks.has("coins"));
    }

    @Test
    void limitsAreEnforced() {
        ExtraData perks = api.of(addon("Perks"), player);
        perks.set("k".repeat(64), 1);
        assertThrows(IllegalArgumentException.class, () -> perks.set("k".repeat(65), 1));
        assertThrows(IllegalArgumentException.class, () -> perks.set("", true));
        assertThrows(IllegalArgumentException.class, () -> perks.set("a ", 1.5));
        perks.set("big", "x".repeat(64 * 1024));
        assertThrows(IllegalArgumentException.class, () -> perks.set("big", "x".repeat(64 * 1024 + 1)));
        assertThrows(IllegalArgumentException.class, () -> perks.set("big", "ż".repeat(33 * 1024)));
        for (int i = perks.keys().size(); i < 256; i++) perks.set("n" + i, i);
        assertThrows(IllegalArgumentException.class, () -> perks.set("one-more", 1));
        perks.set("big", "small");
        api.of(addon("Other"), player).set("one-more", 1);
    }

    @Test
    void onlinePlayersOnlyAndWritesNeedTheMainThread() {
        ExtraData perks = api.of(addon("Perks"), player);
        bukkit.when(Bukkit::isPrimaryThread).thenReturn(false);
        assertEquals(1, perks.getInt("coins", 1));
        assertThrows(IllegalStateException.class, () -> perks.set("coins", 1));
        when(player.isOnline()).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> api.of(addon("Perks"), player));
    }

    @Test
    void withMysqlWritesAreRefusedUntilTheDataArrived() {
        data.onWrite(true, () -> {});
        ExtraData perks = api.of(addon("Perks"), player);
        assertThrows(IllegalStateException.class, () -> perks.set("coins", 1));
        JsonObject root = new JsonObject();
        JsonObject values = new JsonObject();
        values.addProperty("coins", 10);
        root.add("Perks", values);
        data.install(id, root);
        assertEquals(10, perks.getInt("coins", 0));
        perks.set("coins", 11);
        assertEquals(1, data.pending().size());
    }

    @Test
    @SuppressWarnings("unchecked")
    void offlineDataIsLoadedAndItsChangesAreSaved() {
        data.onWrite(true, () -> {});
        PlayerDataSql sql = mock(PlayerDataSql.class);
        when(dataManager.getPlayerDataSql()).thenReturn(sql);
        doAnswer(i -> {
            JsonObject root = new JsonObject();
            i.<Consumer<JsonObject>>getArgument(1).accept(root);
            return null;
        }).when(sql).readAddonData(eq(id), any(), any());
        CompletableFuture<ExtraData> future = api.load(addon("Perks"), id);
        ExtraData offline = future.join();
        offline.set("title", "Hero");
        assertEquals("Hero", offline.getString("title", null));
        assertNull(data.peek(id));
        assertEquals("\"Hero\"", data.pending().values().iterator().next().value());
        offline.remove("title");
        assertNull(data.pending().values().iterator().next().value());
    }

    @Test
    void offlineDataWithJsonStorageNeedsNoLoading() {
        api.load(addon("Perks"), id).join().set("coins", 2);
        assertEquals(2, api.of(addon("Perks"), player).getInt("coins", 0));
    }
}
