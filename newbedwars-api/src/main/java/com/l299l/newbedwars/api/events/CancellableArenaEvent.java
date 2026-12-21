package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import org.bukkit.event.Cancellable;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Base of arena events that can be cancelled. Subclasses still declare their own static {@code HANDLERS} and
 * {@code getHandlerList()}, because Bukkit needs one handler list per event class.
 */
public abstract class CancellableArenaEvent extends ArenaEvent implements Cancellable {
    private boolean cancelled;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    protected CancellableArenaEvent(@NotNull ArenaView arena) {
        super(arena);
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }
}
