package com.l299l.newbedwars.apiimpl.edit;

import com.l299l.newbedwars.utils.MainThread;
import com.l299l.newbedwars.api.edit.TeamEditor;
import com.l299l.newbedwars.arena.generators.BasicGenerator;
import com.l299l.newbedwars.arena.shops.TeamShop;
import com.l299l.newbedwars.arena.shops.TeamUpgrades;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.commands.bedwars.admin.setup.TabArgsUtils;
import com.l299l.newbedwars.utils.TeamColorId;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;

public final class ApiTeamEditor implements TeamEditor {
    private final ApiEditor editor;
    private final Team team;

    ApiTeamEditor(ApiEditor editor, Team team) {
        this.editor = editor;
        this.team = team;
    }

    private void prepare(Location location) {
        editor.requireEditable();
        if (location != null) editor.requireInArenaWorld(location);
    }

    private static void requireNpcType(EntityType type) {
        if (type == null || TabArgsUtils.wrongEntities().contains(type)) {
            throw new IllegalArgumentException(type + " can not be used as an NPC (it must be a living entity)");
        }
    }

    @Override
    public String getName() {
        return team.getName();
    }

    @Override
    public void setColorId(String colorId) {
        MainThread.require("TeamEditor.setColorId");
        editor.requireEditable();
        TeamColorId id = TeamColorId.byName(colorId);
        if (id == null) throw new IllegalArgumentException("not a color: " + colorId);
        team.setColor(id);
        editor.changed();
    }

    @Override
    public void setDisplayName(String displayName) {
        MainThread.require("TeamEditor.setDisplayName");
        editor.requireEditable();
        team.setDisplayName(displayName);
        editor.changed();
    }

    @Override
    public void setSpawn(Location location) {
        MainThread.require("TeamEditor.setSpawn");
        prepare(location);
        team.setTeamSpawn(location.clone());
        editor.changed();
    }

    @Override
    public void setBed(Location location) {
        MainThread.require("TeamEditor.setBed");
        prepare(location);
        if (!location.getBlock().getType().name().endsWith("_BED")) {
            throw new IllegalArgumentException("there is no bed at " + location.getBlockX() + " " + location.getBlockY() + " " + location.getBlockZ());
        }
        team.setTeamBed(location.clone());
        editor.changed();
    }

    @Override
    public void clearBed() {
        MainThread.require("TeamEditor.clearBed");
        editor.requireEditable();
        team.clearTeamBed();
        editor.changed();
    }

    @Override
    public void setShop(Location location, EntityType npcType) {
        MainThread.require("TeamEditor.setShop");
        prepare(location);
        requireNpcType(npcType);
        team.setTeamShop(new TeamShop(location.clone(), npcType, team));
        editor.changed();
    }

    @Override
    public void clearShop() {
        MainThread.require("TeamEditor.clearShop");
        editor.requireEditable();
        team.setTeamShop(null);
        editor.changed();
    }

    @Override
    public void setUpgrades(Location location, EntityType npcType) {
        MainThread.require("TeamEditor.setUpgrades");
        prepare(location);
        requireNpcType(npcType);
        team.setTeamUpgrades(new TeamUpgrades(location.clone(), npcType, team));
        editor.changed();
    }

    @Override
    public void clearUpgrades() {
        MainThread.require("TeamEditor.clearUpgrades");
        editor.requireEditable();
        team.setTeamUpgrades(null);
        editor.changed();
    }

    @Override
    public void setGenerator(Location location) {
        MainThread.require("TeamEditor.setGenerator");
        prepare(location);
        team.setGenerator(new BasicGenerator(location.clone()));
        editor.changed();
    }

    @Override
    public void clearGenerator() {
        MainThread.require("TeamEditor.clearGenerator");
        editor.requireEditable();
        team.setGenerator(null);
        editor.changed();
    }

    @Override
    public void setBaseRegion(Location first, Location second) {
        MainThread.require("TeamEditor.setBaseRegion");
        prepare(first);
        prepare(second);
        if (first == null || second == null) throw new IllegalArgumentException("both corners are needed");
        team.setTeamBasePos1(first.clone());
        team.setTeamBasePos2(second.clone());
        editor.changed();
    }

    @Override
    public void setBuildProtection(Location first, Location second) {
        MainThread.require("TeamEditor.setBuildProtection");
        prepare(first);
        prepare(second);
        if (first == null || second == null) throw new IllegalArgumentException("both corners are needed");
        team.setTeamBuildProtAreaPos1(first.clone());
        team.setTeamBuildProtAreaPos2(second.clone());
        editor.changed();
    }
}
