package com.l299l.newbedwars.api.registry;

import com.l299l.newbedwars.api.view.ArenaView;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Everything about one use of a special shop item, passed to {@link ShopLogic#perform(ItemUseContext)}.
 *
 * @param player       the player who right-clicked
 * @param arena        the arena of the running game
 * @param itemName     the name of the shop item in items.yml
 * @param item         a copy of the stack that was used (return {@code true} from the logic to use up one
 *                     of the real one)
 * @param hand         the hand that holds the item
 * @param clickedBlock the block that was clicked, {@code null} when the player right-clicked the air
 * @param face         the face of {@code clickedBlock} that was clicked, {@code null} together with it
 * @since 3.0.0
 */
public record ItemUseContext(@NotNull Player player, @NotNull ArenaView arena, @NotNull String itemName,
                             @NotNull ItemStack item, @NotNull EquipmentSlot hand,
                             @Nullable Block clickedBlock, @Nullable BlockFace face) {
}
