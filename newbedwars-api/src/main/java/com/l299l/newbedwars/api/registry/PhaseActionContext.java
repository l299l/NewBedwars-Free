package com.l299l.newbedwars.api.registry;

import com.l299l.newbedwars.api.mode.PhaseInfo;
import com.l299l.newbedwars.api.view.ArenaView;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Everything a {@link PhaseActionHandler} gets when its action runs.
 *
 * @param arena    the arena whose phase starts
 * @param argument the text after the first colon in {@code ACTION:argument}, spaces removed, or an empty string
 * @param args     {@code argument} split at further colons ({@code A:b:c} gives {@code [b, c]}); empty without an argument
 * @param phase    the phase the action belongs to, {@code null} if it can't be determined
 * @param forced   whether an admin skipped to this phase ({@code /bw game nextphase}, {@code GameControl.nextPhase})
 * @since 3.0.0
 */
public record PhaseActionContext(@NotNull ArenaView arena, @NotNull String argument, @NotNull List<String> args,
                                 @Nullable PhaseInfo phase, boolean forced) {
    public PhaseActionContext {
        args = args == null ? List.of() : List.copyOf(args);
    }
}
