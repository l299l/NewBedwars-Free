package com.l299l.newbedwars.placeholder.registry;

public final class RegistryDefaults {
    private static boolean installed;

    private RegistryDefaults() {
    }

    public static synchronized void install() {
        if (installed) return;
        PlaceholderRegistry r = PlaceholderRegistry.get();
        ServerPlaceholders.registerAll(r);
        PlayerPlaceholders.registerAll(r);
        PartyPlaceholders.registerAll(r);
        ArenaPlaceholders.registerAll(r);
        TeamPlaceholders.registerAll(r);
        r.reserve("teams", "bed", "yourteam", "lang");
        installed = true;
    }
}
