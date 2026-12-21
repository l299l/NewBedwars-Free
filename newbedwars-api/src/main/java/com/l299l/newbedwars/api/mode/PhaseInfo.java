package com.l299l.newbedwars.api.mode;

import java.util.List;
import org.jetbrains.annotations.NotNull;

/**
 * One phase of a phase list. Its actions run when the phase starts; the next phase starts {@code duration} seconds later.
 *
 * @param name     display name
 * @param duration seconds until the next phase, 0 for the last phase
 * @param actions  actions as written in {@code modes.yml}, e.g. {@code DIAMOND_GENERATOR:2}
 * @since 2.8-beta
 */
public record PhaseInfo(@NotNull String name, int duration, @NotNull List<String> actions) {
    public PhaseInfo {
        actions = actions == null ? List.of() : List.copyOf(actions);
    }
}
