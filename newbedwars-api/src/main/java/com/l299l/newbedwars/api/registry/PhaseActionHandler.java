package com.l299l.newbedwars.api.registry;

import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.NewBedwarsAPI;
import org.jetbrains.annotations.NotNull;

/**
 * An action a game phase can run, registered with {@link NewBedwarsAPI#registerPhaseAction}.
 * <p>
 * NewBedwars calls {@link #execute(PhaseActionContext)}. Its default implementation calls
 * {@link #execute(ArenaView, String)}, so a handler written as a lambda for that method keeps working; override
 * the context variant to also get the parsed arguments, the phase and whether it was forced.
 */
@FunctionalInterface
public interface PhaseActionHandler {
    /**
     * Runs the action on the server thread.
     *
     * @param arena    the arena whose phase is starting
     * @param argument the text after the colon in {@code ACTION:argument}, or an empty string
     */
    void execute(@NotNull ArenaView arena, @NotNull String argument);

    /**
     * Runs the action on the server thread. This is the method NewBedwars calls; by default it calls
     * {@link #execute(ArenaView, String)}.
     *
     * @since 3.0.0
     */
    default void execute(@NotNull PhaseActionContext context) {
        execute(context.arena(), context.argument());
    }
}
