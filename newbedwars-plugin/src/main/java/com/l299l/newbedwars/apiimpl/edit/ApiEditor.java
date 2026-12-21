package com.l299l.newbedwars.apiimpl.edit;

import com.l299l.newbedwars.arena.generators.leveling.GeneratorLeveling;
import com.l299l.newbedwars.arena.phases.GamePhases;
import com.l299l.newbedwars.commands.bedwars.admin.setup.advanced.SetGamePhasesCommand;
import com.l299l.newbedwars.config.ModesFile;
import com.l299l.newbedwars.scoreboard.ScoreboardManager;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import com.l299l.newbedwars.utils.MainThread;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.apiimpl.ApiPersistence;
import com.l299l.newbedwars.api.edit.ArenaEditor;
import com.l299l.newbedwars.api.view.Gamerule;
import com.l299l.newbedwars.api.view.GeneratorKind;
import com.l299l.newbedwars.api.edit.TeamEditor;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.generators.CustomGenerator;
import com.l299l.newbedwars.arena.generators.DiamondGenerator;
import com.l299l.newbedwars.arena.generators.EmeraldGenerator;
import com.l299l.newbedwars.arena.generators.Generator;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.tablist.TablistLayout;
import com.l299l.newbedwars.tablist.TablistManager;
import com.l299l.newbedwars.utils.TeamColorId;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.Optional;

public final class ApiEditor implements ArenaEditor {
    private static final Pattern SHA1 = Pattern.compile("[0-9a-fA-F]{40}");

    private final IArena arena;

    public ApiEditor(IArena arena) {
        this.arena = arena;
        requireEditable();
    }

    void requireEditable() {
        if (arena.status() != GameStatus.waiting) {
            throw new IllegalStateException("arena " + arena.getArenaName() + " can only be edited while it is waiting (is " + arena.status() + ")");
        }
    }

    void requireInArenaWorld(Location location) {
        World world = arena.getArenaWorld();
        if (location == null || location.getWorld() == null || !location.getWorld().equals(world)) {
            throw new IllegalArgumentException("the location must be in the arena world");
        }
    }

    void changed() {
        ApiPersistence.requestSave(arena);
    }

    IArena arena() {
        return arena;
    }

    @Override
    public void setMinPlayers(int minPlayers) {
        MainThread.require("ArenaEditor.setMinPlayers");
        requireEditable();
        if (minPlayers < 1) throw new IllegalArgumentException("minPlayers must be at least 1");
        arena.setMinPlayers(minPlayers);
        changed();
    }

    @Override
    public void setGamerule(Gamerule rule, boolean value) {
        MainThread.require("ArenaEditor.setGamerule");
        requireEditable();
        if (rule == null) throw new IllegalArgumentException("rule is null");
        arena.getGamerules().setGamerule(rule.getKey(), value);
        changed();
    }

    @Override
    public void setMaxInTeam(int maxInTeam) {
        MainThread.require("ArenaEditor.setMaxInTeam");
        requireEditable();
        if (maxInTeam < 1) throw new IllegalArgumentException("maxInTeam must be at least 1");
        arena.setMaxInTeam(maxInTeam);
        changed();
    }

    @Override
    public void setWaitingSpawn(Location location) {
        MainThread.require("ArenaEditor.setWaitingSpawn");
        requireEditable();
        requireInArenaWorld(location);
        arena.setWaitingSpawn(location.clone());
        changed();
    }

    @Override
    public TeamEditor createTeam(String name, String colorId) {
        MainThread.require("ArenaEditor.createTeam");
        requireEditable();
        if (name == null || name.isBlank()) throw new IllegalArgumentException("the team needs a name");
        TeamColorId id = TeamColorId.byName(colorId);
        if (id == null) throw new IllegalArgumentException("not a color: " + colorId);
        if (arena.getTeam(name) != null) throw new IllegalArgumentException("team " + name + " already exists");
        arena.createTeam(name, id);
        changed();
        return new ApiTeamEditor(this, arena.getTeam(name));
    }

    @Override
    public Optional<TeamEditor> getTeam(String name) {
        MainThread.require("ArenaEditor.getTeam");
        Team team = arena.getTeam(name);
        return team == null ? Optional.empty() : Optional.of(new ApiTeamEditor(this, team));
    }

    @Override
    public boolean removeTeam(String name) {
        MainThread.require("ArenaEditor.removeTeam");
        requireEditable();
        boolean removed = arena.removeTeam(name);
        if (removed) changed();
        return removed;
    }

    @Override
    public void addGenerator(GeneratorKind kind, Location location) {
        MainThread.require("ArenaEditor.addGenerator");
        requireEditable();
        requireInArenaWorld(location);
        Generator generator = switch (kind) {
            case DIAMOND -> new DiamondGenerator(location.clone());
            case EMERALD -> new EmeraldGenerator(location.clone());
            default -> throw new IllegalArgumentException("only DIAMOND and EMERALD generators belong to the map; use TeamEditor#setGenerator for a team generator");
        };
        arena.addGenerator(generator);
        changed();
    }

