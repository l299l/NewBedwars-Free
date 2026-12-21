package com.l299l.newbedwars.apiimpl;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ApiEventSitesTest {
    private static final Path MAIN = Path.of("src/main/java");
    private static final List<String> EVENTS = List.of("GameStartingEvent", "ArenaCountdownEvent", "PlayerSpectateEvent",
            "PlayerJoinArenaEvent", "ArenaMessageEvent", "GeneratorDropEvent", "ShopOpenEvent", "ShopCloseEvent",
            "PlayerKillEvent", "BedBreakEvent", "ArenaChatEvent", "ArenaSetupEvent", "ArenaCreatedEvent",
            "ArenaDeletedEvent", "PlayerLanguageChangeEvent", "PlayerStatsChangeEvent");

    @Test
    void newEventsAreBuiltOnlyInApiEventsAtOneCallSite() throws IOException {
        Path apiEvents = MAIN.resolve("com/l299l/newbedwars/apiimpl/ApiEvents.java");
        try (Stream<Path> files = Files.walk(MAIN)) {
            for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                if (file.equals(apiEvents)) continue;
                String text = Files.readString(file);
                for (String event : EVENTS) assertFalse(text.contains("new " + event + "("), file + " builds " + event);
            }
        }
        String api = Files.readString(apiEvents);
        for (String event : EVENTS) {
            assertEquals(1, api.split("new " + event + "\\(", -1).length - 1, event + " must have one call site");
        }
    }
}
