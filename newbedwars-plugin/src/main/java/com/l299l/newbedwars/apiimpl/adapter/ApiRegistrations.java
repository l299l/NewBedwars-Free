package com.l299l.newbedwars.apiimpl.adapter;

import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class ApiRegistrations {
    private static final Logger LOG = Logger.getLogger("NewBedwars");

    public enum Kind {
        PHASE_ACTION, SHOP_LOGIC, COMMAND, UPGRADE, ARMOR_TIER, PLACEHOLDER, MESSAGES, PARTY_PROVIDER, OTHER
    }

    private record Entry(Kind kind, String key, Runnable undo) {
    }

    private final Map<Plugin, List<Entry>> undo = new HashMap<>();

    public static String normalize(String key) {
        return key == null ? "" : key.trim().toUpperCase(Locale.ROOT);
    }

    public synchronized void add(Plugin owner, Runnable undoAction) {
        add(owner, Kind.OTHER, "", undoAction);
    }

    public synchronized void add(Plugin owner, Kind kind, String key, Runnable undoAction) {
        undo.computeIfAbsent(owner, p -> new ArrayList<>()).add(new Entry(kind, normalize(key), undoAction));
    }

    public synchronized boolean has(Plugin owner, Kind kind, String key) {
        List<Entry> entries = undo.get(owner);
        if (entries == null) return false;
        String wanted = normalize(key);
        for (Entry entry : entries) {
            if (entry.kind() == kind && entry.key().equals(wanted)) return true;
        }
        return false;
    }

    public synchronized boolean release(Plugin owner, Kind kind, String key) {
        List<Entry> entries = undo.get(owner);
        if (entries == null) return false;
        String wanted = normalize(key);
        for (int i = entries.size() - 1; i >= 0; i--) {
            Entry entry = entries.get(i);
            if (entry.kind() != kind || !entry.key().equals(wanted)) continue;
            entries.remove(i);
            if (entries.isEmpty()) undo.remove(owner);
            entry.undo().run();
            return true;
        }
        return false;
    }

    public synchronized void releaseAll(Plugin owner) {
        List<Entry> actions = undo.remove(owner);
        if (actions == null) return;
        for (int i = actions.size() - 1; i >= 0; i--) {
            try {
                actions.get(i).undo().run();
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Could not remove a registration of " + owner.getName(), e);
            }
        }
    }
}
