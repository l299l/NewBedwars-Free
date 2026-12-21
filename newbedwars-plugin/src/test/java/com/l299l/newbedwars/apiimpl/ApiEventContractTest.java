package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.api.events.ArmorEquipEvent;
import com.l299l.newbedwars.api.view.ArenaView;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class ApiEventContractTest {
    private final ArenaView arena = mock(ArenaView.class);
    private final Player player = mock(Player.class);

    @Test
    void armorIsCopiedOnTheWayInAndOut() {
        ItemStack boots = mock(ItemStack.class);
        ItemStack[] given = new ItemStack[]{boots, null, null, null};
        ArmorEquipEvent event = new ArmorEquipEvent(arena, player, given);
        given[0] = null;
        assertSame(boots, event.getArmor()[0]);
        ItemStack[] read = event.getArmor();
        assertNotSame(read, event.getArmor());
        read[0] = null;
        assertSame(boots, event.getArmor()[0]);
    }

    @Test
    void setArmorStoresACopyAndStillValidates() {
        ArmorEquipEvent event = new ArmorEquipEvent(arena, player, new ItemStack[4]);
        ItemStack helmet = mock(ItemStack.class);
        ItemStack[] next = new ItemStack[]{null, null, null, helmet};
        event.setArmor(next);
        next[3] = null;
        assertSame(helmet, event.getArmor()[3]);
        assertNull(event.getArmor()[0]);
        assertArrayEquals(new ItemStack[]{null, null, null, helmet}, event.getArmor());
        assertThrows(IllegalArgumentException.class, () -> event.setArmor(new ItemStack[3]));
        assertThrows(IllegalArgumentException.class, () -> event.setArmor(null));
    }
}
