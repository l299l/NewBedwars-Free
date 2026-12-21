package com.l299l.newbedwars.utils;

import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Supplier;

public final class SafeRead {
    private static final int ATTEMPTS = 8;

    private SafeRead() {
    }

    public static <T> T retry(Supplier<T> read, T fallback) {
        for (int i = 0; i < ATTEMPTS; i++) {
            try {
                return read.get();
            } catch (ConcurrentModificationException | NoSuchElementException | ArrayIndexOutOfBoundsException ignored) {
            }
        }
        return fallback;
    }

    public static <T> List<T> copy(Iterable<? extends T> source) {
        return retry(() -> {
            List<T> result = new ArrayList<>();
            for (T item : source) result.add(item);
            return result;
        }, new ArrayList<>());
    }
}
