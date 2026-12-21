package com.l299l.newbedwars.config;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.common.update.Channel;
import com.tchristofferson.configupdater.ConfigUpdater;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Updater extends PluginFiles {
    private final Map<String, FileConfiguration> langConfs = new LinkedHashMap<>();
    private final Map<String, File> langFiles = new LinkedHashMap<>();
    private FileConfiguration bossBarsConf = null;
    private FileConfiguration scoreboardsConf = null;
    private FileConfiguration tablistsConf = null;
    private FileConfiguration animationsConf = null;
    private FileConfiguration teamsConf = null;
    private final List<FileConfiguration> generatorsConfigurations = new ArrayList<>();
    private FileConfiguration defaultGeneratorsConf = null;
    private final ClassLoader classLoader;
    private Map<String, Object> legacyUpgradePrices;
    private final File bossBarsFile = new File(NewBedwars.plugin.getDataFolder(), "bossBars.yml");
    private final File scoreboardFile = new File(NewBedwars.plugin.getDataFolder(), "scoreboards.yml");
    private final File tablistFile = new File(NewBedwars.plugin.getDataFolder(), "tablists.yml");
    private final File animationsFile = new File(NewBedwars.plugin.getDataFolder(), "animations.yml");
    private final File teamsFile = new File(NewBedwars.plugin.getDataFolder(), "teams.yml");
    private final File generatorsFolder = new File(NewBedwars.plugin.getDataFolder(), "generators");
    private final File generatorsFile = new File(NewBedwars.plugin.getDataFolder(), "generators/defaultGenerators.yml");
    private final Component error = Component.text("[NewBedwars]: ", NamedTextColor.RED)
            .append(Component.text("The language file could not be saved!", NamedTextColor.DARK_RED));

    public Updater() {
        classLoader = getClass().getClassLoader();
        for (String lang : Languages.BUNDLED) {
            langFiles.put(lang, languageFile(lang));
        }
    }

    public void updateConf() {
        File configFile = new File(NewBedwars.plugin.getDataFolder(), "config.yml");
        if (!usable(configFile)) {
            NewBedwars.plugin.reloadConfig();
            loadModes(null, null);
            return;
        }
        NewBedwars.plugin.saveDefaultConfig();
        ConfigurationSection legacy = YamlConfiguration.loadConfiguration(configFile)
                .getConfigurationSection("UpgradePrices");
        if (legacy != null) legacyUpgradePrices = legacy.getValues(false);
        Map<String, Object> raw = null;
        try {
            raw = ModesFile.parse(Files.readString(configFile.toPath(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            NewBedwars.plugin.getLogger().log(Level.WARNING, "Could not read config.yml", e);
        }
        loadModes(raw == null ? null : raw.get(ModesFile.PHASES), raw == null ? null : raw.get(ModesFile.MODES));
        keepUpdateChannel(configFile, NewBedwars.plugin.getLogger());
        try {
            ConfigUpdater.update(NewBedwars.plugin, "config.yml", configFile, Collections.emptyList());
        } catch (IOException e) {
            NewBedwars.plugin.getLogger().log(Level.WARNING, "Could not update config.yml", e);
        }
        NewBedwars.plugin.reloadConfig();
    }

    static void keepUpdateChannel(File configFile, Logger logger) {
        YamlConfiguration current = YamlConfiguration.loadConfiguration(configFile);
        if (current.getKeys(false).isEmpty() || current.isSet("Updates.Channel")) return;
        current.set("Updates.Channel", Channel.BETA.name());
        try {
            current.save(configFile);
        } catch (IOException e) {
            logger.log(Level.WARNING, "Could not save " + configFile.getPath(), e);
        }
    }

    private File languageFile(String code) {
        return new File(NewBedwars.plugin.getDataFolder(), "language/" + code + ".yml");
    }

    private List<String> languageCodes() {
        List<String> codes = new ArrayList<>(Languages.BUNDLED);
        File[] files = new File(NewBedwars.plugin.getDataFolder(), "language").listFiles();
        if (files != null) {
            List<String> custom = new ArrayList<>();
            for (File file : files) {
                String name = file.getName();
                if (!file.isFile() || !name.endsWith(".yml")) continue;
                String code = name.substring(0, name.length() - 4);
                if (Languages.validCode(code) && !codes.contains(code)) custom.add(code);
            }
            Collections.sort(custom);
            codes.addAll(custom);
        }
        return codes;
    }

    static final Map<String, Set<String>> OLD_LANGUAGE_DEFAULTS = Map.of(Msg.SAVE_SUCCESS.name(), Set.of(
            "&b[NewBedwars] &8&l> &fYou have saved the arena &e",
            "&b[NewBedwars] &8&l> &fZapisano arenę &e",
            "&b[NewBedwars] &8&l> &fDie Arena &e wurde gespeichert",
            "&b[NewBedwars] &8&l> &fHas guardado la arena &e",
            "&b[NewBedwars] &8&l> &fVous avez sauvegardé l'arène &e",
            "&b[NewBedwars] &8&l> &fАрена &e сохранена"));

    static void replaceOldDefaults(FileConfiguration conf, FileConfiguration bundled) {
        if (conf == null || bundled == null) return;
        OLD_LANGUAGE_DEFAULTS.forEach((key, oldTexts) -> {
            String current = conf.getString(key);
            String fresh = bundled.getString(key);
            if (current != null && fresh != null && oldTexts.contains(current)) conf.set(key, fresh);
        });
    }

    public void reloadLanguages() {
        List<String> codes = languageCodes();
        langConfs.keySet().retainAll(codes);
        langFiles.keySet().retainAll(codes);
        for (String lang : codes) {
            File file = langFiles.computeIfAbsent(lang, this::languageFile);
            if (!usable(file)) continue;
            boolean bundled = Languages.isBundled(lang);
            String resource = "language/" + lang + ".yml";
            FileConfiguration conf = bundled ? loadOrDefault(file, resource) : YamlConfiguration.loadConfiguration(file);
            if (conf != null) langConfs.put(lang, conf);
            Map<String, String> previous = conf == null ? Map.of() : topLevelTexts(conf);
            if (bundled) {
                replaceOldDefaults(conf, bundledConf(resource));
                save(conf, file);
                List<String> ignored = conf != null && conf.contains("CustomItemsNames")
                        ? Collections.singletonList("CustomItemsNames") : Collections.emptyList();
                update(resource, file, ignored);
                restoreDroppedKeys(file, conf, bundledConf(resource));
            }
            if (!lang.equals(Languages.ENGLISH)) fillMissingTexts(lang, file, previous);
            conf = bundled ? loadOrDefault(file, resource) : YamlConfiguration.loadConfiguration(file);
            if (conf != null) langConfs.put(lang, conf);
        }
        langConfs.keySet().removeIf(code -> !codes.contains(code));
        Languages.set(langConfs.keySet());
    }

    private void fillMissingTexts(String lang, File file, Map<String, String> previous) {
        try {
            Map<String, String> english = topLevelTexts(bundledConf("language/en.yml"));
            if (english.isEmpty()) return;
            Map<String, String> bundledTexts = topLevelTexts(bundledConf("language/" + lang + ".yml"));
            Map<String, String> changes = LanguageFill.plan(english, bundledTexts,
                    topLevelTexts(YamlConfiguration.loadConfiguration(file)), previous);
            if (!bundledTexts.containsKey(Languages.NAME_KEY)) changes.remove(Languages.NAME_KEY);
            if (changes.isEmpty()) return;
            String text = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            Files.writeString(file.toPath(), LanguageFill.write(text, changes), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException e) {
            NewBedwars.plugin.getLogger().log(Level.WARNING, "Could not fill missing texts in " + file.getPath(), e);
        }
    }

    private FileConfiguration bundledConf(String resource) {
        InputStream stream = getFilesResource(resource, getMessagesClassLoader());
        if (stream == null) return new YamlConfiguration();
        return YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
    }

    private static Map<String, String> topLevelTexts(FileConfiguration conf) {
        Map<String, String> texts = new LinkedHashMap<>();
        for (String key : conf.getKeys(false)) {
            if (conf.isString(key)) texts.put(key, conf.getString(key));
        }
        return texts;
    }

    public void reloadBossBars() {
        bossBarsConf = refresh("bossBars.yml", bossBarsFile, bossBarsConf);
    }

    public void reloadScoreboards() {
        scoreboardsConf = refresh("scoreboards.yml", scoreboardFile, scoreboardsConf);
    }

    public void reloadTablists() {
        tablistsConf = refresh("tablists.yml", tablistFile, tablistsConf);
    }

    public void reloadAnimations() {
        animationsConf = refresh("animations.yml", animationsFile, animationsConf);
    }

    public void reloadTeams() {
        teamsConf = refresh("teams.yml", teamsFile, teamsConf);
    }

    public void reloadGeneratorsConfigurations() {
        if (!usable(generatorsFile)) {
            reloadGenerators();
            return;
        }
        reloadGenerators();
        save(defaultGeneratorsConf, generatorsFile);
        update("generators/defaultGenerators.yml", generatorsFile, Collections.emptyList());
        restoreDroppedKeys(generatorsFile, defaultGeneratorsConf);
        reloadGenerators();
    }

    public Map<String, Object> takeLegacyUpgradePrices() {
        Map<String, Object> legacy = legacyUpgradePrices;
        legacyUpgradePrices = null;
        return legacy;
    }

    public Map<String, FileConfiguration> getLangConfs() {
        return langConfs;
    }

    public Map<String, File> getLangFiles() {
        return langFiles;
    }

    public FileConfiguration getBossBarsConf() {
        return bossBarsConf;
    }

    public FileConfiguration getScoreboardsConf() {
        return scoreboardsConf;
    }

    public FileConfiguration getTablistsConf() {
        return tablistsConf;
    }

    public FileConfiguration getTeamsConf() {
        return teamsConf;
    }

    public FileConfiguration getAnimationsConf() {
        return animationsConf;
    }

    public List<FileConfiguration> getGeneratorsConfigurations() {
        return generatorsConfigurations;
    }

    private FileConfiguration refresh(String resource, File file, FileConfiguration current) {
        if (!usable(file)) return current;
        FileConfiguration conf = loadOrDefault(file, resource);
        if (conf == null) conf = current;
        save(conf, file);
        update(resource, file, Collections.emptyList());
        restoreDroppedKeys(file, conf);
        FileConfiguration updated = loadOrDefault(file, resource);
        return updated != null ? updated : conf;
    }

    private void restoreDroppedKeys(File file, FileConfiguration before) {
        restoreDroppedKeys(file, before, null);
    }

    private void restoreDroppedKeys(File file, FileConfiguration before, FileConfiguration bundled) {
        if (before == null) return;
        try {
            FileConfiguration after = YamlConfiguration.loadConfiguration(file);
            boolean changed = false;
            if (bundled != null) {
                for (Map.Entry<String, String> moved : RemovedLanguageKeys.migrations(before, bundled, after).entrySet()) {
                    after.set(moved.getKey(), moved.getValue());
                    changed = true;
                }
            }
            for (String path : before.getKeys(true)) {
                if (after.contains(path)) continue;
                if (bundled != null && RemovedLanguageKeys.isRemoved(path)) continue;
                Object value = before.get(path);
                if (value instanceof ConfigurationSection section && !section.getKeys(false).isEmpty()) {
                    if (bundled == null) {
                        after.createSection(path);
                        after.setComments(path, before.getComments(path));
                        after.setInlineComments(path, before.getInlineComments(path));
                        changed = true;
                    }
                    continue;
                }
                after.set(path, value instanceof ConfigurationSection ? new LinkedHashMap<String, Object>() : value);
                after.setComments(path, before.getComments(path));
                after.setInlineComments(path, before.getInlineComments(path));
                changed = true;
            }
            if (changed) after.save(file);
        } catch (IOException | RuntimeException e) {
            NewBedwars.plugin.getLogger().log(Level.WARNING, "Could not keep your own options in " + file.getName(), e);
        }
    }

    private boolean usable(File file) {
        boolean valid = YamlGuard.ensureValid(file, NewBedwars.plugin.getLogger());
        if (valid) backupOnce(file);
        return valid || !file.exists();
    }

    private void backupOnce(File file) {
        if (file == null || !file.isFile()) return;
        Path folder = NewBedwars.plugin.getDataFolder().toPath();
        Path target = folder.resolve("data").resolve("backups").resolve("config")
                .resolve(NewBedwars.plugin.getPluginMeta().getVersion()).resolve(folder.relativize(file.toPath()).toString());
        if (Files.exists(target)) return;
        try {
            Files.createDirectories(target.getParent());
            Files.copy(file.toPath(), target);
        } catch (IOException e) {
            NewBedwars.plugin.getLogger().log(Level.WARNING, "Could not back up " + file.getPath() + " before updating it", e);
        }
    }

    private FileConfiguration loadOrDefault(File file, String resource) {
        if (file != null && file.exists()) {
            return YamlConfiguration.loadConfiguration(file);
        }
        InputStream stream = getFilesResource(resource, getMessagesClassLoader());
        return stream == null ? null : YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
    }

    private void save(FileConfiguration conf, File file) {
        if (conf == null) return;
        try {
            conf.save(file);
        } catch (IOException e) {
            NewBedwars.plugin.getLogger().log(Level.WARNING, "Could not save " + file.getPath(), e);
            NewBedwars.plugin.getServer().getConsoleSender().sendMessage(error);
        }
    }

    private void update(String resource, File file, List<String> ignoredSections) {
        try {
            ConfigUpdater.update(NewBedwars.plugin, resource, file, ignoredSections);
        } catch (Exception e) {
            NewBedwars.plugin.getLogger().log(Level.WARNING, "Could not update " + file.getPath() + " from " + resource, e);
        }
    }

    private void reloadGenerators() {
        generatorsConfigurations.clear();
        defaultGeneratorsConf = null;
        if (!generatorsFolder.exists()) {
            generatorsFolder.mkdirs();
        }
        copyBuiltInModes();
        FileConfiguration generatorsConf = null;
        if (generatorsFile.exists()) {
            generatorsConf = YamlConfiguration.loadConfiguration(generatorsFile);
            for (File file : Objects.requireNonNull(generatorsFolder.listFiles())) {
                if (file.getName().endsWith(".yml") && !file.getName().equals("defaultGenerators.yml")) {
                    generatorsConfigurations.add(YamlConfiguration.loadConfiguration(file));
                }
            }
        } else {
            generatorsConf = loadOrDefault(null, "generators/defaultGenerators.yml");
        }
        defaultGeneratorsConf = generatorsConf;
        if (generatorsConf != null) generatorsConfigurations.add(generatorsConf);
    }

    private void loadModes(Object legacyPhases, Object legacyModes) {
        File modesFile = new File(NewBedwars.plugin.getDataFolder(), ModesFile.FILE);
        usable(modesFile);
        String bundled = "";
        try (InputStream in = NewBedwars.plugin.getResource(ModesFile.FILE)) {
            if (in != null) bundled = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            NewBedwars.plugin.getLogger().log(Level.WARNING, "Could not read the bundled " + ModesFile.FILE, e);
        }
        new ModesFile(NewBedwars.plugin.getDataFolder().toPath(), bundled, NewBedwars.plugin.getLogger())
                .load(legacyPhases, legacyModes);
    }

    private void copyBuiltInModes() {
        for (String mode : BuiltInModes.NAMES) {
            if (new File(generatorsFolder, mode + ".yml").exists()) continue;
            try {
                NewBedwars.plugin.saveResource(BuiltInModes.generatorResource(mode), false);
            } catch (IllegalArgumentException e) {
                NewBedwars.plugin.getLogger().warning("Built-in generator preset " + mode + ".yml is missing from the plugin jar");
            }
        }
    }

    protected final ClassLoader getMessagesClassLoader() {
        return this.classLoader;
    }
}
