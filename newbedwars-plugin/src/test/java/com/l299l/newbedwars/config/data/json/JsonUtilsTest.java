package com.l299l.newbedwars.config.data.json;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonUtilsTest {

    private static String arena() throws IOException {
        try (InputStream in = JsonUtilsTest.class.getResourceAsStream("/TestArena2.json")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void realArenaRoundTrips() throws IOException {
        String src = arena();
        String out = JsonUtils.beautifyJson(src);
        assertEquals(JsonParser.parseString(src), JsonParser.parseString(out));
    }

    @Test
    void isIdempotent() throws IOException {
        String once = JsonUtils.beautifyJson(arena());
        assertEquals(once, JsonUtils.beautifyJson(once));
    }

    @Test
    void usesTwoSpaceIndentAndKeepsKeyOrder() throws IOException {
        String out = JsonUtils.beautifyJson("{\"b\":1,\"a\":{\"c\":2}}");
        assertEquals("{\n  \"b\": 1,\n  \"a\": {\n    \"c\": 2\n  }\n}", out);
    }

    @Test
    void doesNotEscapeMiniMessageOrQuotes() throws IOException {
        String name = "<gradient:#FF0000:#0000FF>Red</gradient> it's a=b \u0105\u017c";
        String json = "{\"displayName\":" + JsonUtils.quote(name) + "}";
        String out = JsonUtils.beautifyJson(json);
        assertTrue(out.contains("<gradient:#FF0000:#0000FF>Red</gradient>"));
        assertTrue(out.contains("it's a=b \u0105\u017c"));
        assertFalse(out.contains("\\u003c"));
        assertFalse(out.contains("\\u0027"));
        assertFalse(out.contains("\\u003d"));
        assertEquals(name, JsonParser.parseString(out).getAsJsonObject().get("displayName").getAsString());
    }

    @Test
    void numbersAndStringsKeepTheirType() throws IOException {
        String json = "{\"i\":5,\"n\":-3,\"l\":9223372036854775807,\"d\":1.5,\"nd\":-0.25,\"s\":\"-6.2003309150091415\",\"sn\":\"12\",\"b\":true}";
        String out = JsonUtils.beautifyJson(json);
        assertTrue(out.contains("\"i\": 5,"));
        assertTrue(out.contains("\"n\": -3,"));
        assertTrue(out.contains("\"l\": 9223372036854775807,"));
        assertTrue(out.contains("\"d\": 1.5,"));
        assertTrue(out.contains("\"nd\": -0.25,"));
        assertTrue(out.contains("\"s\": \"-6.2003309150091415\""));
        assertTrue(out.contains("\"sn\": \"12\""));
        assertTrue(out.contains("\"b\": true"));
        JsonElement back = JsonParser.parseString(out);
        assertEquals(JsonParser.parseString(json), back);
        assertTrue(back.getAsJsonObject().get("s").getAsJsonPrimitive().isString());
    }

    @Test
    void keepsNullsAndEmptyContainers() throws IOException {
        String json = "{\"a\":null,\"e\":[],\"o\":{}}";
        String out = JsonUtils.beautifyJson(json);
        assertTrue(out.contains("\"a\": null"));
        assertEquals(JsonParser.parseString(json), JsonParser.parseString(out));
    }

    @Test
    void invalidJsonThrowsIOException() {
        assertThrows(IOException.class, () -> JsonUtils.beautifyJson("{\"a\":"));
        assertThrows(IOException.class, () -> JsonUtils.beautifyJson("{\"a\" 1}"));
    }
}
