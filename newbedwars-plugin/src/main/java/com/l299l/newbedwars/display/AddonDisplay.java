package com.l299l.newbedwars.display;

import net.kyori.adventure.text.Component;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.UnaryOperator;

public final class AddonDisplay {
    private static final AddonDisplay INSTANCE = new AddonDisplay();

    private record Entry(Component prefix, Component suffix, Component below) {
        boolean empty() {
            return prefix == null && suffix == null && below == null;
        }
    }

    private final Map<UUID, Map<Plugin, Entry>> entries = new ConcurrentHashMap<>();
    private volatile Runnable onChange = () -> {
    };

    public static AddonDisplay get() {
        return INSTANCE;
    }

    public void onChange(Runnable listener) {
        this.onChange = listener == null ? () -> {
        } : listener;
    }

    public synchronized void setPrefix(Plugin owner, UUID target, Component prefix) {
        update(owner, target, e -> new Entry(prefix == null ? Component.empty() : prefix, e.suffix(), e.below()));
    }

    public synchronized void setSuffix(Plugin owner, UUID target, Component suffix) {
        update(owner, target, e -> new Entry(e.prefix(), suffix == null ? Component.empty() : suffix, e.below()));
    }

    public synchronized void setBelow(Plugin owner, UUID target, Component text) {
        update(owner, target, e -> new Entry(e.prefix(), e.suffix(), text));
    }

    public synchronized void clearTag(Plugin owner, UUID target) {
        Map<Plugin, Entry> byOwner = entries.get(target);
        if (byOwner == null) return;
        Entry old = byOwner.get(owner);
        if (old == null) return;
        replace(byOwner, target, owner, new Entry(null, null, old.below()));
    }

    public synchronized void clearBelow(Plugin owner, UUID target) {
        Map<Plugin, Entry> byOwner = entries.get(target);
        if (byOwner == null) return;
        Entry old = byOwner.get(owner);
        if (old == null) return;
        replace(byOwner, target, owner, new Entry(old.prefix(), old.suffix(), null));
    }

    public synchronized void clearOwner(Plugin owner) {
        boolean changed = false;
        for (UUID target : new ArrayList<>(entries.keySet())) {
            Map<Plugin, Entry> byOwner = entries.get(target);
            if (byOwner != null && byOwner.remove(owner) != null) {
                changed = true;
                if (byOwner.isEmpty()) entries.remove(target);
            }
        }
        if (changed) onChange.run();
    }

    public synchronized void clearPlayer(UUID target) {
        if (entries.remove(target) != null) onChange.run();
    }

    public synchronized void clearAll() {
        entries.clear();
    }

    public boolean any() {
        return !entries.isEmpty();
    }

    public Component prefix(UUID target) {
        return latest(target, Entry::prefix);
    }

    public Component suffix(UUID target) {
        return latest(target, Entry::suffix);
    }

    public Component below(UUID target) {
        return latest(target, Entry::below);
    }

    private Component latest(UUID target, Function<Entry, Component> field) {
        Map<Plugin, Entry> byOwner = entries.get(target);
        if (byOwner == null) return null;
        Component found = null;
        synchronized (this) {
            for (Entry e : byOwner.values()) {
                Component value = field.apply(e);
                if (value != null) found = value;
            }
        }
        return found;
    }

    private void update(Plugin owner, UUID target, UnaryOperator<Entry> change) {
        Map<Plugin, Entry> byOwner = entries.computeIfAbsent(target, id -> new LinkedHashMap<>());
        Entry old = byOwner.getOrDefault(owner, new Entry(null, null, null));
        replace(byOwner, target, owner, change.apply(old));
    }

    private void replace(Map<Plugin, Entry> byOwner, UUID target, Plugin owner, Entry entry) {
        byOwner.remove(owner);
        if (!entry.empty()) byOwner.put(owner, entry);
        if (byOwner.isEmpty()) entries.remove(target);
        onChange.run();
    }
}
