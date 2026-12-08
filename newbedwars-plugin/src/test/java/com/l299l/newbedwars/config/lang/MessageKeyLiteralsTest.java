package com.l299l.newbedwars.config.lang;

import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

class MessageKeyLiteralsTest {
    private static final Pattern LITERAL = Pattern.compile("\"([A-Za-z0-9_-]+)\"");
    private static final Pattern CONFIG_SECTION = Pattern.compile("(getConfigurationSection|contains|singletonList)\\(\\s*$");
    private static final Set<String> NOT_MESSAGES = Set.of("CustomItemsNames");

    private static Set<String> englishKeys() throws IOException {
        try (Reader reader = Files.newBufferedReader(Path.of("src/main/resources/language/en.yml"), StandardCharsets.UTF_8)) {
            Map<?, ?> root = new Yaml().load(reader);
            Set<String> keys = new HashSet<>();
            for (Object key : root.keySet()) keys.add(String.valueOf(key));
            keys.removeAll(NOT_MESSAGES);
            return keys;
        }
    }

    @Test
    void noMessageKeyIsPassedAsAStringLiteral() throws IOException {
        Set<String> keys = englishKeys();
        List<String> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                if (file.getFileName().toString().equals("Msg.java")) continue;
                String source = Files.readString(file);
                Matcher m = LITERAL.matcher(source);
                while (m.find()) {
                    if (!keys.contains(m.group(1))) continue;
                    String before = source.substring(Math.max(0, m.start() - 40), m.start());
                    if (CONFIG_SECTION.matcher(before).find()) continue;
                    int line = (int) source.substring(0, m.start()).chars().filter(c -> c == '\n').count() + 1;
                    found.add(file.getFileName() + ":" + line + " \"" + m.group(1) + "\"");
                }
            }
        }
        assertTrue(found.isEmpty(), "use a Msg constant instead of a string literal: " + found);
    }
}
