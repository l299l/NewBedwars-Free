package com.l299l.newbedwars.apiimpl.adapter;

import org.bukkit.plugin.Plugin;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class AddonGuard {
    private static final Logger LOG = Logger.getLogger("NewBedwars");
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    private AddonGuard() {
    }

    public static void run(Plugin owner, String callback, Runnable action) {
        call(owner, callback, () -> {
            action.run();
            return null;
        }, null);
    }

    public static <T> T call(Plugin owner, String callback, Supplier<T> action, T fallback) {
        try {
            return action.get();
        } catch (RuntimeException | LinkageError e) {
            report(owner, callback, e);
            return fallback;
        }
    }

    private static void report(Plugin owner, String callback, Throwable error) {
        String addon = ownerName(owner);
        if (!WARNED.add(addon + "/" + callback)) return;
        if (error instanceof LinkageError) {
            LOG.log(Level.WARNING, addon + " failed in " + callback + " (" + error + "). " + addon
                    + " was built for an older NewBedwars API; ask its author for a build for API 3");
        } else {
            LOG.log(Level.WARNING, addon + " failed in " + callback + "; further errors of it are not logged", error);
        }
    }

    private static String ownerName(Plugin owner) {
        String name = owner == null ? null : owner.getName();
        return name == null ? "an addon" : name;
    }

    public static void reset() {
        WARNED.clear();
    }
}
