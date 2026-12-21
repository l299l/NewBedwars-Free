package com.l299l.newbedwars.config.data.json.arenas;

import com.l299l.newbedwars.arena.ArenaRegistry;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.l299l.newbedwars.arena.generators.CustomGenerator;
import com.l299l.newbedwars.config.data.IOExecutor;
import com.l299l.newbedwars.world.template.ArenaMaps;
import com.l299l.newbedwars.world.template.MapTemplateManager;
import org.bukkit.World;
import com.google.gson.internal.LinkedTreeMap;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.Arena;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.generators.BasicGenerator;
import com.l299l.newbedwars.arena.generators.DiamondGenerator;
import com.l299l.newbedwars.arena.generators.EmeraldGenerator;
import com.l299l.newbedwars.arena.generators.GeneratorType;
import com.l299l.newbedwars.arena.generators.leveling.GeneratorLeveling;
import com.l299l.newbedwars.arena.phases.GamePhases;
import com.l299l.newbedwars.arena.setup.Setup;
import com.l299l.newbedwars.arena.shops.TeamShop;
import com.l299l.newbedwars.arena.shops.TeamUpgrades;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.config.data.json.JsonUtils;
import com.l299l.newbedwars.world.chunkgenerators.VoidGenerator;
import com.l299l.newbedwars.utils.TeamColorId;
import org.bukkit.Location;
import org.bukkit.WorldCreator;
import org.bukkit.entity.EntityType;
import com.l299l.newbedwars.version.VersionCompat;

import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;

public class ArenaDataJson {
    IArena arena;

    public ArenaDataJson(IArena arena) {
        this.arena = arena;
    }
    private static String rawId(JsonObject json, String key) {
        if (!json.has(key) || json.get(key).isJsonNull()) return null;
        String id = json.get(key).getAsString();
        return "null".equals(id) ? null : id;
    }

    private static final Set<String> KNOWN_FIELDS = Set.of("schemaVersion", "arenaName", "worldName", "minPlayers",
            "maxInTeam", "waitingTime", "respawnTime", "setup", "enabled", "quickVoidY", "waitingPos1", "waitingPos2",
            "waitingSpawn", "gamePhasesId", "generatorsLeveling", "gamerules", "teams", "generators", "resourcePackUrl",
            "resourcePackHash", "shopGuiId", "upgradeGuiId", "shopGui", "upgradeGui", "tablist", "scoreboards", "extra");

    public ArenaDataJson(String json) {
        this(json, null);
    }

