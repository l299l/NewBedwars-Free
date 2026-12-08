package com.l299l.newbedwars.config.properties;

import com.l299l.newbedwars.config.Languages;
import com.l299l.newbedwars.config.MessageChannel;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.text.TextParser;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class LangMessages {
    private final Map<String, FileConfiguration> configs;
    private volatile Map<String, Map<String, String>> raw = Map.of();

    public LangMessages(Map<String, FileConfiguration> configs) {
        this.configs = configs;
    }

    public LangMessages(FileConfiguration polishConf, FileConfiguration englishConf) {
        Map<String, FileConfiguration> map = new LinkedHashMap<>();
        map.put("en", englishConf);
        map.put("pl", polishConf);
        this.configs = map;
    }

    public Set<String> codes() {
        return Set.copyOf(configs.keySet());
    }

    public void reloadMessages() {
        Map<String, Map<String, String>> next = new LinkedHashMap<>();
        for (Map.Entry<String, FileConfiguration> entry : configs.entrySet()) {
            Map<String, String> map = new ConcurrentHashMap<>();
            FileConfiguration conf = entry.getValue();
            if (conf != null) {
                for (String key : conf.getKeys(false)) {
                    if (key.equals("CustomItemsNames")) continue;
                    String value = conf.getString(key);
                    map.put(key, value == null ? "" : value);
                }
                ConfigurationSection section = conf.getConfigurationSection("CustomItemsNames");
                if (section != null) {
                    for (String key : section.getKeys(false)) {
                        String value = section.getString(key);
                        if (value != null) map.put(key, value);
                    }
                }
            }
            next.put(entry.getKey(), map);
        }
        for (String code : Languages.BUNDLED) next.computeIfAbsent(code, c -> new ConcurrentHashMap<>());
        raw = next;
    }

    public String getRaw(String code, String key) {
        String result = getOwn(code, key);
        if (result == null || result.isEmpty()) {
            String fallback = getOwn(Languages.ENGLISH, key);
            if (fallback != null) return fallback;
        }
        return result != null ? result : "";
    }

    public String getOwn(String code, String key) {
        if (code == null || key == null) return null;
        Map<String, String> map = raw.get(code);
        return map == null ? null : map.get(key);
    }

    public String getMsg(String code, String text) {
        MessageChannel.Parsed parsed = MessageChannel.parse(getRaw(code, text));
        return TextOut.legacy(TextParser.parse(parsed.body()));
    }

    public String getMsgEnglish(String text) {
        return getOwn("en", text);
    }

    public String getMsgPolish(String text) {
        return getOwn("pl", text);
    }

    public void addCustomItemProperty(String name, String suffix) {
        Map<String, String> map = raw.get(Languages.ENGLISH);
        if (map != null) {
            map.putIfAbsent(name + suffix, name);
        }
    }

    public void setText(String code, String key, String value) {
        Map<String, String> map = raw.get(code);
        if (map == null) return;
        if (value == null || value.isEmpty()) {
            map.remove(key);
        } else {
            map.put(key, value);
        }
    }
}
