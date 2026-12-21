package com.l299l.newbedwars.arena.team;

import com.google.gson.JsonObject;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.generators.Generator;
import com.l299l.newbedwars.arena.player.inventory.ArmorContents;
import com.l299l.newbedwars.arena.shops.TeamShop;
import com.l299l.newbedwars.arena.shops.TeamUpgrades;
import com.l299l.newbedwars.config.data.json.JsonUtils;
import com.l299l.newbedwars.display.TeamStyle;
import com.l299l.newbedwars.display.TeamStyles;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.utils.TeamColorId;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.trim.ArmorTrim;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.UUID;

public class Team {
    private HashMap<UUID, ArmorContents> armorContents;
    private TeamColorId color;
    private String displayName;
    private final String name;
    private final IArena arena;
    private final ArrayList<Player> players;
    private JsonObject extra = new JsonObject();
    private TeamBed teamBed;
    private Location teamSpawn;

    private Location teamBuildProtAreaPos1;
    private Location teamBuildProtAreaPos2;

    private Location teamBasePos1;
    private Location teamBasePos2;
    private TeamShop teamShop;
    private TeamUpgrades teamUpgrades;
    private boolean isAlive;
    private ArmorTrim trimOverride;

    private Generator generator;

    public Team(TeamColorId color, String name, IArena arena) {
        this.color = color;
        this.name = name;
        this.arena = arena;
        players = new ArrayList<>();
        isAlive = true;
    }

    public void start() {
        isAlive = true;
        armorContents = new HashMap<>();
        for (Player player : players) {
            player.teleport(teamSpawn);
            player.getInventory().clear();
            ArmorContents armorContents = new ArmorContents(player, this);
            armorContents.loadPlayerArmorContents(player);
            this.armorContents.put(player.getUniqueId(), armorContents);
            player.setHealth(20);
            player.setFoodLevel(20);
            player.setInvulnerable(false);
            player.setGameMode(GameMode.SURVIVAL);
            player.setRespawnLocation(teamSpawn, true);
        }
        teamBed.respawn();
        teamShop.start();
        teamUpgrades.start();
        generator.start();
    }

    public void equip(Player player) {
        player.teleport(teamSpawn);
        player.getInventory().clear();
        registerArmor(player).loadPlayerArmorContents(player);
        player.setHealth(20);
        player.setFoodLevel(20);
        player.setRespawnLocation(teamSpawn, true);
    }

    public ArmorContents registerArmor(Player player) {
        if (armorContents == null) armorContents = new HashMap<>();
        ArmorContents contents = new ArmorContents(player, this);
        armorContents.put(player.getUniqueId(), contents);
        return contents;
    }

    public void stop() {
        new ArrayList<>(players).forEach(this::removePlayer);
        players.clear();
        isAlive = false;
        trimOverride = null;
        if (teamBed != null) teamBed.destroy();
        if (teamShop != null) teamShop.stop();
        if (teamUpgrades != null) teamUpgrades.stop();
        if (generator != null) generator.stop();
    }

    public boolean isBedDestroyed() {
        return teamBed != null && !teamBed.isAlive();
    }

    public ArmorContents getArmorContents(Player player) {
        return armorContents.get(player.getUniqueId());
    }

    public void addPlayer(Player player) {
        players.removeIf(p -> p.getUniqueId().equals(player.getUniqueId()));
        players.add(player);
        isAlive = true;
    }

    public void removePlayer(Player player) {
        players.removeIf(p -> p.getUniqueId().equals(player.getUniqueId()));
        if (players.isEmpty()) {
            isAlive = false;
        }
    }

    public boolean isAlive() {
        return isAlive;
    }

    public void eliminate() {
        isAlive = false;
    }

    public ArrayList<Player> getPlayers() {
        return players;
    }

    public void setTeamBed(Location teamBed) {
        this.teamBed = new TeamBed(teamBed, this);
    }

    public void clearTeamBed() {
        this.teamBed = null;
    }

    public void setTeamSpawn(Location teamSpawn) {
        this.teamSpawn = teamSpawn;
    }

    public void setTeamBuildProtAreaPos1(Location pos) {
        this.teamBuildProtAreaPos1 = pos;
    }

    public void setTeamBuildProtAreaPos2(Location pos) {
        this.teamBuildProtAreaPos2 = pos;
    }

    public Location getTeamBuildProtAreaPos1() {
        return teamBuildProtAreaPos1;
    }

    public Location getTeamBuildProtAreaPos2() {
        return teamBuildProtAreaPos2;
    }

    public boolean isBuildProtAreaPos1Set() {
        return teamBuildProtAreaPos1 != null;
    }

