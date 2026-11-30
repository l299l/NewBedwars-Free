package com.l299l.newbedwars.arena.setup;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.gamerules.Gamerules;
import com.l299l.newbedwars.arena.generators.Generator;
import com.l299l.newbedwars.arena.generators.GeneratorType;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.text.TextRenderer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ArenaInfo {
    private ArenaInfo() {
    }

    public record TeamSetting(MessageKey labelKey, Material icon, boolean area, boolean set, Location pos1, Location pos2) {
        public String label(Player viewer) {
            return NewBedwars.plugin.getMessages().getMsg(viewer, labelKey);
        }

        public Component labelText(Player viewer) {
            return text(viewer, labelKey);
        }

        static TeamSetting point(MessageKey label, Material icon, boolean set, Location pos) {
            return new TeamSetting(label, icon, false, set, pos, null);
        }

        static TeamSetting area(MessageKey label, Material icon, boolean set, Location pos1, Location pos2) {
            return new TeamSetting(label, icon, true, set, pos1, pos2);
        }
    }

    public static List<TeamSetting> teamSettings(Team team) {
        List<TeamSetting> list = new ArrayList<>();
        list.add(TeamSetting.point(Msg.INFO_BED, Material.RED_BED, team.isBedSet(),
                team.isBedSet() ? team.getTeamBed().getLocation() : null));
        list.add(TeamSetting.point(Msg.INFO_SPAWN, Material.BEDROCK, team.isSpawnSet(), team.getTeamSpawn()));
        list.add(TeamSetting.point(Msg.INFO_SHOP, Material.CHEST, team.isShopSet(),
                team.isShopSet() ? team.getTeamShop().getLocation() : null));
        list.add(TeamSetting.point(Msg.INFO_UPGRADES, Material.ANVIL, team.isUpgradesSet(),
                team.isUpgradesSet() ? team.getTeamUpgrades().getLocation() : null));
        list.add(TeamSetting.point(Msg.INFO_GENERATOR, Material.DROPPER, team.isGeneratorSet(),
                team.isGeneratorSet() ? team.getGenerator().getLocation() : null));
        list.add(TeamSetting.area(Msg.INFO_BUILD_PROT, Material.RED_CONCRETE, team.isBuildProtAreaPosSet(),
                team.getTeamBuildProtAreaPos1(), team.getTeamBuildProtAreaPos2()));
        list.add(TeamSetting.area(Msg.INFO_BASE_AREA, Material.RED_STAINED_GLASS, team.isBasePosSet(),
                team.getTeamBasePos1(), team.getTeamBasePos2()));
        return list;
    }

    public static Map<String, Boolean> gamerules(Gamerules g) {
        Map<String, Boolean> map = new LinkedHashMap<>();
        map.put("RandomTeams", g.RandomTeams);
        map.put("AllowParties", g.AllowParties);
        map.put("AllowSpectators", g.AllowSpectators);
        map.put("AllowTeamChat", g.AllowTeamChat);
        map.put("AllowGlobalChat", g.AllowGlobalChat);
        map.put("AllowPrivateChat", g.AllowPrivateChat);
        map.put("AllowTeamDamage", g.AllowTeamDamage);
        map.put("MakeSwordsPermanent", g.MakeSwordsPermanent);
        map.put("MakeToolsPermanent", g.MakeToolsPermanent);
        map.put("AllowMultipleGolems", g.AllowMultipleGolems);
        map.put("SplitPartiesToStart", g.SplitPartiesToStart);
        map.put("MapVote", g.MapVote);
        map.put("TeamSelection", g.TeamSelection);
        map.put("TeamSelectionBalanced", g.TeamSelectionBalanced);
        map.put("TeamSelectionPartyLeader", g.TeamSelectionPartyLeader);
        map.put("AllowSpectatingOtherTeams", g.AllowSpectatingOtherTeams);
        map.put("TeamChatByDefault", g.TeamChatByDefault);
        return map;
    }

    public static int generatorCount(IArena arena, GeneratorType type) {
        int count = 0;
        for (Generator g : arena.getGenerators()) {
            if (g.getType() == type) count++;
        }
        return count;
    }

    public static Component text(Player viewer, MessageKey key) {
        return TextRenderer.render(key, RenderContext.of(viewer));
    }

    public static Component text(Player viewer, MessageKey key, RenderContext ctx) {
        return TextRenderer.render(key, ctx);
    }

    public static Component text(Player viewer, String key) {
        return text(viewer, new MessageKey(key));
    }

    public static Component notSet(Player viewer) {
        return text(viewer, Msg.INFO_NOT_SET).colorIfAbsent(NamedTextColor.RED);
    }

    public static Component loc(Player viewer, Location loc) {
        if (loc == null) return notSet(viewer);
        return Component.text(loc.getBlockX() + " " + loc.getBlockY() + " " + loc.getBlockZ(), NamedTextColor.WHITE);
    }

    public static Component tickText(Player viewer, boolean set) {
        return text(viewer, set ? Msg.INFO_TICK : Msg.INFO_CROSS).colorIfAbsent(set ? NamedTextColor.GREEN : NamedTextColor.RED);
    }

    public static String tick(boolean set) {
        return TextOut.legacy(tickText(null, set));
    }

    public static Component bool(Player viewer, Boolean value) {
        if (value == null) return notSet(viewer);
        return text(viewer, value ? Msg.INFO_TRUE : Msg.INFO_FALSE).colorIfAbsent(value ? NamedTextColor.GREEN : NamedTextColor.RED);
    }

    public static Component value(Player viewer, Object value) {
        return value != null ? Component.text(String.valueOf(value), NamedTextColor.WHITE) : notSet(viewer);
    }

    public static Component seconds(Player viewer, int seconds) {
        return Component.text(seconds + TextOut.plain(text(viewer, Msg.UNIT_SECONDS_SHORT)), NamedTextColor.WHITE);
    }

    public static Component ruleLabel(Player viewer, String rule) {
        Component label = text(viewer, "Info-Rule-" + rule);
        return TextOut.plain(label).isEmpty() ? Component.text(rule) : label;
    }
}
