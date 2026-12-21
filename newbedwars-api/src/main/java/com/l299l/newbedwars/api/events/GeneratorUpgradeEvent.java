package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.GeneratorKind;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a game phase upgrades the diamond or emerald generators.
 *
 * @since 2.7-beta
 */
public class GeneratorUpgradeEvent extends ArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final GeneratorKind kind;
    private final int level;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public GeneratorUpgradeEvent(@NotNull ArenaView arena, @NotNull GeneratorKind kind, int level) {
        super(arena);
        this.kind = kind;
        this.level = level;
    }

    public @NotNull GeneratorKind getKind() {
        return kind;
    }

    /** The new tier. */
    public int getLevel() {
        return level;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
