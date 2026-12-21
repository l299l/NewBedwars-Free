package com.l299l.newbedwars.config;

import com.l299l.newbedwars.NewBedwars;
import io.papermc.paper.plugin.configuration.PluginMeta;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UpdaterCustomEntriesTest {
    @AfterEach
    void tearDown() {
        NewBedwars.plugin = null;
    }

    private File setUp(Path dir, String name) throws Exception {
        NewBedwars plugin = mock(NewBedwars.class);
        NewBedwars.plugin = plugin;
        when(plugin.getDataFolder()).thenReturn(dir.toFile());
        PluginMeta meta = mock(PluginMeta.class);
        when(meta.getVersion()).thenReturn("test");
        when(plugin.getPluginMeta()).thenReturn(meta);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("test"));
        when(plugin.getResource(anyString())).thenAnswer(i -> getClass().getClassLoader().getResourceAsStream(i.getArgument(0, String.class)));
        File file = new File(dir.toFile(), name);
        Files.createDirectories(file.getParentFile().toPath());
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(name)) {
            Files.write(file.toPath(), in.readAllBytes());
        }
        return file;
    }

    @Test
    void optionalKeysInsideBuiltInEntriesSurviveReload(@TempDir Path dir) throws Exception {
        File file = setUp(dir, "bossBars.yml");
        YamlConfiguration user = YamlConfiguration.loadConfiguration(file);
        user.set("BossBars.GameInProgress.Progress", "PHASE");
        user.set("BossBars.GameInProgress.Value", 0.5);
        user.set("BossBars.GameEnding.Progress", "COUNTDOWN");
        user.save(file);

        Updater updater = new Updater();
        updater.reloadBossBars();
        updater.reloadBossBars();

        FileConfiguration conf = YamlConfiguration.loadConfiguration(file);
        assertEquals("PHASE", conf.getString("BossBars.GameInProgress.Progress"));
        assertEquals(0.5, conf.getDouble("BossBars.GameInProgress.Value"));
        assertEquals("COUNTDOWN", conf.getString("BossBars.GameEnding.Progress"));
        assertTrue(conf.contains("BossBars.WaitingBeforeStart.Progress"));
        assertTrue(Files.readString(file.toPath(), StandardCharsets.UTF_8).startsWith("# ====="));
    }

    @Test
    void customTablistLayoutSurvivesReload(@TempDir Path dir) throws Exception {
        File file = setUp(dir, "tablists.yml");
        Files.writeString(file.toPath(), Files.readString(file.toPath(), StandardCharsets.UTF_8)
                + "  Mine:\n    Playing:\n      Header:\n        - \"hello {player}\"\n", StandardCharsets.UTF_8);

        Updater updater = new Updater();
        updater.reloadTablists();
        updater.reloadTablists();

        FileConfiguration conf = YamlConfiguration.loadConfiguration(file);
        assertNotNull(conf.getConfigurationSection("Layouts.Mine"));
        assertEquals("hello {player}", conf.getStringList("Layouts.Mine.Playing.Header").get(0));
        assertTrue(conf.contains("Layouts.Default.Playing"));
    }

    @Test
    void customGeneratorsSurviveStartAndReload(@TempDir Path dir) throws Exception {
        File file = setUp(dir, "generators/defaultGenerators.yml");
        Files.writeString(file.toPath(), Files.readString(file.toPath(), StandardCharsets.UTF_8)
                + "\nCustomGenerators:\n  # my apples\n  Apples:\n    Material: GOLDEN_APPLE\n    SpawnDelay: [5, 4]\n",
                StandardCharsets.UTF_8);

        Updater updater = new Updater();
        updater.reloadGeneratorsConfigurations();
        updater.reloadGeneratorsConfigurations();

        FileConfiguration conf = YamlConfiguration.loadConfiguration(file);
        assertEquals("GOLDEN_APPLE", conf.getString("CustomGenerators.Apples.Material"));
        assertEquals(List.of(5, 4), conf.getIntegerList("CustomGenerators.Apples.SpawnDelay"));
        String text = Files.readString(file.toPath(), StandardCharsets.UTF_8);
        assertTrue(text.contains("# my apples"));
        assertTrue(text.startsWith("# ====="));
        assertTrue(updater.getGeneratorsConfigurations().stream()
                .anyMatch(c -> c.contains("CustomGenerators.Apples")));
    }
}
