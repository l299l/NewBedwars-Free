package com.l299l.newbedwars.player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record PlayerProfile(UUID id, String name, String language,
                        Map<String, List<String>> fastBuyPerCategory) {

    public static Map<String, List<String>> defaultFastBuy() {
        return new HashMap<>();
    }
}
