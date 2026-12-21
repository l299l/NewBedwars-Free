package com.l299l.newbedwars.player;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class AddonData {

    public record Key(UUID player, String owner, String key) {}

    public static final class Write {
        private final String value;

        private Write(String value) {
            this.value = value;
        }

        public String value() {
            return value;
        }
    }

    private final Map<UUID, JsonObject> roots = new ConcurrentHashMap<>();
    private final Set<UUID> loaded = ConcurrentHashMap.newKeySet();
    private final Map<Key, Write> pending = new ConcurrentHashMap<>();
    private final Map<UUID, Long> versions = new ConcurrentHashMap<>();
    private volatile boolean remote;
    private volatile boolean dirty;
    private volatile Runnable onWrite = () -> {};

    public void onWrite(boolean remote, Runnable onWrite) {
        this.remote = remote;
        this.onWrite = onWrite;
    }

    public boolean isRemote() {
        return remote;
    }

    public JsonObject peek(UUID player) {
        return roots.get(player);
    }

    public JsonObject root(UUID player) {
        return roots.computeIfAbsent(player, id -> new JsonObject());
    }

    public Map<UUID, JsonObject> all() {
        return roots;
    }

    public boolean isLoaded(UUID player) {
        return !remote || loaded.contains(player);
    }

    public long version(UUID player) {
        return versions.getOrDefault(player, 0L);
    }

    public void changed(UUID player, JsonObject root, String owner, String key) {
        if (remote) {
            JsonElement space = root.get(owner);
            JsonElement value = space == null || !space.isJsonObject() ? null : space.getAsJsonObject().get(key);
            versions.merge(player, 1L, Long::sum);
            pending.put(new Key(player, owner, key), new Write(value == null ? null : value.toString()));
        } else {
            dirty = true;
        }
        onWrite.run();
    }

    public Map<Key, Write> pending() {
        return pending;
    }

    public JsonObject snapshot(UUID player, Map<String, Map<String, String>> rows) {
        JsonObject root = new JsonObject();
        rows.forEach((owner, values) -> values.forEach((key, value) -> put(root, owner, key, value)));
        pending.forEach((k, write) -> {
            if (k.player().equals(player)) put(root, k.owner(), k.key(), write.value());
        });
        return root;
    }

    private static void put(JsonObject root, String owner, String key, String value) {
        JsonElement space = root.get(owner);
        JsonObject values = space != null && space.isJsonObject() ? space.getAsJsonObject() : new JsonObject();
        if (value == null) {
            values.remove(key);
        } else {
            try {
                values.add(key, JsonParser.parseString(value));
            } catch (RuntimeException e) {
                return;
            }
        }
        if (values.size() == 0) root.remove(owner);
        else root.add(owner, values);
    }

    public void install(UUID player, JsonObject root) {
        roots.put(player, root);
        loaded.add(player);
    }

    public void evict(UUID player) {
        loaded.remove(player);
        roots.remove(player);
    }

    public void clear() {
        loaded.clear();
        roots.clear();
        dirty = false;
    }

    public boolean takeDirty() {
        boolean was = dirty;
        dirty = false;
        return was;
    }
}
