package com.l299l.newbedwars.config.data.json.arenas;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ArenaDataJsonLegacyNamesTest {

    private static EntityType load(String json) {
        JsonObject npc = JsonParser.parseString(json).getAsJsonObject();
        return ArenaDataJson.npcType(npc, "arena", "RED");
    }

    @Test
    void npcSavedAsMushroomCowOnOldServersLoadsAsMooshroom() {
        assertEquals(EntityType.MOOSHROOM, load("{\"entityType\":\"MUSHROOM_COW\"}"));
    }

    @Test
    void npcSavedAsSnowmanLoadsAsSnowGolem() {
        assertEquals(EntityType.SNOW_GOLEM, load("{\"entityType\":\"SNOWMAN\"}"));
    }

    @Test
    void currentAndKnownNamesStayTheSame() {
        assertEquals(EntityType.VILLAGER, load("{\"entityType\":\"VILLAGER\"}"));
        assertEquals(EntityType.MOOSHROOM, load("{\"entityType\":\"MOOSHROOM\"}"));
    }
}
