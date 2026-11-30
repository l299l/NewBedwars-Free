package com.l299l.newbedwars.arena.shops.customitems;

import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.config.lang.Msg;

public enum PurchaseResult {
    BOUGHT(null),
    NOT_ENOUGH(Msg.NOT_ENOUGH_MONEY),
    NO_PERMISSION(Msg.SHOP_NO_PERMISSION),
    ALREADY_OWNED(Msg.SHOP_ALREADY_OWNED),
    MAXED(Msg.SHOP_UPGRADE_MAXED),
    UNAVAILABLE(Msg.SHOP_UNAVAILABLE),
    CANCELLED(null);

    private final String messageKey;

    PurchaseResult(MessageKey messageKey) {
        this.messageKey = messageKey == null ? null : messageKey.name();
    }

    public String messageKey() {
        return messageKey;
    }

    public boolean bought() {
        return this == BOUGHT;
    }
}