    public boolean isBuildProtAreaPos2Set() {
        return teamBuildProtAreaPos2 != null;
    }

    public boolean isBuildProtAreaPosSet() {
        return teamBuildProtAreaPos1 != null && teamBuildProtAreaPos2 != null;
    }

    public boolean isInBuildProtArea(Location loc) {
        if (teamBuildProtAreaPos1 == null || teamBuildProtAreaPos2 == null) return false;
        int minX = Math.min(teamBuildProtAreaPos1.getBlockX(), teamBuildProtAreaPos2.getBlockX());
        int maxX = Math.max(teamBuildProtAreaPos1.getBlockX(), teamBuildProtAreaPos2.getBlockX());
        int minY = Math.min(teamBuildProtAreaPos1.getBlockY(), teamBuildProtAreaPos2.getBlockY());
        int maxY = Math.max(teamBuildProtAreaPos1.getBlockY(), teamBuildProtAreaPos2.getBlockY());
        int minZ = Math.min(teamBuildProtAreaPos1.getBlockZ(), teamBuildProtAreaPos2.getBlockZ());
        int maxZ = Math.max(teamBuildProtAreaPos1.getBlockZ(), teamBuildProtAreaPos2.getBlockZ());
        int bx = loc.getBlockX(), by = loc.getBlockY(), bz = loc.getBlockZ();
        return bx >= minX && bx <= maxX && by >= minY && by <= maxY && bz >= minZ && bz <= maxZ;
    }

    public void setTeamBasePos1(Location pos) {
        this.teamBasePos1 = pos;
    }

    public void setTeamBasePos2(Location pos) {
        this.teamBasePos2 = pos;
    }

    public Location getTeamBasePos1() {
        return teamBasePos1;
    }

    public Location getTeamBasePos2() {
        return teamBasePos2;
    }

    public boolean isBasePos1Set() {
        return teamBasePos1 != null;
    }

    public boolean isBasePos2Set() {
        return teamBasePos2 != null;
    }

    public boolean isBasePosSet() {
        return teamBasePos1 != null && teamBasePos2 != null;
    }

    public boolean isInBase(Location loc) {
        if (teamBasePos1 == null || teamBasePos2 == null) return false;
        int minX = Math.min(teamBasePos1.getBlockX(), teamBasePos2.getBlockX());
        int maxX = Math.max(teamBasePos1.getBlockX(), teamBasePos2.getBlockX());
        int minY = Math.min(teamBasePos1.getBlockY(), teamBasePos2.getBlockY());
        int maxY = Math.max(teamBasePos1.getBlockY(), teamBasePos2.getBlockY());
        int minZ = Math.min(teamBasePos1.getBlockZ(), teamBasePos2.getBlockZ());
        int maxZ = Math.max(teamBasePos1.getBlockZ(), teamBasePos2.getBlockZ());
        int bx = loc.getBlockX(), by = loc.getBlockY(), bz = loc.getBlockZ();
        return bx >= minX && bx <= maxX && by >= minY && by <= maxY && bz >= minZ && bz <= maxZ;
    }

    public void setTeamShop(TeamShop teamShop) {
        this.teamShop = teamShop;
    }

    public void setTeamUpgrades(TeamUpgrades teamUpgrades) {
        this.teamUpgrades = teamUpgrades;
    }

    public void setGenerator(Generator generator) {
        this.generator = generator;
    }

    public TeamBed getTeamBed() {
        return teamBed;
    }

    public Location getTeamSpawn() {
        return teamSpawn;
    }

    public TeamShop getTeamShop() {
        return teamShop;
    }

    public TeamUpgrades getTeamUpgrades() {
        return teamUpgrades;
    }

    public Generator getGenerator() {
        return generator;
    }

    public IArena getArena() {
        return arena;
    }

    public String colored(String text) {
        return TextOut.legacy(style().name(text)) + TextOut.RESET;
    }

    public Component coloredName() {
        return coloredName(getDisplayName());
    }

    public Component coloredName(String name) {
        return style().name(name);
    }

    public ArmorTrim getArmorTrim() {
        return trimOverride != null ? trimOverride : style().trim();
    }

    public void setArmorTrimOverride(ArmorTrim trim) {
        trimOverride = trim;
        refreshWornTrim();
    }

    public void clearArmorTrimOverride() {
        trimOverride = null;
        refreshWornTrim();
    }

    private void refreshWornTrim() {
        ArmorTrim trim = getArmorTrim();
        for (Player player : new ArrayList<>(players)) {
            if (!player.isOnline() || player.isDead() || player.getGameMode() == GameMode.SPECTATOR) continue;
            ItemStack[] worn = player.getInventory().getArmorContents();
            ArmorContents.trim(worn, trim);
            player.getInventory().setArmorContents(worn);
        }
    }

