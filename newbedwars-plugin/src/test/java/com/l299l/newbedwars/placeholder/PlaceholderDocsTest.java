package com.l299l.newbedwars.placeholder;

import com.l299l.newbedwars.placeholder.registry.PlaceholderRegistry;
import com.l299l.newbedwars.placeholder.registry.RegistryDefaults;
import com.l299l.newbedwars.text.Tokens;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PlaceholderDocsTest {
    private static final Pattern EXPANSION_CASE = Pattern.compile("case \"([a-z_]+)\"");

    private static Set<String> documented() throws IOException {
        String docs = Files.readString(Path.of("../docs/placeholders.md"));
        Set<String> names = new HashSet<>();
        Matcher papi = Pattern.compile("%newbedwars_([A-Za-z0-9_.<>]+)%").matcher(docs);
        while (papi.find()) names.add(Tokens.canonical(papi.group(1)));
        Matcher braces = Pattern.compile("\\{([A-Za-z0-9_.]+)\\}").matcher(docs);
        while (braces.find()) names.add(Tokens.canonical(braces.group(1)));
        return names;
    }

    @Test
    void everyBuiltInRegistryPlaceholderIsDocumented() throws IOException {
        RegistryDefaults.install();
        Set<String> documented = documented();
        Set<String> missing = new TreeSet<>();
        for (String name : PlaceholderRegistry.get().names()) {
            if (PlaceholderRegistry.get().isBuiltIn(name) && !documented.contains(name)) missing.add(name);
        }
        assertTrue(missing.isEmpty(), "missing in docs/placeholders.md: " + missing);
    }

    @Test
    void everyExpansionPlaceholderIsDocumented() throws IOException {
        String full = Files.readString(Path.of("src/main/java/com/l299l/newbedwars/placeholder/NewBedwarsExpansion.java"));
        String source = full.substring(full.indexOf("private @Nullable String resolve("), full.indexOf("private String tablistPart"))
                + full.substring(full.indexOf("private @Nullable String resolveGlobal("), full.indexOf("private int countArenas"));
        Set<String> documented = documented();
        Set<String> missing = new TreeSet<>();
        Matcher m = EXPANSION_CASE.matcher(source);
        while (m.find()) {
            if (!documented.contains(Tokens.canonical(m.group(1)))) missing.add(m.group(1));
        }
        assertTrue(missing.isEmpty(), "missing in docs/placeholders.md: " + missing);
    }
}
