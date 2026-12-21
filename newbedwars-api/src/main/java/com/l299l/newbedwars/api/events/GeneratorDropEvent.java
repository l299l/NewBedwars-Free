package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.GeneratorView;
import org.bukkit.Material;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Fired before a generator (team, diamond, emerald or custom) drops an item into the world, on every drop.
 * Cancel it, or {@link #setItem set} an empty item, and nothing drops; set another item to replace the drop.
 * It fires only while the generator runs, i.e. in a running game, and not for items dropped by players or
 * addons.
 *
 * @since 3.0.0
 */
public class GeneratorDropEvent extends CancellableArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final GeneratorView generator;
    private ItemStack item;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public GeneratorDropEvent(@NotNull ArenaView arena, @NotNull GeneratorView generator, @NotNull ItemStack item) {
        super(arena);
        this.generator = generator;
        this.item = item.clone();
    }

    public @NotNull GeneratorView getGenerator() {
        return generator;
    }

    /** A copy of the item that is about to drop; change it with {@link #setItem(ItemStack)}. */
    public @NotNull ItemStack getItem() {
        return item.clone();
    }

    /**
     * Replaces the dropped item (a copy is stored). {@code null}, air or an amount below 1 means nothing drops,
     * like {@link #setCancelled(boolean) cancelling}.
     */
    public void setItem(@Nullable ItemStack item) {
        if (item == null || item.getType().isAir() || item.getAmount() < 1) {
            this.item = new ItemStack(Material.AIR);
            setCancelled(true);
            return;
        }
        this.item = item.clone();
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
