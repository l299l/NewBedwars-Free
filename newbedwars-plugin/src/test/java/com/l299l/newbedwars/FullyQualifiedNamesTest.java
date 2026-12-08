package com.l299l.newbedwars;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

class FullyQualifiedNamesTest {
    private static final List<String> MODULES = List.of("newbedwars-plugin", "newbedwars-api", "newbedwars-common", "newbedwars-proxy", "newbedwars-panel");
    private static final Pattern FQN = Pattern.compile("(?<![\\w.$\"])((?:com\\.l299l|com\\.google|com\\.velocitypowered|com\\.tchristofferson|com\\.sun|com\\.mysql|org|net|java|javax|me|io)(?:\\.[a-z_][a-z0-9_]*)*)\\.([A-Z]\\w*)");
    private static final Pattern DECLARATION = Pattern.compile("\\s*(import|package)\\s.*");
    private static final Set<String> ALLOWED = Set.of(
            "newbedwars-plugin/src/main/java/com/l299l/newbedwars/apiimpl/ApiText.java|com.l299l.newbedwars.placeholder.registry.PlaceholderScope",
            "newbedwars-plugin/src/main/java/com/l299l/newbedwars/arena/shops/editor/ShopEditService.java|com.l299l.newbedwars.api.shop.UpgradeTier",
            "newbedwars-plugin/src/main/java/com/l299l/newbedwars/config/properties/Properties.java|com.l299l.newbedwars.api.view.NetworkMode",
            "newbedwars-plugin/src/main/java/com/l299l/newbedwars/config/properties/Properties.java|com.l299l.newbedwars.config.StorageType");

    private static String mask(String s) {
        StringBuilder out = new StringBuilder(s.length());
        int i = 0;
        int n = s.length();
        while (i < n) {
            char c = s.charAt(i);
            if (s.startsWith("//", i)) {
                int j = s.indexOf('\n', i);
                j = j < 0 ? n : j;
                blank(out, s, i, j);
                i = j;
            } else if (s.startsWith("/*", i)) {
                int j = s.indexOf("*/", i + 2);
                j = j < 0 ? n : j + 2;
                blank(out, s, i, j);
                i = j;
            } else if (s.startsWith("\"\"\"", i)) {
                int j = s.indexOf("\"\"\"", i + 3);
                j = j < 0 ? n : j + 3;
                blank(out, s, i, j);
                i = j;
            } else if (c == '"' || c == '\'') {
                int j = i + 1;
                while (j < n && s.charAt(j) != c) {
                    if (s.charAt(j) == '\\') j++;
                    j++;
                }
                j = Math.min(n, j + 1);
                blank(out, s, i, j);
                i = j;
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    private static void blank(StringBuilder out, String s, int from, int to) {
        for (int k = from; k < to; k++) out.append(s.charAt(k) == '\n' ? '\n' : ' ');
    }

    @Test
    void codeUsesImportsInsteadOfFullyQualifiedNames() throws IOException {
        List<String> found = new ArrayList<>();
        for (String module : MODULES) {
            Path root = Path.of("..", module, "src/main/java");
            if (!Files.isDirectory(root)) continue;
            try (Stream<Path> files = Files.walk(root)) {
                for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                    String relative = module + "/src/main/java/" + root.relativize(file).toString().replace('\\', '/');
                    String[] lines = mask(Files.readString(file)).split("\n", -1);
                    for (int line = 0; line < lines.length; line++) {
                        if (DECLARATION.matcher(lines[line]).matches()) continue;
                        Matcher m = FQN.matcher(lines[line]);
                        while (m.find()) {
                            String name = m.group(1) + "." + m.group(2);
                            if (ALLOWED.contains(relative + "|" + name)) continue;
                            found.add(relative + ":" + (line + 1) + " " + name);
                        }
                    }
                }
            }
        }
        assertTrue(found.isEmpty(), "import the class instead of writing its full name (or allow-list a real simple-name clash): " + found);
    }
}
