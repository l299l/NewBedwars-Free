package com.l299l.newbedwars.config;

import com.l299l.newbedwars.NewBedwars;
import io.papermc.paper.plugin.configuration.PluginMeta;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UpdaterLanguageKeysTest {
    @AfterEach
    void tearDown() {
        NewBedwars.plugin = null;
        Languages.reset();
    }

    private void setUp(Path dir) throws Exception {
        NewBedwars plugin = mock(NewBedwars.class);
        NewBedwars.plugin = plugin;
        when(plugin.getDataFolder()).thenReturn(dir.toFile());
        PluginMeta meta = mock(PluginMeta.class);
        when(meta.getVersion()).thenReturn("test");
        when(plugin.getPluginMeta()).thenReturn(meta);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("test"));
        when(plugin.getResource(anyString())).thenAnswer(i -> getClass().getClassLoader().getResourceAsStream(i.getArgument(0, String.class)));
        Files.createDirectories(dir.resolve("language"));
        for (String lang : Languages.BUNDLED) {
            try (InputStream in = getClass().getClassLoader().getResourceAsStream("language/" + lang + ".yml")) {
                Files.write(dir.resolve("language/" + lang + ".yml"), in.readAllBytes());
            }
        }
    }

    private void append(Path dir, String lang, String text) throws Exception {
        Path file = dir.resolve("language/" + lang + ".yml");
        Files.writeString(file, Files.readString(file, StandardCharsets.UTF_8) + "\n" + text + "\n", StandardCharsets.UTF_8);
    }

    private YamlConfiguration load(Path dir, String lang) {
        return YamlConfiguration.loadConfiguration(new File(dir.toFile(), "language/" + lang + ".yml"));
    }

    @Test
    void customKeysSurviveUpdate(@TempDir Path dir) throws Exception {
        setUp(dir);
        append(dir, "en", "MyKey: \"hello\"\nMySection:\n  Inner: \"deep\"");
        append(dir, "ru", "MyKey: \"privet\"");

        Updater updater = new Updater();
        updater.reloadLanguages();
        updater.reloadLanguages();

        assertEquals("hello", load(dir, "en").getString("MyKey"));
        assertEquals("deep", load(dir, "en").getString("MySection.Inner"));
        assertEquals("privet", load(dir, "ru").getString("MyKey"));
        assertTrue(load(dir, "en").contains("Cmd-join-Description"));
    }

    @Test
    void removedKeysStayRemoved(@TempDir Path dir) throws Exception {
        setUp(dir);
        append(dir, "en", "HelpDesc-join: \"Old join\"\nArenaUsageDesc-create: \"Old create\"\nMyKey: \"x\"");

        new Updater().reloadLanguages();

        YamlConfiguration en = load(dir, "en");
        assertFalse(en.contains("HelpDesc-join"));
        assertFalse(en.contains("ArenaUsageDesc-create"));
        assertEquals("x", en.getString("MyKey"));
    }

    @Test
    void customisedOldHelpTextMovesToNewKey(@TempDir Path dir) throws Exception {
        setUp(dir);
        append(dir, "en", "HelpDesc-join: \"My join text\"\nArenaUsageDesc-create: \"My create text\"");

        new Updater().reloadLanguages();

        YamlConfiguration en = load(dir, "en");
        assertEquals("My join text", en.getString("Cmd-join-Description"));
        assertEquals("My create text", en.getString("Cmd-create-Description"));
        assertFalse(en.contains("HelpDesc-join"));
    }

    @Test
    void customisedNewKeyIsNotOverwrittenByOldText(@TempDir Path dir) throws Exception {
        setUp(dir);
        Path file = dir.resolve("language/en.yml");
        String text = Files.readString(file, StandardCharsets.UTF_8).replace("Cmd-join-Description: \"Join an arena.\"", "Cmd-join-Description: \"Mine\"");
        Files.writeString(file, text + "\nHelpDesc-join: \"Old\"\n", StandardCharsets.UTF_8);

        new Updater().reloadLanguages();

        assertEquals("Mine", load(dir, "en").getString("Cmd-join-Description"));
    }
}
