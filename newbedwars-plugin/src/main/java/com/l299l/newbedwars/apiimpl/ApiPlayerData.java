package com.l299l.newbedwars.apiimpl;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.view.ExtraData;
import com.l299l.newbedwars.apiimpl.view.ApiExtra;
import com.l299l.newbedwars.config.data.DataManager;
import com.l299l.newbedwars.config.data.sql.PlayerDataSql;
import com.l299l.newbedwars.player.AddonData;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;

final class ApiPlayerData {
    static final int MAX_KEY = 64;
    static final int MAX_VALUE_BYTES = 64 * 1024;
    static final int MAX_KEYS = 256;
    private static final long TIMEOUT_TICKS = 20L * 15;

    ExtraData of(Plugin owner, Player player) {
        String namespace = namespace(owner);
        if (player == null || !player.isOnline()) throw new IllegalArgumentException("the player is not online");
        UUID id = player.getUniqueId();
        AddonData data = data();
        JsonObject current = data.peek(id);
        if (current == null && data.isLoaded(id)) current = data.root(id);
        return view(data, id, namespace, current, false);
    }

    CompletableFuture<ExtraData> load(Plugin owner, UUID player) {
        String namespace = namespace(owner);
        if (player == null) throw new IllegalArgumentException("player is null");
        return ApiMaintenance.onMain(() -> {
            AddonData data = data();
            CompletableFuture<ExtraData> result = new CompletableFuture<>();
            if (data.isLoaded(player)) {
                result.complete(view(data, player, namespace, data.root(player), true));
                return result;
            }
            DataManager manager = NewBedwars.plugin.getDataManager();
            PlayerDataSql sql = manager == null ? null : manager.getPlayerDataSql();
            if (sql == null) throw new IllegalStateException("player data is not available");
            BukkitTask timeout = Bukkit.getScheduler().runTaskLater(NewBedwars.plugin,
                    () -> result.completeExceptionally(new TimeoutException("the database did not answer")), TIMEOUT_TICKS);
            sql.readAddonData(player, root -> {
                timeout.cancel();
                if (Bukkit.getPlayer(player) != null) data.install(player, root);
                result.complete(view(data, player, namespace, root, true));
            }, error -> {
                timeout.cancel();
                result.completeExceptionally(error);
            });
            return result;
        });
    }

    private static AddonData data() {
        return NewBedwars.plugin.getPlayerManager().getAddonData();
    }

    private static String namespace(Plugin owner) {
        if (owner == null) throw new IllegalArgumentException("owner is null");
        String name = owner.getName();
        if (name.length() > MAX_KEY) throw new IllegalArgumentException("plugin name is longer than " + MAX_KEY);
        return name;
    }

    static ExtraData view(AddonData data, UUID id, String namespace, JsonObject snapshot, boolean ready) {
        JsonObject own = snapshot != null ? snapshot : new JsonObject();
        boolean[] loaded = {ready};
        return new ApiExtra(() -> {
            JsonObject live = data.peek(id);
            return live != null ? live : own;
        }, namespace, key -> {
            JsonObject live = data.peek(id);
            data.changed(id, live != null ? live : own, namespace, key);
        }, (key, value) -> {
            if (!loaded[0]) {
                if (!data.isLoaded(id)) throw new IllegalStateException("the data of this player is not loaded yet");
                loaded[0] = true;
            }
            if (value == null) return;
            JsonObject live = data.peek(id);
            if (live == null && !data.isRemote()) data.install(id, own);
            check(data.peek(id) != null ? data.peek(id) : own, namespace, key, value);
        });
    }

    private static void check(JsonObject root, String namespace, String key, Object value) {
        if (key == null || key.isEmpty() || key.endsWith(" ") || key.codePointCount(0, key.length()) > MAX_KEY) {
            throw new IllegalArgumentException("a key has 1 to " + MAX_KEY + " characters and doesn't end with a space");
        }
        if (value instanceof String text && (text.length() > MAX_VALUE_BYTES
                || text.getBytes(StandardCharsets.UTF_8).length > MAX_VALUE_BYTES)) {
            throw new IllegalArgumentException("a value is at most " + MAX_VALUE_BYTES + " bytes");
        }
        JsonElement space = root.get(namespace);
        if (space != null && space.isJsonObject() && !space.getAsJsonObject().has(key)
                && space.getAsJsonObject().size() >= MAX_KEYS) {
            throw new IllegalArgumentException("at most " + MAX_KEYS + " keys per player");
        }
    }
}
