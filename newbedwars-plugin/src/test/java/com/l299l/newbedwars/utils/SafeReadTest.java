package com.l299l.newbedwars.utils;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SafeReadTest {
    private static final class Flaky extends ArrayList<String> {
        private int failures;

        Flaky(int failures) {
            this.failures = failures;
            add("a");
        }

        @Override
        public Iterator<String> iterator() {
            if (failures-- > 0) throw new ConcurrentModificationException();
            return super.iterator();
        }
    }

    @Test
    void copyRetriesAfterAConcurrentModification() {
        assertEquals(List.of("a"), SafeRead.copy(new Flaky(3)));
    }

    @Test
    void copyGivesAnEmptyListWhenTheSourceNeverSettles() {
        assertEquals(List.of(), SafeRead.copy(new Flaky(100)));
    }

    @Test
    void retryReturnsTheFallbackAfterTooManyFailures() {
        assertEquals("x", SafeRead.retry(() -> {
            throw new ConcurrentModificationException();
        }, "x"));
    }

    @Test
    void retryDoesNotHideOtherErrors() {
        assertThrows(IllegalArgumentException.class, () -> SafeRead.retry(() -> {
            throw new IllegalArgumentException();
        }, "x"));
    }
}
