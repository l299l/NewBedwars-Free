package com.l299l.newbedwars.api.maintenance;

import com.l299l.newbedwars.api.NewBedwarsAPI;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The actions of {@code /bw arena}: enable, disable, backups, export and import, copy, map reset and delete.
 * Get it with {@link NewBedwarsAPI#getMaintenance()}.
 * <p>
 * Every method can be called from any thread. The work runs on the server thread, file copying in the
 * background, and the futures complete on the server thread. The commands' checks apply: a refused action
 * completes normally with a result that is not a success. A future only completes exceptionally on an
 * unexpected error.
 *
 * @since 2.7-beta
 */
public interface ArenaMaintenance {

    @NotNull CompletableFuture<MaintenanceResult> enable(@NotNull String arena);

    /** Players waiting in the arena are sent out. */
    @NotNull CompletableFuture<MaintenanceResult> disable(@NotNull String arena);

    /** Backs up the arena file and its map. {@link MaintenanceResult#detail()} is the backup id. */
    @NotNull CompletableFuture<MaintenanceResult> backup(@NotNull String arena);

    /**
     * The backups of an arena, newest first. Completes exceptionally with
     * {@link java.util.NoSuchElementException} for an unknown arena and with {@link java.io.IOException} when the
     * backups can't be read.
     */
    @NotNull CompletableFuture<List<ArenaBackup>> listBackups(@NotNull String arena);

    /**
     * Restores the arena file and map from a backup.
     *
     * @param backupId {@code null} for the newest backup
     */
    @NotNull CompletableFuture<MaintenanceResult> restore(@NotNull String arena, @Nullable String backupId);

    /**
     * Writes a zip with the arena file and map into {@link #getExportFolder()}. {@link MaintenanceResult#detail()}
     * is the zip's path.
     */
    @NotNull CompletableFuture<MaintenanceResult> export(@NotNull String arena);

    /** Loads an arena from a zip in {@link #getExportFolder()}. The new arena is disabled. */
    @NotNull CompletableFuture<MaintenanceResult> importArena(@NotNull String fileName);

    /** Copies settings and map to a new arena, which joins the same group. */
    @NotNull CompletableFuture<MaintenanceResult> copy(@NotNull String arena, @NotNull String newName);

    /** Puts the map back to its saved state. Completes when the reset has started, not when it is done. */
    @NotNull CompletableFuture<MaintenanceResult> resetMap(@NotNull String arena);

    /** Permanently deletes the arena file, its world and its saved map. Its backups are kept. */
    @NotNull CompletableFuture<MaintenanceResult> delete(@NotNull String arena);

    /** Where exports are written and imports are read from ({@code plugins/NewBedwars/data/exports}). */
    @NotNull Path getExportFolder();
}