    public ArenaDataJson(String json, String sourceFile) {
        Gson gson = new Gson();
        String loadingArena = null;
        World loadingWorld = null;
        IArena loadingInstance = null;
        try {
            JsonObject jsonObject = ArenaMigrator.migrate(gson.fromJson(json, JsonObject.class));
            String arenaName = jsonObject.get("arenaName").getAsString();
            loadingArena = arenaName;
            String worldName = jsonObject.get("worldName").getAsString();
            Integer minPlayers = optionalInt(jsonObject, "minPlayers");
            Integer maxInTeam = optionalInt(jsonObject, "maxInTeam");
            Integer waitingTime = optionalInt(jsonObject, "waitingTime");
            Integer respawnTime = optionalInt(jsonObject, "respawnTime");
            Setup setup = gson.fromJson(jsonObject.get("setup"), Setup.class);
            boolean enabled = jsonObject.get("enabled").getAsBoolean();
            List<LinkedTreeMap> teams = gson.fromJson(jsonObject.get("teams"), List.class);
            List<LinkedTreeMap> generators = gson.fromJson(jsonObject.get("generators"), List.class);
            String shopGuiId = jsonObject.has("shopGuiId") && !jsonObject.get("shopGuiId").isJsonNull()
                    ? jsonObject.get("shopGuiId").getAsString()
                    : (jsonObject.has("shopGui") && !jsonObject.get("shopGui").isJsonNull()
                            ? jsonObject.get("shopGui").getAsString() : null);
            String upgradeGuiId = jsonObject.has("upgradeGuiId") && !jsonObject.get("upgradeGuiId").isJsonNull()
                    ? jsonObject.get("upgradeGuiId").getAsString()
                    : (jsonObject.has("upgradeGui") && !jsonObject.get("upgradeGui").isJsonNull()
                            ? jsonObject.get("upgradeGui").getAsString() : null);
            GamePhases gamePhases = gson.fromJson(jsonObject.get("gamePhasesId"), Object.class) == null ? null : Properties.GamePhases.get(jsonObject.get("gamePhasesId").getAsString());
            GeneratorLeveling generatorLeveling = gson.fromJson(jsonObject.get("generatorsLeveling"), Object.class) == null ? null : NewBedwars.plugin.getGeneratorLeveling().get(jsonObject.get("generatorsLeveling").getAsString());
            HashMap<String, Boolean> gamerules = gson.fromJson(jsonObject.get("gamerules"), HashMap.class);

            String restoreProblem = null;
            boolean mapMissing = false;
            if (NewBedwars.plugin.getServer().getWorld(worldName) == null) {
                restoreProblem = restoreIfNeeded(arenaName, worldName);
                if (restoreProblem == null && !MapTemplateManager.isWorldFolder(ArenaMaps.worldFolder(worldName))) {
                    mapMissing = true;
                    restoreProblem = ArenaMaps.isEnabled()
                            ? "the world folder '" + worldName + "' is missing and there is no map template to restore it from"
                            : "the world folder '" + worldName + "' is missing, so an empty world was created";
                }
                WorldCreator wc = new WorldCreator(worldName);
                wc.generator(new VoidGenerator());
                NewBedwars.plugin.getServer().createWorld(wc);
            }
            loadingWorld = NewBedwars.plugin.getServer().getWorld(worldName);
            Location waitingSpawn = getLocation(gson.fromJson(jsonObject.get("waitingSpawn"), Object.class));
            Location waitingPos1 = getLocation(gson.fromJson(jsonObject.get("waitingPos1"), Object.class));
            Location waitingPos2 = getLocation(gson.fromJson(jsonObject.get("waitingPos2"), Object.class));
            IArena arena = new Arena(arenaName, Objects.requireNonNull(NewBedwars.plugin.getServer().getWorld(worldName)));
            loadingInstance = arena;
            if (minPlayers != null) arena.setMinPlayers(minPlayers);
            if (maxInTeam != null) arena.setMaxInTeam(maxInTeam);
            if (waitingTime != null) arena.setWaitingTime(waitingTime);
            if (respawnTime != null) arena.setRespawnTime(respawnTime);
            if (setup != null) arena.changeSetup(setup);
            if (enabled) {
                arena.enable();
            } else {
                arena.disable();
            }
            if (waitingSpawn != null) {
                arena.setWaitingSpawn(waitingSpawn);
            }
            if (waitingPos1 != null) {
                arena.setWaitingPos1(waitingPos1);
            }
            if (waitingPos2 != null) {
                arena.setWaitingPos2(waitingPos2);
            }
            if (jsonObject.has("quickVoidY") && !jsonObject.get("quickVoidY").isJsonNull()) {
                arena.setQuickVoidY(jsonObject.get("quickVoidY").getAsInt());
            }
            arena.setGeneratorsLeveling(generatorLeveling);
            for (LinkedTreeMap team: teams) {
                JsonObject teamObject = gson.fromJson(gson.toJson(team), JsonObject.class);
                String teamName = teamObject.get("name").getAsString();
                arena.createTeam(teamName, gson.fromJson(teamObject.get("color"), TeamColorId.class));
                Team arenaTeam = arena.getTeams().get(teamName);
                if (teamObject.has("extra") && teamObject.get("extra").isJsonObject()) {
                    arenaTeam.setExtra(teamObject.getAsJsonObject("extra"));
                }
                if (teamObject.has("displayName") && teamObject.get("displayName").isJsonPrimitive()) {
                    String displayName = teamObject.get("displayName").getAsString().trim();
                    if (Team.isValidDisplayName(displayName)) arenaTeam.setDisplayName(displayName);
                    else NewBedwars.plugin.getLogger().warning("Arena " + arenaName + ": team " + teamName
                            + " has an invalid display name, so its name is shown");
                }
                Location teamSpawn = getLocation(gson.fromJson(teamObject.get("teamSpawn"), Object.class));
                Location teamBed = getLocation(gson.fromJson(teamObject.get("teamBed"), Object.class));
                if (teamSpawn != null) {
                    arenaTeam.setTeamSpawn(teamSpawn);
                }
                if (teamBed != null) {
                    arenaTeam.setTeamBed(teamBed);
                }
                if (teamObject.has("teamBuildProtAreaPos1")) {
                    Location p = getLocation(gson.fromJson(teamObject.get("teamBuildProtAreaPos1"), Object.class));
                    if (p != null) arenaTeam.setTeamBuildProtAreaPos1(p);
                }
                if (teamObject.has("teamBuildProtAreaPos2")) {
                    Location p = getLocation(gson.fromJson(teamObject.get("teamBuildProtAreaPos2"), Object.class));
                    if (p != null) arenaTeam.setTeamBuildProtAreaPos2(p);
                }
                if (teamObject.has("teamBasePos1")) {
                    Location p = getLocation(gson.fromJson(teamObject.get("teamBasePos1"), Object.class));
                    if (p != null) arenaTeam.setTeamBasePos1(p);
                }
                if (teamObject.has("teamBasePos2")) {
                    Location p = getLocation(gson.fromJson(teamObject.get("teamBasePos2"), Object.class));
                    if (p != null) arenaTeam.setTeamBasePos2(p);
                }
                JsonObject teamShop = gson.fromJson(teamObject.get("teamShop"), JsonObject.class);
                if (teamShop != null) {
                    arenaTeam.setTeamShop(new TeamShop(getLocation(gson.fromJson(teamShop.get("location"), Object.class)),
                            npcType(teamShop, arenaName, teamName), arenaTeam, gson.fromJson(
                            teamShop.get("uuid"), UUID.class)));
                }
                JsonObject teamUpgrades = gson.fromJson(teamObject.get("teamUpgrades"), JsonObject.class);
                if (teamUpgrades != null) {
                    arenaTeam.setTeamUpgrades(new TeamUpgrades(getLocation(gson.fromJson(teamUpgrades.get("location"), Object.class)),
                            npcType(teamUpgrades, arenaName, teamName), arenaTeam, gson.fromJson(
                            teamUpgrades.get("uuid"), UUID.class)));
                }
                JsonObject teamGenerator = gson.fromJson(teamObject.get("generator"), JsonObject.class);
                if (teamGenerator != null) {
                    arenaTeam.setGenerator(new BasicGenerator(getLocation(gson.fromJson(teamGenerator.get("location"), Object.class))));
                }
            }
            for (LinkedTreeMap generator: generators) {
                JsonObject generatorObject = gson.fromJson(gson.toJson(generator), JsonObject.class);
                GeneratorType generatorType = gson.fromJson(generatorObject.get("type"), GeneratorType.class);
                if (generatorType == null || getLocation(gson.fromJson(generatorObject.get("location"), Object.class)) == null) {
                    arena.getLoadProblems().add("a generator without a valid type or location was skipped");
                    continue;
                }
                switch (generatorType) {
                    case BASIC:
                        arena.addGenerator(new BasicGenerator(getLocation(gson.fromJson(generatorObject.get("location"), Object.class))));
                        break;
                    case DIAMOND:
                        arena.addGenerator(new DiamondGenerator(getLocation(gson.fromJson(generatorObject.get("location"), Object.class))));
                        break;
                    case EMERALD:
                        arena.addGenerator(new EmeraldGenerator(getLocation(gson.fromJson(generatorObject.get("location"), Object.class))));
                        break;
                    case OTHER:
                        if (!generatorObject.has("id") || !generatorObject.get("id").isJsonPrimitive()) {
                            arena.getLoadProblems().add("a custom generator without an id was skipped");
                            break;
                        }
                        arena.addGenerator(new CustomGenerator(
                                getLocation(gson.fromJson(generatorObject.get("location"), Object.class)),
                                generatorObject.get("id").getAsString()));
                        break;
                }
            }
            for (String gamerule: gamerules.keySet()) {
                arena.getGamerules().setGamerule(gamerule, gamerules.get(gamerule));
            }
            arena.setGamePhases(gamePhases);
            if (shopGuiId != null) arena.setShopGuiId(shopGuiId);
            if (upgradeGuiId != null) arena.setUpgradeGuiId(upgradeGuiId);
            if (jsonObject.has("tablist") && jsonObject.get("tablist").isJsonPrimitive()) {
                arena.setTablistId(jsonObject.get("tablist").getAsString());
            }
            if (jsonObject.has("scoreboards") && jsonObject.get("scoreboards").isJsonObject()) {
                Map<String, String> boards = new LinkedHashMap<>();
                for (Map.Entry<String, JsonElement> board : jsonObject.getAsJsonObject("scoreboards").entrySet()) {
                    if (board.getValue().isJsonPrimitive()) boards.put(board.getKey(), board.getValue().getAsString());
                }
                arena.setScoreboardIds(boards);
            }
            if (jsonObject.has("resourcePackUrl") && !jsonObject.get("resourcePackUrl").isJsonNull()) {
                arena.setResourcePackUrl(jsonObject.get("resourcePackUrl").getAsString());
            }
            if (jsonObject.has("resourcePackHash") && !jsonObject.get("resourcePackHash").isJsonNull()) {
                arena.setResourcePackHash(jsonObject.get("resourcePackHash").getAsString());
            }
            if (jsonObject.has("extra") && jsonObject.get("extra").isJsonObject()) {
                arena.setExtra(jsonObject.getAsJsonObject("extra"));
            }
            JsonObject unknown = new JsonObject();
            for (Map.Entry<String, JsonElement> entry : jsonObject.entrySet()) {
                if (!KNOWN_FIELDS.contains(entry.getKey())) unknown.add(entry.getKey(), entry.getValue());
            }
            arena.setUnknownFields(unknown);
            String rawPhasesId = rawId(jsonObject, "gamePhasesId");
            String rawGeneratorsId = rawId(jsonObject, "generatorsLeveling");
            arena.setUnresolvedIds(gamePhases == null ? rawPhasesId : null, generatorLeveling == null ? rawGeneratorsId : null);
            if (gamePhases == null && rawPhasesId != null) {
                arena.getLoadProblems().add("unknown game phases id '" + rawPhasesId + "'");
            }
            if (generatorLeveling == null && rawGeneratorsId != null) {
                arena.getLoadProblems().add("unknown generators config id '" + rawGeneratorsId + "'");
            }
            if (restoreProblem != null) arena.getLoadProblems().add(restoreProblem);
            if (ArenaMaps.isEnabled() && loadingWorld != null && !mapMissing && !ArenaMaps.hasTemplate(arenaName)) {
                createMissingTemplate(arenaName, loadingWorld);
            }
            if (enabled) {
                arena.getLoadProblems().addAll(ArenaValidator.validate(arena));
                if (!arena.getLoadProblems().isEmpty()) {
                    if (arena instanceof Arena loaded) {
                        loaded.autoDisable();
                    } else {
                        arena.disable();
                    }
                    NewBedwars.plugin.getLogger().warning("Arena " + arenaName + " was loaded DISABLED because: "
                            + String.join("; ", arena.getLoadProblems()));
                }
            }
            this.arena = arena;
        } catch (Exception e) {
            String what = loadingArena != null ? loadingArena : sourceFile != null ? "file " + sourceFile : "(unknown file)";
            NewBedwars.plugin.getLogger().log(Level.SEVERE, "Could not load arena " + what + ": " + e, e);
            if (loadingInstance != null) {
                try {
                    loadingInstance.discardDisplay();
                } catch (RuntimeException cleanup) {
                    NewBedwars.plugin.getLogger().log(Level.WARNING, "Could not discard the display of arena " + what, cleanup);
                }
            }
            if (loadingArena != null) {
                ArenaRegistry.unregister(loadingArena, loadingWorld);
            }
        }
    }

