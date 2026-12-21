package com.l299l.newbedwars.api.shop;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Reads and changes shop items (items.yml), their texts (language files) and shop GUIs ({@code data/guis/}).
 * Get it with {@code NewBedwarsAPI.getShop()}.
 * <p>
 * Every method can be called from any thread. The work runs on the server thread and the futures complete
 * there. Changes apply at once; players see them the next time they open a shop. The previous version of
 * every changed file is backed up.
 *
 * @since 2.7-beta
 */
public interface ShopEditor {
    /** All items in file order, without the ones this server couldn't load. */
    @NotNull CompletableFuture<List<ShopItem>> getItems();

    @NotNull CompletableFuture<Optional<ShopItem>> getItem(@NotNull String name);

    /** Creates the item if the name is new, otherwise changes it. {@link ShopItem#usedBy()} is ignored. */
    @NotNull CompletableFuture<ShopResult> saveItem(@NotNull ShopItem item);

    /** Refused with {@link ShopResult.Code#IN_USE} while a GUI or config.yml uses the item. */
    @NotNull CompletableFuture<ShopResult> deleteItem(@NotNull String name);

    /** The item's texts per language code, one entry for every language in {@link ShopOptions#languages()}. */
    @NotNull CompletableFuture<Optional<Map<String, ItemTexts>>> getItemTexts(@NotNull String name);

    /** Sets the item's texts for the given languages. Other languages are left as they are. */
    @NotNull CompletableFuture<ShopResult> saveItemTexts(@NotNull String name, @NotNull Map<String, ItemTexts> texts);

    @NotNull CompletableFuture<List<ShopGui>> getGuis();

    @NotNull CompletableFuture<Optional<ShopGui>> getGui(@NotNull String id);

    /** {@link ShopResult.Code#NAME_TAKEN} when a GUI with that id, or its file, already exists. */
    @NotNull CompletableFuture<ShopResult> createGui(@NotNull ShopGui gui);

    /**
     * Changes an existing GUI. References to unknown items, categories or upgrades are
     * {@link ShopResult.Code#INVALID}, except ones the GUI already had (e.g. an item from a newer Minecraft
     * version), which may stay.
     */
    @NotNull CompletableFuture<ShopResult> saveGui(@NotNull ShopGui gui);

    /** Refused with {@link ShopResult.Code#IN_USE} while an arena or config.yml uses the GUI. */
    @NotNull CompletableFuture<ShopResult> deleteGui(@NotNull String id);

    /** The shop GUIs of every arena on this server. */
    @NotNull CompletableFuture<List<ArenaShops>> getArenaShops();

    /**
     * Sets which GUIs an arena's shops open. Pass {@code null} to keep one unchanged. Refused with
     * {@link ShopResult.Code#BUSY} unless the arena is waiting, and with {@link ShopResult.Code#INVALID} for an
     * unknown GUI.
     */
    @NotNull CompletableFuture<ShopResult> setArenaShops(@NotNull String arena, @Nullable String shopGui, @Nullable String upgradeGui);

    /** The values an editor can offer: materials, enchantments, logic keys and so on. */
    @NotNull CompletableFuture<ShopOptions> getOptions();

    /** The server-wide prices of every upgrade and trap. */
    @NotNull CompletableFuture<List<UpgradePrice>> getUpgradePrices();

    /**
     * Replaces the server-wide prices of one upgrade. {@link ShopResult.Code#NOT_FOUND} for an unknown upgrade,
     * {@link ShopResult.Code#INVALID} for a negative price, an unknown currency or more tiers than
     * {@link UpgradePrice#maxLevel()}.
     */
    @NotNull CompletableFuture<ShopResult> saveUpgradePrices(@NotNull String upgrade, @NotNull List<UpgradeTier> tiers);
}