    public TeamStyle style() {
        return TeamStyles.of(color);
    }

    public TextColor textColor() {
        return style().text();
    }

    public TeamColorId getColor() {
        return color;
    }

    public void setColor(TeamColorId color) {
        if (color == null) throw new IllegalArgumentException("not a color: " + color);
        GameStatus status = arena.status();
        if (status == GameStatus.playing || status == GameStatus.ending) {
            throw new IllegalStateException("the team color can not be changed during a game");
        }
        this.color = color;
    }

    public String getName() {
        return name;
    }

    public String getDisplayName() {
        return displayName == null ? name : displayName;
    }

    public String getStoredDisplayName() {
        return displayName;
    }

    public static boolean isValidDisplayName(String value) {
        if (value == null || value.isBlank() || value.length() > 32) return false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (Character.isISOControl(c) || c == '\u00a7') return false;
        }
        return true;
    }

    public void setDisplayName(String value) {
        String trimmed = value == null ? null : value.trim();
        if (trimmed != null && trimmed.isEmpty()) trimmed = null;
        if (trimmed != null && !isValidDisplayName(trimmed)) {
            throw new IllegalArgumentException("a team display name needs 1 to 32 characters without colour codes or line breaks");
        }
        GameStatus status = arena == null ? null : arena.status();
        if (status == GameStatus.playing || status == GameStatus.ending) {
            throw new IllegalStateException("the team display name can not be changed during a game");
        }
        this.displayName = trimmed;
    }

    public Boolean isBedSet() {
        return teamBed != null;
    }

    public Boolean isSpawnSet() {
        return teamSpawn != null;
    }

    public Boolean isShopSet() {
        return teamShop != null;
    }

    public Boolean isUpgradesSet() {
        return teamUpgrades != null;
    }

    public Boolean isGeneratorSet() {
        return generator != null;
    }

    public void updateWorldReference(World world) {
        if (teamSpawn != null) teamSpawn.setWorld(world);
        if (teamBuildProtAreaPos1 != null) teamBuildProtAreaPos1.setWorld(world);
        if (teamBuildProtAreaPos2 != null) teamBuildProtAreaPos2.setWorld(world);
        if (teamBasePos1 != null) teamBasePos1.setWorld(world);
        if (teamBasePos2 != null) teamBasePos2.setWorld(world);
        if (teamBed != null) teamBed.getLocation().setWorld(world);
        if (teamShop != null) teamShop.getLocation().setWorld(world);
        if (teamUpgrades != null) teamUpgrades.getLocation().setWorld(world);
        if (generator != null) generator.getLocation().setWorld(world);
    }

    public JsonObject getExtra() {
        return extra;
    }

    public void setExtra(JsonObject extra) {
        this.extra = extra != null ? extra : new JsonObject();
    }

    public String toJson() {
        String sb = "{" +
                "\"color\": " + JsonUtils.quote(color.name()) + "," +
                "\"name\": " + JsonUtils.quote(name) + "," +
                (displayName == null ? "" : "\"displayName\": " + JsonUtils.quote(displayName) + ",") +
                "\"extra\": " + extra + "," +
                "\"teamBed\": " + (teamBed == null ? "null" : JsonUtils.locationToJson(teamBed.getLocation())) + "," +
                "\"teamSpawn\": " + (teamSpawn == null ? "null" : JsonUtils.locationToJson(teamSpawn)) + "," +
                "\"teamBuildProtAreaPos1\": " + (teamBuildProtAreaPos1 == null ? "null" : JsonUtils.locationToJson(teamBuildProtAreaPos1)) + "," +
                "\"teamBuildProtAreaPos2\": " + (teamBuildProtAreaPos2 == null ? "null" : JsonUtils.locationToJson(teamBuildProtAreaPos2)) + "," +
                "\"teamBasePos1\": " + (teamBasePos1 == null ? "null" : JsonUtils.locationToJson(teamBasePos1)) + "," +
                "\"teamBasePos2\": " + (teamBasePos2 == null ? "null" : JsonUtils.locationToJson(teamBasePos2)) + "," +
                "\"teamShop\": " + (teamShop == null ? "null" : teamShop.toJson()) + "," +
                "\"teamUpgrades\": " + (teamUpgrades == null ? "null" : teamUpgrades.toJson()) + "," +
                "\"generator\": " + (generator == null ? "null" : JsonUtils.generatorToJson(generator)) +
                "}";
        return sb;
    }
}
