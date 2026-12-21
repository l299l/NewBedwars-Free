package com.l299l.newbedwars.api.registry;

import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.NewBedwarsAPI;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * What a special shop item does when a player right-clicks with it in a running game (main hand only; spectators
 * and players outside a running game never trigger it). Register it with
 * {@link NewBedwarsAPI#registerShopLogic}, then give a shop item that key in items.yml
 * ({@code itemLogic: YOUR_KEY}).
 */
@FunctionalInterface
public interface ShopLogic {
    /**
     * Runs on the server thread.
     *
     * @return {@code true} to use up one item, {@code false} to keep it
     */
    boolean perform(@NotNull Player player, @NotNull ArenaView arena);

    /**
     * Like {@link #perform(Player, ArenaView)}, with the {@code name} of the shop item in items.yml that was
     * used. Override this one instead when one logic serves several items; the default calls
     * {@link #perform(Player, ArenaView)}.
     *
     * @since 2.8-beta
     */
    default boolean perform(@NotNull Player player, @NotNull ArenaView arena, @NotNull String itemName) {
        return perform(player, arena);
    }

    /**
     * Like {@link #perform(Player, ArenaView, String)}, with everything about the click: the stack, the hand
     * and the block and face that were clicked ({@code null} for a click in the air). This is the method
     * NewBedwars calls; the default calls {@link #perform(Player, ArenaView, String)}, so existing logics keep
     * working. Runs on the server thread.
     *
     * @return {@code true} to use up one item, {@code false} to keep it
     * @since 3.0.0
     */
    default boolean perform(@NotNull ItemUseContext context) {
        return perform(context.player(), context.arena(), context.itemName());
    }
}
