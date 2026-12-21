package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.apiimpl.adapter.ApiRegistrations;
import com.l299l.newbedwars.display.AddonDisplay;
import com.l299l.newbedwars.text.TextParser;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ApiDisplayServicesTest {
    private ApiRegistrations registrations;
    private ApiNametags nametags;
    private ApiBelowNames belowNames;
    private Plugin one;
    private Plugin two;
    private Player target;
    private UUID id;

    @BeforeEach
    void setUp() {
        AddonDisplay.get().clearAll();
        registrations = new ApiRegistrations();
        nametags = new ApiNametags(registrations);
        belowNames = new ApiBelowNames(registrations);
        one = mock(Plugin.class);
        two = mock(Plugin.class);
        when(one.getName()).thenReturn("One");
        when(two.getName()).thenReturn("Two");
        target = mock(Player.class);
        id = UUID.randomUUID();
        when(target.getUniqueId()).thenReturn(id);
    }

    @AfterEach
    void tearDown() {
        AddonDisplay.get().clearAll();
    }

    @Test
    void addonOverridesAreVisibleToTheDisplay() {
        nametags.setPrefix(one, target, Component.text("P"));
        nametags.setSuffix(one, target, Component.text("S"));
        belowNames.setText(one, target, Component.text("B"));
        assertEquals(Component.text("P"), AddonDisplay.get().prefix(id));
        assertEquals(Component.text("S"), AddonDisplay.get().suffix(id));
        assertEquals(Component.text("B"), AddonDisplay.get().below(id));
    }

    @Test
    void laterAddonWinsAndClearGoesBackToTheOther() {
        nametags.setPrefix(one, target, Component.text("1"));
        nametags.setPrefix(two, target, Component.text("2"));
        assertEquals(Component.text("2"), AddonDisplay.get().prefix(id));
        nametags.clear(two, target);
        assertEquals(Component.text("1"), AddonDisplay.get().prefix(id));
    }

    @Test
    void disablingTheOwnerRemovesItsOverridesOnly() {
        nametags.setPrefix(one, target, Component.text("1"));
        belowNames.setText(one, target, Component.text("b"));
        nametags.setSuffix(two, target, Component.text("2"));
        registrations.releaseAll(one);
        assertNull(AddonDisplay.get().prefix(id));
        assertNull(AddonDisplay.get().below(id));
        assertEquals(Component.text("2"), AddonDisplay.get().suffix(id));
        nametags.setPrefix(one, target, Component.text("again"));
        assertEquals(Component.text("again"), AddonDisplay.get().prefix(id));
        registrations.releaseAll(one);
        assertNull(AddonDisplay.get().prefix(id));
    }

    @Test
    void stringOverloadsAreParsedLikeOtherTexts() {
        nametags.setPrefix(one, target, "&aVIP <bold>");
        nametags.setSuffix(one, target, "<red>!");
        belowNames.setText(one, target, "&7Below");
        assertEquals(TextParser.parse("&aVIP <bold>"), AddonDisplay.get().prefix(id));
        assertEquals(TextParser.parse("<red>!"), AddonDisplay.get().suffix(id));
        assertEquals(TextParser.parse("&7Below"), AddonDisplay.get().below(id));
    }

    @Test
    void nullStringOrComponentClears() {
        nametags.setPrefix(one, target, Component.text("P"));
        nametags.setPrefix(one, target, (String) null);
        assertEquals(Component.empty(), AddonDisplay.get().prefix(id));
        nametags.setSuffix(one, target, (Component) null);
        assertEquals(Component.empty(), AddonDisplay.get().suffix(id));
        belowNames.setText(one, target, "B");
        belowNames.setText(one, target, (String) null);
        assertNull(AddonDisplay.get().below(id));
        belowNames.setText(one, target, Component.text("B"));
        belowNames.setText(one, target, (Component) null);
        assertNull(AddonDisplay.get().below(id));
    }

    @Test
    void argumentsAreChecked() {
        assertThrows(IllegalArgumentException.class, () -> nametags.setPrefix(null, target, Component.empty()));
        assertThrows(IllegalArgumentException.class, () -> nametags.setSuffix(one, null, Component.empty()));
        assertThrows(IllegalArgumentException.class, () -> nametags.clear(null, target));
        assertThrows(IllegalArgumentException.class, () -> belowNames.setText(null, target, Component.empty()));
        assertThrows(IllegalArgumentException.class, () -> belowNames.clear(one, null));
    }
}
