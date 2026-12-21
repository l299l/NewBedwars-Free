package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.config.Languages;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ApiMessages {
    private final Map<Plugin, Map<String, Map<String, String>>> byOwner = new LinkedHashMap<>();

    public synchronized void register(Plugin owner, String language, Map<String, String> messages) {
        if (owner == null) throw new IllegalArgumentException("owner is null");
        if (language == null) throw new IllegalArgumentException("unknown language");
        Map<String, String> copy = new HashMap<>();
        if (messages != null) {
            for (Map.Entry<String, String> e : messages.entrySet()) {
                if (e.getKey() == null || e.getValue() == null) continue;
                copy.put(e.getKey(), e.getValue());
            }
        }
        byOwner.computeIfAbsent(owner, o -> new LinkedHashMap<>()).put(language, copy);
    }

    public synchronized void merge(Plugin owner, String language, Map<String, String> messages) {
        if (owner == null) throw new IllegalArgumentException("owner is null");
        if (language == null) throw new IllegalArgumentException("unknown language");
        Map<String, String> merged = new HashMap<>();
        Map<String, Map<String, String>> byLanguage = byOwner.get(owner);
        if (byLanguage != null && byLanguage.get(language) != null) merged.putAll(byLanguage.get(language));
        if (messages != null) {
            for (Map.Entry<String, String> e : messages.entrySet()) {
                if (e.getKey() == null || e.getValue() == null) continue;
                merged.put(e.getKey(), e.getValue());
            }
        }
        byOwner.computeIfAbsent(owner, o -> new LinkedHashMap<>()).put(language, merged);
    }

    public synchronized void release(Plugin owner) {
        byOwner.remove(owner);
    }

    public synchronized boolean release(Plugin owner, String language) {
        Map<String, Map<String, String>> byLanguage = byOwner.get(owner);
        if (byLanguage == null || byLanguage.remove(language) == null) return false;
        if (byLanguage.isEmpty()) byOwner.remove(owner);
        return true;
    }

    public synchronized String find(String language, String key) {
        if (key == null) return null;
        List<Map<String, Map<String, String>>> owners = new ArrayList<>(byOwner.values());
        for (int i = owners.size() - 1; i >= 0; i--) {
            String value = lookup(owners.get(i), language, key);
            if (value != null) return value;
        }
        for (int i = owners.size() - 1; i >= 0; i--) {
            String value = lookup(owners.get(i), Languages.ENGLISH, key);
            if (value != null) return value;
        }
        return null;
    }

    private static String lookup(Map<String, Map<String, String>> languages, String language, String key) {
        Map<String, String> messages = languages.get(language);
        String value = messages == null ? null : messages.get(key);
        return value == null || value.isEmpty() ? null : value;
    }
}
