package com.l299l.newbedwars.api.game;

/**
 * How the {@code ArenaCommands} setting of {@code config.yml} restricts commands for players in arenas.
 *
 * @since 2.9-beta
 */
public enum ArenaCommandMode {
    /** No restriction. */
    OFF,
    /** The listed commands are blocked. */
    BLACKLIST,
    /** Everything except the listed commands is blocked. */
    WHITELIST
}
