package com.l299l.newbedwars.config;

import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandKeysTest {
    private static final Pattern GET_NAME = Pattern.compile("getName\\(\\)\\s*\\{\\s*return\\s+\"([A-Za-z0-9]+)\"");
    private static final Pattern POINT = Pattern.compile("^\\s+[A-Z0-9_]+\\(\"([A-Za-z0-9]+)\",", Pattern.MULTILINE);

    private static Set<String> commandNames() throws IOException {
        Set<String> names = new TreeSet<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/java/com/l299l/newbedwars/commands/bedwars"))) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                String source = Files.readString(file);
                Matcher m = GET_NAME.matcher(source);
                while (m.find()) names.add(m.group(1));
                if (file.getFileName().toString().equals("SetPositionCommand.java")) {
                    Matcher p = POINT.matcher(source);
                    while (p.find()) names.add(p.group(1));
                }
            }
        }
        return names;
    }

    private static Map<?, ?> load(String language) throws IOException {
        try (Reader reader = Files.newBufferedReader(Path.of("src/main/resources/language/" + language + ".yml"), StandardCharsets.UTF_8)) {
            return new Yaml().load(reader);
        }
    }

    @Test
    void everyCommandHasDescriptionAndExampleKeysInEnglishAndPolish() throws IOException {
        Set<String> names = commandNames();
        assertFalse(names.isEmpty());
        for (String language : List.of("en", "pl")) {
            Map<?, ?> yml = load(language);
            List<String> missing = new ArrayList<>();
            for (String name : names) {
                for (String part : List.of("Description", "Example")) {
                    String key = "Cmd-" + name + "-" + part;
                    if (!yml.containsKey(key)) missing.add(key);
                }
            }
            assertTrue(missing.isEmpty(), language + " missing " + missing);
        }
    }

    @Test
    void everyCommandClassDefinesSyntaxInCode() throws IOException {
        List<String> missing = new ArrayList<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/java/com/l299l/newbedwars/commands/bedwars"))) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                String source = Files.readString(file);
                if (!source.contains("String getName()") || file.getFileName().toString().equals("SubCommand.java")
                        || file.getFileName().toString().equals("BwCommand.java")) continue;
                Matcher m = Pattern.compile("getSyntax\\(\\)\\s*\\{\\s*return\\s+([^;]+);").matcher(source);
                if (!m.find() || m.group(1).replace("\"", "").isBlank()) missing.add(file.getFileName().toString());
            }
        }
        assertTrue(missing.isEmpty(), "no syntax in code: " + missing);
    }

    @Test
    void noLanguageFileContainsSyntaxKeys() throws IOException {
        for (String language : Languages.BUNDLED) {
            List<String> stale = new ArrayList<>();
            for (Object key : load(language).keySet()) {
                String k = String.valueOf(key);
                if (k.startsWith("Cmd-") && k.endsWith("-Syntax")) stale.add(k);
            }
            assertTrue(stale.isEmpty(), language + " has " + stale);
        }
    }

    @Test
    void everyLanguageFileHasALanguageName() throws IOException {
        for (String language : Languages.BUNDLED) {
            Object name = load(language).get(Languages.NAME_KEY);
            assertTrue(name instanceof String s && !s.isBlank(), language);
        }
    }
}
