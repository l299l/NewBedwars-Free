package com.l299l.newbedwars.config;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.config.properties.LangMessages;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MessagesReloadTest {
    private static YamlConfiguration yaml(String content) {
        return YamlConfiguration.loadConfiguration(new StringReader(content));
    }

    @Test
    void holderCreatedBeforeReloadSeesNewTextsAndNewLanguages() {
        Map<String, FileConfiguration> confs = new LinkedHashMap<>();
        confs.put("en", yaml("Greeting: 'Hello'"));
        LangMessages lang = new LangMessages(confs);
        lang.reloadMessages();
        NewBedwars plugin = mock(NewBedwars.class);
        when(plugin.getLangMessages()).thenReturn(lang);
        Messages held = new Messages(plugin, null);
        assertEquals("Hello", held.getMsg("en", "Greeting"));

        confs.put("en", yaml("Greeting: 'Hi there'"));
        confs.put("it", yaml("Greeting: 'Ciao'"));
        lang.reloadMessages();

        assertEquals("Hi there", held.getMsg("en", "Greeting"));
        assertEquals("Ciao", held.getMsg("it", "Greeting"));
    }
}
