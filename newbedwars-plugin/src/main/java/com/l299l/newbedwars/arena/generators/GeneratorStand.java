package com.l299l.newbedwars.arena.generators;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.ArmorStand;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

final class GeneratorStand {
    private static final double LIFT = 0.5;

    private final ArmorStand stand;

    GeneratorStand(Location base, Material display) {
        stand = base.getWorld().spawn(base.clone().add(0, LIFT, 0), ArmorStand.class, s -> {
            s.setGravity(false);
            s.setAI(false);
            s.setVisible(false);
            s.setInvulnerable(true);
            s.setCollidable(false);
            s.setCanPickupItems(false);
            s.setPersistent(false);
            s.addDisabledSlots(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
                    EquipmentSlot.OFF_HAND, EquipmentSlot.HAND);
            s.getEquipment().setHelmet(new ItemStack(display));
        });
    }

    void rotate() {
        stand.setHeadPose(stand.getHeadPose().add(0, 0.1, 0));
    }

    void remove() {
        stand.remove();
    }
}
