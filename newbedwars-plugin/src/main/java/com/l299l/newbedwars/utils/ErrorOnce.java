package com.l299l.newbedwars.utils;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.function.Supplier;

public final class ErrorOnce {
    private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();

    private ErrorOnce() {
    }

    public static boolean run(Logger log, String what, Runnable action) {
        return run(log, what, () -> null, action);
    }

    public static boolean run(Logger log, String what, String context, Runnable action) {
        return run(log, what, () -> context, action);
    }

    public static boolean run(Logger log, String what, Supplier<String> context, Runnable action) {
        try {
            action.run();
            return true;
        } catch (RuntimeException | LinkageError e) {
            report(log, what, context.get(), e);
            return false;
        }
    }

    public static void report(Logger log, String what, Throwable e) {
        report(log, what, null, e);
    }

    public static void report(Logger log, String what, String context, Throwable e) {
        String label = context == null || context.isEmpty() ? what : what + " [" + context + "]";
        String key = label + "|" + e.getClass().getName();
        if (SEEN.add(key) && log != null) {
            log.log(Level.SEVERE, "Error in " + label + " (further identical errors are not logged)", e);
        }
    }

    public static void reset() {
        SEEN.clear();
    }
}
