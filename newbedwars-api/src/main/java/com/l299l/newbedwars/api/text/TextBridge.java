package com.l299l.newbedwars.api.text;

import com.l299l.newbedwars.api.NewBedwarsAPI;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Converts between strings and components for the classes of this API (events, boss bars). Addons use
 * {@link TextService} instead. Not part of the API contract: it can change in any release.
 *
 * @since 2.9-beta
 */
@ApiStatus.Internal
public final class TextBridge {
    private static final LegacyComponentSerializer SECTION = LegacyComponentSerializer.builder()
            .character('§').hexColors().useUnusualXRepeatedCharacterHexFormat().build();

    private TextBridge() {
    }

    private static @Nullable TextService service() {
        try {
            NewBedwarsAPI api = Bukkit.getServicesManager().load(NewBedwarsAPI.class);
            return api == null ? null : api.getText();
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    public static @NotNull Component parse(@Nullable String text) {
        if (text == null || text.isEmpty()) return Component.empty();
        TextService service = service();
        if (service != null) return service.parse(text);
        return SECTION.deserialize(text.replace('&', '§'));
    }

    public static @NotNull String legacy(@Nullable Component component) {
        if (component == null) return "";
        TextService service = service();
        return service != null ? service.legacy(component) : SECTION.serialize(component);
    }
}
