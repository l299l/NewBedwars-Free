package com.l299l.newbedwars.config.data.json;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.internal.LinkedTreeMap;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.player.PlayerManager;
import com.l299l.newbedwars.player.PlayerProfile;
import com.l299l.newbedwars.player.PlayerStats;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlayerAddonDataJsonTest {
    @TempDir
    Path folder;

    @AfterEach
    void tearDown() {
        NewBedwars.plugin = null;
    }

    private PlayerManager plugin() {
        PlayerManager pm = new PlayerManager();
        NewBedwars plugin = mock(NewBedwars.class);
        when(plugin.getDataFolder()).thenReturn(folder.toFile());
        when(plugin.getLogger()).thenReturn(Logger.getAnonymousLogger());
        when(plugin.getPlayerManager()).thenReturn(pm);
        NewBedwars.plugin = plugin;
        return pm;
    }

    @Test
    void addonDataRoundTripsWithAndWithoutAProfile() throws IOException {
        PlayerManager pm = plugin();
        UUID known = UUID.randomUUID();
        UUID unknown = UUID.randomUUID();
        pm.addPlayer(new PlayerProfile(known, "Leo", "pl", PlayerProfile.defaultFastBuy()));
        for (UUID id : new UUID[]{known, unknown}) {
            JsonObject values = new JsonObject();
            values.addProperty("coins", 3);
            pm.getAddonData().root(id).add("Perks", values);
        }
        String json = PlayerDataJson.serialize(pm);
        Files.createDirectories(folder.resolve("data"));
        Files.writeString(folder.resolve("data/playersData.json"), json);

        PlayerManager reloaded = plugin();
        new PlayerDataJson().load();
        assertEquals("pl", reloaded.getPlayer(known).language());
        assertNull(reloaded.getPlayer(unknown));
        for (UUID id : new UUID[]{known, unknown}) {
            assertEquals(3, reloaded.getAddonData().peek(id).getAsJsonObject("Perks").get("coins").getAsInt());
        }
    }

    @Test
    void theFileIsUnchangedWithoutAddonData() {
        PlayerManager pm = plugin();
        UUID id = UUID.randomUUID();
        pm.addPlayer(new PlayerProfile(id, "Leo", "pl", PlayerProfile.defaultFastBuy()));
        pm.getAddonData().root(id);
        assertEquals(new Gson().toJson(pm.getPlayers()), PlayerDataJson.serialize(pm));
        assertFalse(JsonParser.parseString(PlayerDataJson.serialize(pm)).getAsJsonObject()
                .getAsJsonObject(id.toString()).has("addons"));
    }

    @Test
    void oldStatsFilesLoadAndNewFieldsRoundTrip() {
        PlayerManager pm = new PlayerManager();
        UUID id = UUID.randomUUID();
        LinkedTreeMap<String, Object> old = new LinkedTreeMap<>();
        old.put("wins", 2.0);
        PlayerStatsDataJson.read(Map.of(id.toString(), old), pm);
        assertEquals(new PlayerStats(2, 0, 0, 0, 0, 0, 0), pm.getStats(id));

        PlayerStats full = new PlayerStats(1, 2, 3, 4, 5, 6, 7, 1, 8, 9L, 1_800_000_000_000L, 1_800_000_000_001L);
        pm.addStats(id, "Alex", full);
        String json = new Gson().toJson(PlayerStatsDataJson.toFile(pm));
        Map<String, LinkedTreeMap<String, Object>> raw = new Gson().fromJson(json,
                new com.google.gson.reflect.TypeToken<Map<String, LinkedTreeMap<String, Object>>>() {}.getType());
        PlayerManager reloaded = new PlayerManager();
        PlayerStatsDataJson.read(raw, reloaded);
        assertEquals(full, reloaded.getStats(id));
    }
}