    @Override
    public void addCustomGenerator(String id, Location location) {
        MainThread.require("ArenaEditor.addCustomGenerator");
        requireEditable();
        requireInArenaWorld(location);
        if (id == null || arena.getGeneratorsLeveling() == null || arena.getGeneratorsLeveling().getCustomGenerator(id) == null) {
            throw new IllegalArgumentException("the generator file of the arena has no custom generator '" + id + "'");
        }
        String stored = arena.getGeneratorsLeveling().getCustomGenerator(id).id();
        arena.addGenerator(new CustomGenerator(location.clone(), stored));
        changed();
    }

    @Override
    public boolean removeGenerator(int index) {
        MainThread.require("ArenaEditor.removeGenerator");
        requireEditable();
        boolean removed = arena.removeGenerator(index) != null;
        if (removed) changed();
        return removed;
    }

    @Override
    public void setWaitingRegion(Location first, Location second) {
        MainThread.require("ArenaEditor.setWaitingRegion");
        requireEditable();
        requireInArenaWorld(first);
        requireInArenaWorld(second);
        arena.setWaitingPos1(first.clone());
        arena.setWaitingPos2(second.clone());
        changed();
    }

    @Override
    public void setWaitingTime(int seconds) {
        MainThread.require("ArenaEditor.setWaitingTime");
        requireEditable();
        if (seconds < 0) throw new IllegalArgumentException("waiting time can't be negative");
        arena.setWaitingTime(seconds);
        changed();
    }

    @Override
    public void setRespawnTime(int seconds) {
        MainThread.require("ArenaEditor.setRespawnTime");
        requireEditable();
        if (seconds < 0) throw new IllegalArgumentException("respawn time can't be negative");
        arena.setRespawnTime(seconds);
        changed();
    }

    @Override
    public void setQuickVoidY(Integer y) {
        MainThread.require("ArenaEditor.setQuickVoidY");
        requireEditable();
        if (y == null) arena.clearQuickVoidY();
        else arena.setQuickVoidY(y);
        changed();
    }

    @Override
    public void setGamePhases(String id) {
        MainThread.require("ArenaEditor.setGamePhases");
        requireEditable();
        GamePhases phases = id == null ? null : SetGamePhasesCommand.find(id);
        if (phases == null) throw new IllegalArgumentException("there is no phase list " + id);
        arena.setGamePhases(phases);
        changed();
    }

    @Override
    public void setGeneratorConfig(String id) {
        MainThread.require("ArenaEditor.setGeneratorConfig");
        requireEditable();
        GeneratorLeveling leveling = id == null ? null : NewBedwars.plugin.getGeneratorLeveling().get(id);
        if (leveling == null) throw new IllegalArgumentException("there is no generator config " + id);
        arena.setGeneratorsLeveling(leveling);
        changed();
    }

    @Override
    public void setScoreboard(String state, String id) {
        MainThread.require("ArenaEditor.setScoreboard");
        requireEditable();
        String key = ModesFile.SCOREBOARD_STATES.stream().filter(s -> s.equalsIgnoreCase(state)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("unknown scoreboard state " + state));
        Map<String, String> ids = new LinkedHashMap<>(arena.getScoreboardIds());
        if (id == null) {
            ids.remove(key);
        } else {
            ScoreboardManager boards = NewBedwars.plugin.getScoreboardManager();
            String found = boards == null ? null : boards.find(id);
            if (found == null) throw new IllegalArgumentException("there is no scoreboard " + id);
            ids.put(key, found);
        }
        arena.setScoreboardIds(ids);
        changed();
    }

    @Override
    public void setResourcePack(String url, String hash) {
        MainThread.require("ArenaEditor.setResourcePack");
        requireEditable();
        if (hash != null && (url == null || !SHA1.matcher(hash).matches())) {
            throw new IllegalArgumentException("the hash must be 40 hex characters and needs a link");
        }
        if (url != null && url.isBlank()) throw new IllegalArgumentException("the link is empty");
        arena.setResourcePackUrl(url);
        arena.setResourcePackHash(hash);
        changed();
    }

    @Override
    public void save() {
        MainThread.require("ArenaEditor.save");
        ApiPersistence.saveNow(arena);
    }

    @Override
    public void setShopGui(String guiId) {
        MainThread.require("ArenaEditor.setShopGui");
        requireEditable();
        arena.setShopGuiId(requireGui(guiId));
        changed();
    }

    @Override
    public void setUpgradeGui(String guiId) {
        MainThread.require("ArenaEditor.setUpgradeGui");
        requireEditable();
        arena.setUpgradeGuiId(requireGui(guiId));
        changed();
    }

    @Override
    public void setTablist(String layoutId) {
        MainThread.require("ArenaEditor.setTablist");
        requireEditable();
        String stored = null;
        TablistManager manager = NewBedwars.plugin.getTablistManager();
        if (layoutId != null) {
            TablistLayout layout = manager == null ? null : manager.getConfig().find(layoutId);
            if (layout == null) throw new IllegalArgumentException("there is no tab list layout " + layoutId);
            stored = layout.id();
        }
        arena.setTablistId(stored);
        changed();
        if (manager != null) manager.refresh(arena);
    }

    private static String requireGui(String guiId) {
        if (guiId == null || NewBedwars.plugin.getGuiManager().getGui(guiId) == null) {
            throw new IllegalArgumentException("there is no GUI with the id " + guiId);
        }
        return guiId;
    }
}
