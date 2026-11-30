package com.l299l.newbedwars.utils;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class ErrorOnce {
    private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();

    private ErrorOnce() {
    }

    public static boolean run(Logger log, String what, Runnable action) {
        try {
            action.run();
            return true;
        } catch (RuntimeException | LinkageError e) {
            report(log, what, e);
            return false;
        }
    }

    public static void report(Logger log, String what, Throwable e) {
        StackTraceElement[] trace = e.getStackTrace();
        String origin = trace.length == 0 ? "" : trace[0].toString();
        String key = what + "|" + e.getClass().getName() + "|" + e.getMessage() + "|" + origin;
        if (SEEN.add(key) && log != null) {
            log.log(Level.SEVERE, "Error in " + what + " (further identical errors are not logged)", e);
        }
    }

    public static void reset() {
        SEEN.clear();
    }
}
