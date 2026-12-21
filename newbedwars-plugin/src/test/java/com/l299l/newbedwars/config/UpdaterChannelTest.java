package com.l299l.newbedwars.config;

import com.l299l.newbedwars.update.UpdateSettings;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UpdaterChannelTest {
    private static final Logger LOGGER = Logger.getLogger("test");

    private String channelAfterKeep(Path dir, String yaml) throws IOException {
        File file = dir.resolve("config.yml").toFile();
        Files.writeString(file.toPath(), yaml);
        Updater.keepUpdateChannel(file, LOGGER);
        return YamlConfiguration.loadConfiguration(file).getString("Updates.Channel");
    }

    @Test
    void anExistingConfigWithoutTheKeyStaysOnBeta(@TempDir Path dir) throws IOException {
        assertEquals("BETA", channelAfterKeep(dir, "Updates:\n  Check: true\n"));
        assertEquals("BETA", channelAfterKeep(dir, "Language: en\n"));
    }

    @Test
    void aChosenChannelIsNotChanged(@TempDir Path dir) throws IOException {
        assertEquals("BETA", channelAfterKeep(dir, "Updates:\n  Channel: BETA\n"));
        assertEquals("ALPHA", channelAfterKeep(dir, "Updates:\n  Channel: ALPHA\n"));
        assertEquals("RELEASE", channelAfterKeep(dir, "Updates:\n  Channel: RELEASE\n"));
    }

    @Test
    void newInstallsGetRelease() throws IOException {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("config.yml")) {
            YamlConfiguration bundled = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
            assertEquals("RELEASE", bundled.getString("Updates.Channel"));
        }
        assertEquals("RELEASE", UpdateSettings.DEFAULTS.channel().name());
    }
}
