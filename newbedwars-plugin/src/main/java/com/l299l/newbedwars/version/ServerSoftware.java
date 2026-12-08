package com.l299l.newbedwars.version;

public final class ServerSoftware {

    public enum Check { OK, NOT_PAPER, TOO_OLD }

    private ServerSoftware() {}

    public static boolean isPaper(ClassLoader loader) {
        return present("io.papermc.paper.event.player.AsyncChatEvent", loader)
                && present("net.kyori.adventure.text.Component", loader);
    }

    public static Check check(boolean paper, String bukkitVersion) {
        if (!paper) return Check.NOT_PAPER;
        if (!GameVersion.isAtLeast(bukkitVersion, 1, 21, 4)) return Check.TOO_OLD;
        return Check.OK;
    }

    private static boolean present(String className, ClassLoader loader) {
        try {
            Class.forName(className, false, loader);
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
