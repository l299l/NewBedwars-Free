package com.l299l.newbedwars.proxy.velocity;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProxyVersionTest {

    @Test
    void pluginDescriptionMatchesThePom() throws IOException {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("velocity-plugin.json")) {
            JsonObject description = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals(System.getProperty("project.version"), description.get("version").getAsString());
            assertEquals(NewBedwarsProxy.class.getName(), description.get("main").getAsString());
        }
    }
}
