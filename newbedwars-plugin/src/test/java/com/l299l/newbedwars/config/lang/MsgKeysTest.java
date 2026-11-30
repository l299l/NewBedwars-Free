package com.l299l.newbedwars.config.lang;

import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MsgKeysTest {
    private static Set<String> topLevel(String language) throws IOException {
        try (Reader reader = Files.newBufferedReader(Path.of("src/main/resources/language/" + language + ".yml"), StandardCharsets.UTF_8)) {
            Map<?, ?> root = new Yaml().load(reader);
            Set<String> keys = new HashSet<>();
            for (Object key : root.keySet()) keys.add(String.valueOf(key));
            return keys;
        }
    }

    private static Set<String> constants() throws IllegalAccessException {
        Set<String> names = new HashSet<>();
        for (Field field : Msg.class.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) && field.getType() == MessageKey.class) {
                names.add(((MessageKey) field.get(null)).name());
            }
        }
        return names;
    }

    @Test
    void everyConstantExistsInEnglishAndPolish() throws Exception {
        Set<String> en = topLevel("en");
        Set<String> pl = topLevel("pl");
        for (String key : constants()) {
            assertTrue(en.contains(key), "missing in en.yml: " + key);
            assertTrue(pl.contains(key), "missing in pl.yml: " + key);
        }
    }

    @Test
    void everyEnglishKeyHasAConstant() throws Exception {
        Set<String> missing = topLevel("en");
        missing.remove("CustomItemsNames");
        missing.removeAll(constants());
        assertTrue(missing.isEmpty(), "no Msg constant for: " + missing);
    }

    @Test
    void constantNamesAreUnique() throws Exception {
        int fields = 0;
        for (Field field : Msg.class.getDeclaredFields()) if (field.getType() == MessageKey.class) fields++;
        assertEquals(fields, constants().size());
    }

    private static final List<String> DYNAMIC_PREFIXES = List.of("Cmd-", "Info-Rule-", "TeamName-", "Currency-", "Deco-", "GuiStatus",
            "ScoreboardStatus", "CustomItemsNames", "DeathCause-", "AutoSetup-Step-");
    private static final Set<String> KNOWN_UNUSED = Set.of("LoadingSchematicError", "NoPermission", "PageDoesntExists", "SchematicError",
            "SchematicLoaded", "SchematicSaved", "setMaxTeamsSuccess", "WorldEditNoSelection");

    private static String readAll(Path root, String suffix) throws IOException {
        StringBuilder out = new StringBuilder();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(f -> f.toString().endsWith(suffix)).toList()) {
                if (file.getFileName().toString().equals("Msg.java")) continue;
                out.append(Files.readString(file)).append('\n');
            }
        }
        return out.toString();
    }

    @Test
    void everyEnglishKeyIsUsedDynamicOrReferencedFromAResource() throws Exception {
        String java = readAll(Path.of("src/main/java"), ".java");
        String resources = readAll(Path.of("src/main/resources"), ".yml");
        Set<String> langRefs = new HashSet<>();
        Matcher m = Pattern.compile("\\{lang:([A-Za-z0-9_-]+)\\}").matcher(java + resources);
        while (m.find()) langRefs.add(m.group(1));
        Set<String> unused = new TreeSet<>();
        for (Field field : Msg.class.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers()) || field.getType() != MessageKey.class) continue;
            String key = ((MessageKey) field.get(null)).name();
            if (Pattern.compile("Msg\\." + field.getName() + "\\b").matcher(java).find()) continue;
            if (DYNAMIC_PREFIXES.stream().anyMatch(key::startsWith) || langRefs.contains(key)) continue;
            unused.add(key);
        }
        unused.removeAll(KNOWN_UNUSED);
        assertTrue(unused.isEmpty(), "unused en.yml keys (use them, or add to KNOWN_UNUSED): " + unused);
    }
}
