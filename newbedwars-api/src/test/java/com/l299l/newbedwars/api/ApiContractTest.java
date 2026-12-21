package com.l299l.newbedwars.api;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApiContractTest {
    private static final Path ROOT = Path.of("src/main/java/com/l299l/newbedwars/api");

    private static List<Path> sources() throws IOException {
        try (Stream<Path> files = Files.walk(ROOT)) {
            return files.filter(p -> p.toString().endsWith(".java")).toList();
        }
    }

    @Test
    void noLegacyChatColorAndNothingDeprecatedInTheFrozenApi() throws IOException {
        for (Path file : sources()) {
            String text = Files.readString(file);
            assertFalse(text.contains("ChatColor"), file + " uses ChatColor");
            assertFalse(text.contains("@Deprecated"), file + " has deprecated API");
        }
    }

    @Test
    void everyEventConstructorIsInternal() throws IOException {
        Pattern ctor = Pattern.compile("^    (?:public|protected) (\\w+)\\(");
        int checked = 0;
        try (Stream<Path> files = Files.walk(ROOT.resolve("events"))) {
            for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                String name = file.getFileName().toString().replace(".java", "");
                List<String> lines = Files.readAllLines(file);
                for (int i = 0; i < lines.size(); i++) {
                    Matcher m = ctor.matcher(lines.get(i));
                    if (m.find() && m.group(1).equals(name)) {
                        assertEquals("    @ApiStatus.Internal", lines.get(i - 1), file + " constructor is not @ApiStatus.Internal");
                        checked++;
                    }
                }
            }
        }
        assertTrue(checked >= 30, "found only " + checked + " event constructors");
    }

    @Test
    void textBridgeIsInternal() throws IOException {
        String text = Files.readString(ROOT.resolve("text/TextBridge.java"));
        assertTrue(text.contains("@ApiStatus.Internal\npublic final class TextBridge"));
    }
}
