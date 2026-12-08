package com.l299l.newbedwars.display;

import net.kyori.adventure.text.Component;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class AddonDisplayTest {
    private final AddonDisplay display = AddonDisplay.get();
    private final UUID target = UUID.randomUUID();
    private Plugin one;
    private Plugin two;
    private AtomicInteger changes;

    @BeforeEach
    void setUp() {
        display.clearAll();
        one = mock(Plugin.class);
        two = mock(Plugin.class);
        changes = new AtomicInteger();
        display.onChange(changes::incrementAndGet);
    }

    @AfterEach
    void tearDown() {
        display.clearAll();
        display.onChange(null);
    }

    @Test
    void nothingSetMeansNoOverride() {
        assertNull(display.prefix(target));
        assertNull(display.suffix(target));
        assertNull(display.below(target));
        assertFalse(display.any());
    }

    @Test
    void theLastSetterWinsAndOthersStayUnderneath() {
        display.setPrefix(one, target, Component.text("A"));
        display.setPrefix(two, target, Component.text("B"));
        assertEquals(Component.text("B"), display.prefix(target));
        display.setSuffix(one, target, Component.text("S"));
        assertEquals(Component.text("S"), display.suffix(target));
        display.clearTag(two, target);
        assertEquals(Component.text("A"), display.prefix(target));
        display.setPrefix(one, target, Component.text("C"));
        display.setPrefix(two, target, Component.text("D"));
        display.setPrefix(one, target, Component.text("E"));
        assertEquals(Component.text("E"), display.prefix(target));
    }

    @Test
    void nullPrefixIsAnEmptyOverrideNotNoOverride() {
        display.setPrefix(one, target, null);
        assertEquals(Component.empty(), display.prefix(target));
    }

    @Test
    void belowTextIsIndependentFromTheTag() {
        display.setBelow(one, target, Component.text("hp"));
        display.setPrefix(one, target, Component.text("P"));
        display.clearTag(one, target);
        assertNull(display.prefix(target));
        assertEquals(Component.text("hp"), display.below(target));
        display.clearBelow(one, target);
        assertFalse(display.any());
    }

    @Test
    void ownerAndPlayerCleanupRemoveOnlyTheirEntries() {
        UUID other = UUID.randomUUID();
        display.setPrefix(one, target, Component.text("A"));
        display.setPrefix(two, target, Component.text("B"));
        display.setPrefix(one, other, Component.text("C"));
        display.clearOwner(two);
        assertEquals(Component.text("A"), display.prefix(target));
        display.clearOwner(one);
        assertFalse(display.any());
        display.setPrefix(one, target, Component.text("A"));
        display.setPrefix(one, other, Component.text("C"));
        display.clearPlayer(target);
        assertNull(display.prefix(target));
        assertEquals(Component.text("C"), display.prefix(other));
    }

    @Test
    void changesAreAnnounced() {
        display.setPrefix(one, target, Component.text("A"));
        display.clearTag(one, target);
        display.clearPlayer(target);
        assertEquals(2, changes.get());
        display.setBelow(one, target, Component.text("x"));
        display.clearOwner(one);
        assertEquals(4, changes.get());
    }
}