    private static String restoreIfNeeded(String arenaName, String worldName) {
        if (!ArenaMaps.isEnabled() || !ArenaMaps.hasTemplate(arenaName)) return null;
        boolean missing = !MapTemplateManager.isWorldFolder(ArenaMaps.worldFolder(worldName));
        if (!missing && !ArenaMaps.isDirty(arenaName)) return null;
        try {
            ArenaMaps.restoreOffline(arenaName, worldName);
            NewBedwars.plugin.getLogger().info("Restored map of arena " + arenaName + " from its template.");
            return null;
        } catch (IOException e) {
            NewBedwars.plugin.getLogger().log(Level.SEVERE, "Could not restore map of arena " + arenaName, e);
            return "the map could not be restored from its template (" + e.getMessage() + ")";
        }
    }

    private static void createMissingTemplate(String arenaName, World world) {
        try {
            ArenaMaps.createTemplate(arenaName, world);
            NewBedwars.plugin.getLogger().info("Created map template for arena " + arenaName + ".");
        } catch (IOException e) {
            NewBedwars.plugin.getLogger().log(Level.WARNING, "Could not create map template for arena " + arenaName
                    + " (the legacy reload will be used): " + e.getMessage());
        }
    }

    public void save(){
        String name = arena.getArenaName();
        Path target = NewBedwars.plugin.getDataFolder().toPath().resolve("data").resolve("arenas").resolve(name + ".json");
        Path backups = ArenaMaps.arenaBackupDir(name);
        int keep = Properties.BackupsKeep;
        String content;
        try {
            content = JsonUtils.beautifyJson(arena.toJson());
        } catch (IOException e) {
            NewBedwars.plugin.getLogger().log(Level.SEVERE, "Arena " + name + " could not be saved (invalid data); the old file was kept", e);
            return;
        }
        Runnable write = () -> {
            try {
                AtomicFileWriter.write(target, content, backups, keep);
            } catch (IOException e) {
                NewBedwars.plugin.getLogger().log(Level.SEVERE, "Could not write arena file " + target, e);
            }
        };
        if (NewBedwars.plugin.isEnabled()) {
            IOExecutor.submit(write);
        } else {
            write.run();
        }
    }

