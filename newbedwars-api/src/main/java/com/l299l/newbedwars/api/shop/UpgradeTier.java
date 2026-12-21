package com.l299l.newbedwars.api.shop;

import org.jetbrains.annotations.NotNull;

/**
 * One buyable level of a team upgrade or trap.
 *
 * @param price    amount of the currency, 0 or more
 * @param currency {@code IRON}, {@code GOLD}, {@code DIAMOND} or {@code EMERALD}
 * @since 2.7-beta
 */
public record UpgradeTier(int price, @NotNull String currency) {
}
