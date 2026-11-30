package com.l299l.newbedwars.commands.bedwars.admin.setup.normal;

import com.l299l.newbedwars.arena.generators.CustomGenerator;
import com.l299l.newbedwars.arena.generators.leveling.CustomGeneratorSettings;
import com.l299l.newbedwars.arena.generators.leveling.GeneratorLeveling;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.config.lang.Msg;
import net.kyori.adventure.text.format.NamedTextColor;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.generators.*;
import com.l299l.newbedwars.arena.setup.Setup;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import com.l299l.newbedwars.arena.setup.DecoUtils;
import com.l299l.newbedwars.commands.bedwars.admin.setup.TabArgsUtils;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SetGeneratorCommand extends BwCommand {

    @Override
    public String getName() {
        return "setGenerator";
    }

    @Override
    public String getSyntax() {
        return "/bw setGenerator <generatorType> (<generatorTeamName>|<customId>) (<x> <y> <z>)";
    }




    @Override
    public void perform(Player player, String[] args, IArena arena) {
        if (args.length < 2) {
            usage(player);
            return;
        }
        try {
            GeneratorType type = GeneratorType.valueOf(args[1].toUpperCase());
            if (type == GeneratorType.DIAMOND || type == GeneratorType.EMERALD) {
                if (args.length == 2) {
                    arena.addGenerator(createGenerator(type, player.getLocation()));
                    msg.sendValue(player, Msg.SET_GENERATOR_SUCCESS, type.name() + " " + player.getLocation().getBlockX() + " " + player.getLocation().getBlockY() + " " + player.getLocation().getBlockZ());
                    DecoUtils.summonSetupArmorStand(player.getLocation(), DecoUtils.tag(type == GeneratorType.EMERALD ? NamedTextColor.GREEN : NamedTextColor.BLUE, "Generator"));
                    return;
                }
                if (args.length < 5) {
                    usage(player);
                    return;
                }
                try {
                    int x = Integer.parseInt(args[2]);
                    int y = Integer.parseInt(args[3]);
                    int z = Integer.parseInt(args[4]);
                    arena.addGenerator(createGenerator(type, new Location(player.getWorld(), x, y, z)));
                    msg.sendValue(player, Msg.SET_GENERATOR_SUCCESS, type.name() + " " + x + " " + y + " " + z);
                    DecoUtils.summonSetupArmorStand(new Location(player.getWorld(), x, y, z), DecoUtils.tag(type == GeneratorType.EMERALD ? NamedTextColor.GREEN : NamedTextColor.BLUE, "Generator"));
                } catch (NumberFormatException e) {
                    usage(player);
                }
            } else if (type == GeneratorType.BASIC) {
                if (args.length == 3) {
                    Team team = arena.getTeams().get(args[2]);
                    if (team == null) {
                        player.sendMessage(msg.getMsg(player, Msg.TEAM_NOT_FOUND));
                        return;
                    }
                    if (team.getGenerator() != null) {
                        DecoUtils.removeArmorStandAt(team.getGenerator().getLocation(), DecoUtils.tag(team.textColor(), "Generator"));
                    }
                    team.setGenerator(createGenerator(type, player.getLocation()));
                    msg.sendValue(player, Msg.SET_GENERATOR_SUCCESS, type.name() + " " + player.getLocation().getBlockX() + " " + player.getLocation().getBlockY() + " " + player.getLocation().getBlockZ());
                    DecoUtils.summonSetupArmorStand(player.getLocation(), DecoUtils.tag(team.textColor(), "Generator"));
                    return;
                }
                if (args.length == 6) {
                    try {
                        Team team = arena.getTeams().get(args[2]);
                        if (team == null) {
                            player.sendMessage(msg.getMsg(player, Msg.TEAM_NOT_FOUND));
                            return;
                        }
                        if (team.getGenerator() != null) {
                            DecoUtils.removeArmorStandAt(team.getGenerator().getLocation(), DecoUtils.tag(team.textColor(), "Generator"));
                        }
                        int x = Integer.parseInt(args[3]);
                        int y = Integer.parseInt(args[4]);
                        int z = Integer.parseInt(args[5]);
                        team.setGenerator(createGenerator(type, new Location(player.getWorld(), x, y, z)));
                        msg.sendValue(player, Msg.SET_GENERATOR_SUCCESS, type.name() + " " + x + " " + y + " " + z);
                        DecoUtils.summonSetupArmorStand(team.getGenerator().getLocation(), DecoUtils.tag(team.textColor(), "Generator"));
                    } catch (NumberFormatException e) {
                        usage(player);
                    }
                }else {
                    usage(player);
                }
            } else if (type == GeneratorType.OTHER && arena.getSetupMode() == Setup.ADVANCED_SETUP) {
                setCustomGenerator(player, args, arena);
            } else {
                usage(player);
            }
        } catch (IllegalArgumentException e) {
            usage(player);
        }
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        IArena arena = ArenaRegistry.byWorld(player.getWorld());
        if (arena == null) return new ArrayList<>();
        if (args.length == 2) {
            if (arena.getSetupMode() == Setup.ADVANCED_SETUP) {
                return new ArrayList<>(Arrays.asList("DIAMOND", "EMERALD", "BASIC", "OTHER"));
            }else {
                return new ArrayList<>(Arrays.asList("DIAMOND", "EMERALD", "BASIC"));
            }
        }
        if (args.length > 2) {
            if (args[1].equalsIgnoreCase("DIAMOND") || args[1].equalsIgnoreCase("EMERALD")) {
                return TabArgsUtils.getTabCords(player, args, 3);
            } else if (args[1].equalsIgnoreCase("BASIC")) {
                return TabArgsUtils.getTabCordsWithTeam(player, args, 3);
            } else if (args[1].equalsIgnoreCase("OTHER") && arena.getSetupMode() == Setup.ADVANCED_SETUP) {
                if (args.length == 3) {
                    return arena.getGeneratorsLeveling() == null ? new ArrayList<>() : customIds(arena.getGeneratorsLeveling());
                }
                return TabArgsUtils.getTabCords(player, args, 4);
            }
        }
        return null;
    }

    private void setCustomGenerator(Player player, String[] args, IArena arena) {
        if (args.length != 3 && args.length != 6) {
            usage(player);
            return;
        }
        GeneratorLeveling leveling = arena.getGeneratorsLeveling();
        if (leveling == null || leveling.getCustomGenerator(args[2]) == null) {
            msg.send(player, Msg.SET_GENERATOR_UNKNOWN_CUSTOM, RenderContext.of(player).withText("id", args[2]).withText("list", leveling == null || leveling.getCustomGenerators().isEmpty() ? "-" : String.join(", ", customIds(leveling))));
            return;
        }
        String id = leveling.getCustomGenerator(args[2]).id();
        Location location = player.getLocation();
        if (args.length == 6) {
            try {
                location = new Location(player.getWorld(), Integer.parseInt(args[3]), Integer.parseInt(args[4]), Integer.parseInt(args[5]));
            } catch (NumberFormatException e) {
                usage(player);
                return;
            }
        }
        arena.addGenerator(new CustomGenerator(location, id));
        msg.sendValue(player, Msg.SET_GENERATOR_SUCCESS, id + " " + location.getBlockX() + " " + location.getBlockY() + " " + location.getBlockZ());
        DecoUtils.summonSetupArmorStand(location, DecoUtils.tag(NamedTextColor.WHITE, "Generator"));
    }

    private static List<String> customIds(GeneratorLeveling leveling) {
        List<String> ids = new ArrayList<>();
        for (CustomGeneratorSettings c : leveling.getCustomGenerators().values()) ids.add(c.id());
        return ids;
    }

    private Generator createGenerator(GeneratorType type, Location location) {
        return switch (type) {
            case DIAMOND -> new DiamondGenerator(location);
            case EMERALD -> new EmeraldGenerator(location);
            case BASIC -> new BasicGenerator(location);
            default -> null;
        };
    }

}
