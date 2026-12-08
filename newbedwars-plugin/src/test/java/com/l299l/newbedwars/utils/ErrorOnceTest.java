package com.l299l.newbedwars.utils;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ErrorOnceTest {
    private final List<LogRecord> records = new ArrayList<>();
    private Logger log;

    @BeforeEach
    void setUp() {
        ErrorOnce.reset();
        log = Logger.getLogger("ErrorOnceTest");
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord record) { records.add(record); }
            @Override public void flush() { }
            @Override public void close() { }
        });
    }

    @AfterEach
    void tearDown() {
        ErrorOnce.reset();
    }

    @Test
    void sameCauseIsLoggedOnceAndLoopContinues() {
        int[] done = new int[1];
        for (int tick = 0; tick < 5; tick++) {
            for (int player = 0; player < 3; player++) {
                int p = player;
                ErrorOnce.run(log, "tablist update", () -> {
                    if (p == 1) throw new IllegalStateException("Cannot modify read-only score");
                    done[0]++;
                });
            }
        }
        assertEquals(10, done[0]);
        assertEquals(1, records.size());
    }

    @Test
    void differentCausesAreLoggedSeparately() {
        assertFalse(ErrorOnce.run(log, "x", () -> { throw new IllegalStateException("a"); }));
        assertFalse(ErrorOnce.run(log, "x", () -> { throw new IllegalArgumentException("b"); }));
        assertTrue(ErrorOnce.run(log, "x", () -> { }));
        assertEquals(2, records.size());
    }

    @Test
    void varyingMessagesOfTheSameClassShareOneKey() {
        for (int i = 0; i < 50; i++) {
            int n = i;
            ErrorOnce.run(log, "tablist update", () -> { throw new IllegalStateException("player " + n); });
        }
        assertEquals(1, records.size());
    }

    @Test
    void resetAllowsTheSameErrorToBeLoggedAgain() {
        ErrorOnce.run(log, "x", () -> { throw new IllegalStateException("a"); });
        ErrorOnce.reset();
        ErrorOnce.run(log, "x", () -> { throw new IllegalStateException("a"); });
        assertEquals(2, records.size());
    }
}
