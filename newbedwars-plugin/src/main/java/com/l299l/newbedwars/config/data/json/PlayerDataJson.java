package com.l299l.newbedwars.config.data.json;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import com.l299l.newbedwars.player.AddonData;
import com.l299l.newbedwars.player.PlayerManager;
import com.google.gson.internal.LinkedTreeMap;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.config.Languages;
import com.l299l.newbedwars.config.data.CorruptFiles;
import com.l299l.newbedwars.config.data.IOExecutor;
import com.l299l.newbedwars.config.data.json.arenas.AtomicFileWriter;
import com.l299l.newbedwars.player.PlayerProfile;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;

public class PlayerDataJson {
    private final AtomicReference<String> pending = new AtomicReference<>();
    private boolean saveBlocked;

    public void load(){
        File playerFile = new File(NewBedwars.plugin.getDataFolder(), "data/playersData.json");
        if (!playerFile.exists()) {
            save();
            return;
        }
        try (FileReader reader = new FileReader(playerFile)) {
            Object obj = new Gson().fromJson(reader, HashMap.class);
            if (obj == null) return;
            loadAddonData(playerFile);
            HashMap<String, PlayerProfile> hashPlayers = castToHashMap((HashMap<String, LinkedTreeMap>) obj);
            for (PlayerProfile profile : hashPlayers.values()) {
                NewBedwars.plugin.getPlayerManager().addPlayer(profile);
            }
        } catch (IOException | RuntimeException e) {
            NewBedwars.plugin.getLogger().log(Level.SEVERE, "Could not read " + playerFile.getPath() + "; player data will not be saved over it", e);
            saveBlocked = !CorruptFiles.moveAside(playerFile, NewBedwars.plugin.getLogger(), "saving player data is disabled");
        }
    }

    public void save() {
        if (saveBlocked) return;
        String json = serialize(NewBedwars.plugin.getPlayerManager());
        boolean schedule = pending.getAndSet(json) == null;
        if (!schedule) return;
        if (NewBedwars.plugin.isEnabled()) {
            IOExecutor.submit(this::flushPending);
        } else {
            flushPending();
        }
    }

    private void loadAddonData(File playerFile) throws IOException {
        AddonData addons = NewBedwars.plugin.getPlayerManager().getAddonData();
        if (addons == null) return;
        JsonElement tree = JsonParser.parseString(Files.readString(playerFile.toPath()));
        if (!tree.isJsonObject()) return;
        addons.clear();
        for (Map.Entry<String, JsonElement> entry : tree.getAsJsonObject().entrySet()) {
            if (!entry.getValue().isJsonObject()) continue;
            JsonElement data = entry.getValue().getAsJsonObject().get("addons");
            if (data == null || !data.isJsonObject()) continue;
            try {
                addons.install(UUID.fromString(entry.getKey()), data.getAsJsonObject());
            } catch (IllegalArgumentException e) {
                NewBedwars.plugin.getLogger().warning("Skipped addon data of " + entry.getKey() + ": not a UUID");
            }
        }
    }

    static String serialize(PlayerManager pm) {
        Gson gson = new Gson();
        Map<UUID, PlayerProfile> profiles = new HashMap<>(pm.getPlayers());
        AddonData addons = pm.getAddonData();
        if (addons == null || addons.all().values().stream().allMatch(data -> data.size() == 0)) return gson.toJson(profiles);
        JsonObject tree = gson.toJsonTree(profiles, new TypeToken<Map<UUID, PlayerProfile>>() {}.getType()).getAsJsonObject();
        addons.all().forEach((id, data) -> {
            if (data.size() == 0) return;
            JsonElement entry = tree.get(id.toString());
            if (entry == null) {
                entry = new JsonObject();
                tree.add(id.toString(), entry);
            }
            entry.getAsJsonObject().add("addons", data);
        });
        return gson.toJson(tree);
    }

    private void flushPending() {
        String json = pending.getAndSet(null);
        if (json == null) return;
        Path target = new File(NewBedwars.plugin.getDataFolder(), "data/playersData.json").toPath();
        try {
            AtomicFileWriter.write(target, json, null, 0);
        } catch (IOException e) {
            NewBedwars.plugin.getLogger().log(Level.SEVERE, "Could not write " + target, e);
        }
    }

    private HashMap<String, PlayerProfile> castToHashMap(HashMap<String, LinkedTreeMap> hashMap) {
        HashMap<String, PlayerProfile> newHashMap = new HashMap<>();
        for (String key : hashMap.keySet()) {
            LinkedTreeMap<String, Object> player = hashMap.get(key);
            Map<String, List<String>> fastBuyPerCat = new HashMap<>();
            Object rawFastBuy = player.get("fastBuyPerCategory");
            if (rawFastBuy instanceof LinkedTreeMap<?, ?> catMap) {
                for (Map.Entry<?, ?> entry : catMap.entrySet()) {
                    if (!(entry.getKey() instanceof String catId)) continue;
                    List<String> items = new ArrayList<>();
                    if (entry.getValue() instanceof List<?> list) {
                        for (Object o : list) { if (o instanceof String s) items.add(s); }
                    }
                    fastBuyPerCat.put(catId, items);
                }
            }
            if (!(player.get("id") instanceof String id)) continue;
            String language = player.get("language") instanceof String stored ? Languages.migrate(stored) : null;
            if (language == null) language = Languages.ENGLISH;
            newHashMap.put(key, new PlayerProfile(
                    UUID.fromString(id),
                    player.get("name") instanceof String name ? name : key,
                    language,
                    fastBuyPerCat
            ));
        }
        return newHashMap;
    }
}
