package com.l299l.newbedwars.version;

import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VersionCompatTest {

    @Test
    void entityTypeResolvesCurrentNames() {
        assertEquals(EntityType.VILLAGER, VersionCompat.entityType("VILLAGER"));
        assertEquals(EntityType.IRON_GOLEM, VersionCompat.entityType(" iron_golem "));
        assertEquals(EntityType.MOOSHROOM, VersionCompat.entityType("mooshroom"));
        assertEquals(EntityType.SNOW_GOLEM, VersionCompat.entityType("snow_golem"));
    }

    @Test
    void entityTypeAcceptsNamesSavedOnOldVersions() {
        assertEquals(EntityType.MOOSHROOM, VersionCompat.entityType("MUSHROOM_COW"));
        assertEquals(EntityType.SNOW_GOLEM, VersionCompat.entityType("snowman"));
        assertEquals(EntityType.END_CRYSTAL, VersionCompat.entityType("ENDER_CRYSTAL"));
    }

    @Test
    void entityTypeIsNullForUnknownNames() {
        assertNull(VersionCompat.entityType(null));
        assertNull(VersionCompat.entityType("null"));
        assertNull(VersionCompat.entityType("NOT_A_MOB"));
    }
}
