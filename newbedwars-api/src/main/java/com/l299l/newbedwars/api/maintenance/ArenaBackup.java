package com.l299l.newbedwars.api.maintenance;

import org.jetbrains.annotations.NotNull;

/**
 * One backup of an arena.
 *
 * @param id           pass it to {@link ArenaMaintenance#restore}; a timestamp, newer ids sort higher
 * @param hasArenaFile the backup contains the arena settings
 * @param hasMap       the backup contains the map
 * @since 2.7-beta
 */
public record ArenaBackup(@NotNull String id, boolean hasArenaFile, boolean hasMap) {
}
