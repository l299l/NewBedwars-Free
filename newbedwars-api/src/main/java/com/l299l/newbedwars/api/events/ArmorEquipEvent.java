package com.l299l.newbedwars.api.events;

import com.l299l.newbedwars.api.view.ArenaView;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Fired before a player's armor is put on, on respawn and after buying armor. Use {@link #setArmor} to
 * change it.
 */
public class ArmorEquipEvent extends ArenaEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private ItemStack[] armor;

    /** Not part of the API contract: only NewBedwars builds events, addons must not. */
    @ApiStatus.Internal
    public ArmorEquipEvent(@NotNull ArenaView arena, @NotNull Player player, @Nullable ItemStack @NotNull [] armor) {
        super(arena);
        this.player = player;
        this.armor = armor.clone();
    }

    public @NotNull Player getPlayer() {
        return player;
    }

    /**
     * A copy of the armor: boots, leggings, chestplate and helmet, the order of {@code setArmorContents}. An empty
     * slot is {@code null}. Changing the array does nothing; use {@link #setArmor}.
     */
    public @Nullable ItemStack @NotNull [] getArmor() {
        return armor.clone();
    }

    /**
     * @param armor exactly 4 entries in the order of {@link #getArmor()}; {@code null} entries leave a slot empty. The
     *              array is copied
     * @throws IllegalArgumentException when the array doesn't have 4 entries
     */
    public void setArmor(@Nullable ItemStack @NotNull [] armor) {
        if (armor == null || armor.length != 4) throw new IllegalArgumentException("armor must have 4 slots");
        this.armor = armor.clone();
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
