package com.l299l.newbedwars.config.data.json;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.l299l.newbedwars.arena.generators.CustomGenerator;
import com.l299l.newbedwars.arena.generators.Generator;
import org.bukkit.Location;

import java.io.IOException;
import java.util.Map;

public class JsonUtils {

    private static final Gson PRETTY = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().serializeNulls().create();

    public static String quote(String value) {
        return value == null ? "null" : new JsonPrimitive(value).toString();
    }

    public static String generatorToJson(Generator generator) {
        String sb = "{" +
                "\"type\": " + quote(String.valueOf(generator.getType())) + "," +
                (generator instanceof CustomGenerator custom
                        ? "\"id\": " + quote(custom.getId()) + "," : "") +
                "\"location\": " + locationToJson(generator.getLocation()) +
                "}";
        return sb;
    }

    public static String locationToJson(Location location) {
        try {
            String sb = "{" +
                    "\"x\": \"" + location.getX() + "\"," +
                    "\"y\": \"" + location.getY() + "\"," +
                    "\"z\": \"" + location.getZ() + "\"," +
                    "\"yaw\": \"" + location.getYaw() + "\"," +
                    "\"pitch\": \"" + location.getPitch() + "\"," +
                    "\"world\": " + quote(location.getWorld().getName()) +
                    "}";
            return sb;
        }catch (NullPointerException e) {
            return "null";
        }
    }

    public static String beautifyJson(String json) throws IOException {
        try {
            return PRETTY.toJson(JsonParser.parseString(json));
        } catch (JsonParseException e) {
            throw new IOException(e.getMessage(), e);
        }
    }

    public static void renameWorld(JsonElement element, String oldWorld, String newWorld) {
        if (element == null) return;
        if (element.isJsonArray()) {
            for (JsonElement e : element.getAsJsonArray()) renameWorld(e, oldWorld, newWorld);
        } else if (element.isJsonObject()) {
            JsonObject obj = element.getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : obj.entrySet()) {
                JsonElement v = e.getValue();
                if (e.getKey().equals("world") && v.isJsonPrimitive() && v.getAsJsonPrimitive().isString()
                        && v.getAsString().equals(oldWorld)) {
                    e.setValue(new JsonPrimitive(newWorld));
                } else {
                    renameWorld(v, oldWorld, newWorld);
                }
            }
        }
    }
}
