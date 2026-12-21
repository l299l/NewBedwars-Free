package com.l299l.newbedwars.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UpdaterOldDefaultsTest {

    private static YamlConfiguration bundled() {
        YamlConfiguration conf = new YamlConfiguration();
        conf.set("saveSuccess", "&b[NewBedwars] &8&l> &fDie Arena &e/arenaname/ wurde gespeichert");
        return conf;
    }

    @Test
    void anUnchangedOldTextGetsTheNewOne() {
        YamlConfiguration conf = new YamlConfiguration();
        conf.set("saveSuccess", "&b[NewBedwars] &8&l> &fDie Arena &e wurde gespeichert");
        Updater.replaceOldDefaults(conf, bundled());
        assertEquals("&b[NewBedwars] &8&l> &fDie Arena &e/arenaname/ wurde gespeichert", conf.getString("saveSuccess"));
    }

    @Test
    void anAdminsOwnTextIsKept() {
        YamlConfiguration conf = new YamlConfiguration();
        conf.set("saveSuccess", "&aSaved!");
        Updater.replaceOldDefaults(conf, bundled());
        assertEquals("&aSaved!", conf.getString("saveSuccess"));
    }
}
