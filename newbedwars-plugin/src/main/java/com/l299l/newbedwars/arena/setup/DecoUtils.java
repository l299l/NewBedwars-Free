package com.l299l.newbedwars.arena.setup;

import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.generators.GeneratorType;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Zombie;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextParser;
import com.l299l.newbedwars.text.TextRenderer;
import net.kyori.adventure.text.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DecoUtils {

    public static final String SETUP_MARKER_TAG = "nbw_setup_marker";
    private static final List<ArmorStand> armorStands = new ArrayList<>();
    private static final Map<UUID, String> markerNames = new HashMap<>();
    private static final Set<String> LABELS = Set.of("Spawn", "Bed", "Shop", "Upgrades", "Generator");

    private static final Pattern TAGGED = Pattern.compile("^<(#[0-9a-fA-F]{6})>(.+)$");

    public static String tag(TextColor color, String label) {
        return color == null ? label : "<" + color.asHexString() + ">" + label;
    }

    static Component markerName(String text) {
        if (text == null || text.isEmpty()) return Component.empty();
        TextColor color = null;
        String label = text;
        Matcher tagged = TAGGED.matcher(text);
        if (tagged.matches()) {
            color = TextColor.fromHexString(tagged.group(1));
            label = tagged.group(2);
        }
        if (!LABELS.contains(label) || NewBedwars.plugin == null || NewBedwars.plugin.getMessages() == null) {
            return TextParser.parse(text);
        }
        Component name = TextRenderer.render(NewBedwars.plugin.getMessages().rawText(null, null, "Deco-" + label), RenderContext.server());
        return color == null ? name : name.colorIfAbsent(color);
    }

    public static ArmorStand summonSetupArmorStand(Location location, String text) {
        if (location == null || location.getWorld() == null) return null;
        ArmorStand armorStand = (ArmorStand) location.getWorld().spawnEntity(location, EntityType.ARMOR_STAND);
        armorStand.setVisible(false);
        armorStand.setGravity(false);
        armorStand.customName(markerName(text));
        markerNames.put(armorStand.getUniqueId(), text);
        armorStand.setCustomNameVisible(true);
        armorStand.setInvulnerable(true);
        armorStand.setCollidable(false);
        armorStand.setCanPickupItems(false);
        armorStand.setRemoveWhenFarAway(false);
        armorStand.setMarker(true);

        armorStand.setPersistent(false);
        armorStand.addScoreboardTag(SETUP_MARKER_TAG);
        armorStands.add(armorStand);
        return armorStand;
    }

    public static void removeArmorStandAt(Location location, String name) {
        armorStands.removeIf(as -> {
            if (!isNear(as.getLocation(), location) || !name.equals(markerNames.get(as.getUniqueId()))) return false;
            as.remove();
            markerNames.remove(as.getUniqueId());
            return true;
        });
    }

    static boolean isNear(Location marker, Location location) {
        return marker.getWorld() == location.getWorld()
                && Math.abs(marker.getBlockX() - location.getBlockX()) <= 1
                && Math.abs(marker.getBlockY() - location.getBlockY()) <= 2
                && Math.abs(marker.getBlockZ() - location.getBlockZ()) <= 1;
    }

    public static void summonAllArmorStands(IArena arena) {
        arena.getTeams().forEach((s, team) -> {
            summonSetupArmorStand(team.getTeamSpawn(), DecoUtils.tag(team.textColor(), "Spawn"));
            if (team.getTeamBed() != null) summonSetupArmorStand(team.getTeamBed().getLocation(), DecoUtils.tag(team.textColor(), "Bed"));
            if (team.getTeamShop() != null) summonSetupArmorStand(team.getTeamShop().getLocation(), DecoUtils.tag(team.textColor(), "Shop"));
            if (team.getTeamUpgrades() != null) summonSetupArmorStand(team.getTeamUpgrades().getLocation(), DecoUtils.tag(team.textColor(), "Upgrades"));
            if (team.getGenerator() != null) summonSetupArmorStand(team.getGenerator().getLocation(), DecoUtils.tag(team.textColor(), "Generator"));
        });
        arena.getGenerators().forEach((generator) -> {
            summonSetupArmorStand(generator.getLocation(), tag(getGeneratorColor(generator.getType()), "Generator"));
        });
    }

    @SuppressWarnings("deprecation")
    public static void makeAdult(LivingEntity entity) {
        if (entity instanceof Zombie zombie) {
            zombie.setBaby(false);
        } else if (entity instanceof Ageable ageable) {
            ageable.setAdult();
            ageable.setAgeLock(true);
        }
    }

    public static void removeArmorStand(ArmorStand armorStand) {
        armorStand.remove();
        armorStands.remove(armorStand);
        markerNames.remove(armorStand.getUniqueId());
    }

    public static void removeAllArmorStands(IArena arena) {
        armorStands.removeIf(as -> {
            if (as.getLocation().getWorld() == arena.getArenaWorld()) {
                as.remove();
                markerNames.remove(as.getUniqueId());
                return true;
            }
            return false;
        });
        World arenaWorld = arena.getArenaWorld();
        if (arenaWorld != null) {
            arenaWorld.getEntitiesByClass(ArmorStand.class).stream()
                    .filter(as -> !as.isVisible() && as.isMarker())
                    .forEach(as -> {
                        as.remove();
                        armorStands.remove(as);
                        markerNames.remove(as.getUniqueId());
                    });
        }
    }

    public static boolean isSetupMarker(Entity entity) {
        if (!(entity instanceof ArmorStand as)) return false;
        return as.getScoreboardTags().contains(SETUP_MARKER_TAG) || (!as.isVisible() && as.isMarker());
    }

    private static NamedTextColor getGeneratorColor(GeneratorType generatorType) {
        return switch (generatorType) {
            case BASIC -> NamedTextColor.GOLD;
            case DIAMOND -> NamedTextColor.AQUA;
            case EMERALD -> NamedTextColor.GREEN;
            default -> NamedTextColor.WHITE;
        };
    }
}