    static EntityType npcType(JsonObject npc, String arenaName, String teamName) {
        JsonElement raw = npc.get("entityType");
        String name = raw == null || raw.isJsonNull() ? null : raw.getAsString();
        EntityType type = VersionCompat.entityType(name);
        if (type != null) return type;
        NewBedwars.plugin.getLogger().warning("Arena " + arenaName + ": unknown NPC entity type '" + name
                + "' for team " + teamName + ", using VILLAGER instead");
        return EntityType.VILLAGER;
    }

    private static Integer optionalInt(JsonObject json, String key) {
        JsonElement value = json.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) return null;
        return value.getAsInt();
    }

    private Location getLocation(Object object) {
        if (object == null) {
            return null;
        }
        if (object instanceof JsonObject jobject) {
            for (String key : List.of("world", "x", "y", "z", "yaw", "pitch")) {
                if (!jobject.has(key) || jobject.get(key).isJsonNull()) return null;
            }
            return new Location(
                    NewBedwars.plugin.getServer().getWorld(jobject.get("world").getAsString()),
                    jobject.get("x").getAsDouble(),
                    jobject.get("y").getAsDouble(),
                    jobject.get("z").getAsDouble(),
                    jobject.get("yaw").getAsFloat(),
                    jobject.get("pitch").getAsFloat()
            );
        }else if (object instanceof Location) {
            return (Location) object;
        }else if (object instanceof LinkedTreeMap map) {
            for (String key : List.of("world", "x", "y", "z", "yaw", "pitch")) {
                if (map.get(key) == null) return null;
            }
            return new Location(
                    NewBedwars.plugin.getServer().getWorld((String) map.get("world")),
                    Double.parseDouble(map.get("x").toString()),
                    Double.parseDouble(map.get("y").toString()),
                    Double.parseDouble(map.get("z").toString()),
                    Float.parseFloat(map.get("yaw").toString()),
                    Float.parseFloat(map.get("pitch").toString())
            );
        }else {
            return null;
        }
    }
}
