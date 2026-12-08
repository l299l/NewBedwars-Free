package com.l299l.newbedwars.commands.bedwars.admin.setup.normal;

import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.setup.DecoUtils;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import com.l299l.newbedwars.commands.bedwars.admin.setup.TabArgsUtils;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

public class SetPositionCommand extends BwCommand {

    public enum Point {
        WAITING_POS1("setWaitingPos1", Msg.WAITING_POS1_SET,
                IArena::setWaitingPos1, IArena::getWaitingPos1),
        WAITING_POS2("setWaitingPos2", Msg.WAITING_POS2_SET,
                IArena::setWaitingPos2, IArena::getWaitingPos2),
        WAITING_SPAWN("setWaitingSpawn", Msg.WAITING_SPAWN_SET,
                IArena::setWaitingSpawn, IArena::getWaitingSpawn),
        TEAM_SPAWN("setTeamSpawn", Msg.SET_TEAM_SPAWN_SUCCESS,
                Team::setTeamSpawn, Team::getTeamSpawn, "Spawn"),
        TEAM_BASE_POS1("setTeamBasePos1", Msg.TEAM_BASE_POS1_SET,
                Team::setTeamBasePos1, Team::getTeamBasePos1, null),
        TEAM_BASE_POS2("setTeamBasePos2", Msg.TEAM_BASE_POS2_SET,
                Team::setTeamBasePos2, Team::getTeamBasePos2, null),
        TEAM_BUILD_PROT_POS1("setTeamBuildProtAreaPos1", Msg.TEAM_BUILD_PROT_AREA_POS1_SET,
                Team::setTeamBuildProtAreaPos1, Team::getTeamBuildProtAreaPos1, null),
        TEAM_BUILD_PROT_POS2("setTeamBuildProtAreaPos2", Msg.TEAM_BUILD_PROT_AREA_POS2_SET,
                Team::setTeamBuildProtAreaPos2, Team::getTeamBuildProtAreaPos2, null);

        final String command;
        final MessageKey messageKey;
        final BiConsumer<IArena, Location> arenaSetter;
        final Function<IArena, Location> arenaGetter;
        final BiConsumer<Team, Location> teamSetter;
        final Function<Team, Location> teamGetter;

        final String marker;

        Point(String command, MessageKey messageKey,
              BiConsumer<IArena, Location> setter, Function<IArena, Location> getter) {
            this(command, messageKey, setter, getter, null, null, null);
        }

        Point(String command, MessageKey messageKey,
              BiConsumer<Team, Location> setter, Function<Team, Location> getter, String marker) {
            this(command, messageKey, null, null, setter, getter, marker);
        }

        Point(String command, MessageKey messageKey,
              BiConsumer<IArena, Location> arenaSetter, Function<IArena, Location> arenaGetter,
              BiConsumer<Team, Location> teamSetter, Function<Team, Location> teamGetter, String marker) {
            this.command = command;
            this.messageKey = messageKey;
            this.arenaSetter = arenaSetter;
            this.arenaGetter = arenaGetter;
            this.teamSetter = teamSetter;
            this.teamGetter = teamGetter;
            this.marker = marker;
        }

        boolean isTeamPoint() {
            return teamSetter != null;
        }
    }

    private final Point point;

    public SetPositionCommand(Point point) {
        this.point = point;
    }

    @Override public String getName() { return point.command; }

    @Override
    public String getSyntax() {
        return "/bw " + point.command + (point.isTeamPoint() ? " <teamName>" : "") + " (<x> <y> <z>)";
    }

    @Override
    public void perform(Player player, String[] args, IArena arena) {
        if (!point.isTeamPoint()) {
            Location loc = locationArg(player, args, 1);
            if (loc == null) {
                usage(player);
                return;
            }
            point.arenaSetter.accept(arena, loc);
            msg.sendValue(player, point.messageKey, blockXYZ(point.arenaGetter.apply(arena)));
            return;
        }
        Team team = args.length >= 2 ? arena.getTeams().get(args[1]) : null;
        Location loc = team == null ? null : locationArg(player, args, 2);
        if (loc == null) {
            usage(player);
            return;
        }
        Location old = point.teamGetter.apply(team);
        if (point.marker != null && old != null) DecoUtils.removeArmorStandAt(old, DecoUtils.tag(team.textColor(), point.marker));
        point.teamSetter.accept(team, loc);
        Location set = point.teamGetter.apply(team);
        msg.sendValue(player, point.messageKey, blockXYZ(set));
        if (point.marker != null) DecoUtils.summonSetupArmorStand(set, DecoUtils.tag(team.textColor(), point.marker));
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        return point.isTeamPoint()
                ? TabArgsUtils.getTabCordsWithTeam(player, args, 2)
                : TabArgsUtils.getTabCords(player, args, 2);
    }
}
