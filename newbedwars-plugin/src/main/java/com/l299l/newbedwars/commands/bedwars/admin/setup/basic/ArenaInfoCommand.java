package com.l299l.newbedwars.commands.bedwars.admin.setup.basic;

import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.generators.GeneratorType;
import com.l299l.newbedwars.arena.generators.leveling.GeneratorLeveling;
import com.l299l.newbedwars.arena.setup.ArenaInfo;
import com.l299l.newbedwars.arena.setup.Setup;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.commands.bedwars.SubCommand;
import com.l299l.newbedwars.gui.configuration.setup.guis.ArenaInfoGUI;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextOut;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;

import java.util.List;

public class ArenaInfoCommand extends SubCommand {
    @Override
    public String getName() {
        return "info";
    }

    @Override
    public String getSyntax() {
        return "/bw info [gui]";
    }




    @Override
    public void perform(Player player, String[] args, IArena arena) {
        if (args.length > 1 && args[1].equalsIgnoreCase("gui")) {
            player.openInventory(new ArenaInfoGUI(player, arena).getInventory());
            return;
        }

        boolean isAdvanced = arena.getSetupMode() == Setup.ADVANCED_SETUP;

        Component line = Component.text("=-=-=-=-=-=- ", NamedTextColor.AQUA)
                .append(text(player, Msg.INFO_HEADER).colorIfAbsent(NamedTextColor.WHITE))
                .append(Component.text(" =-=-=-=-=-=-", NamedTextColor.AQUA));
        player.sendMessage(line);

        player.sendMessage(field(player, Msg.INFO_NAME, Component.text(arena.getArenaName(), NamedTextColor.WHITE)));
        player.sendMessage(field(player, Msg.INFO_SETUP_MODE, Component.text(String.valueOf(arena.getSetupMode()), NamedTextColor.WHITE)));
        player.sendMessage(field(player, Msg.INFO_WAITING_TIME, ArenaInfo.seconds(player, arena.getWaitingTime())));
        player.sendMessage(field(player, Msg.INFO_MIN_PLAYERS, Component.text(arena.getMinPlayers(), NamedTextColor.WHITE)));
        player.sendMessage(field(player, Msg.INFO_MAX_PER_TEAM, Component.text(arena.getMaxInTeam(), NamedTextColor.WHITE)));
        player.sendMessage(field(player, Msg.INFO_QUICK_VOID_Y, ArenaInfo.value(player, arena.getQuickVoidY())));
        player.sendMessage(field(player, Msg.INFO_WAITING_SPAWN, ArenaInfo.loc(player, arena.getWaitingSpawn())));
        player.sendMessage(field(player, Msg.INFO_WAITING_POS1, ArenaInfo.loc(player, arena.getWaitingPos1())));
        player.sendMessage(field(player, Msg.INFO_WAITING_POS2, ArenaInfo.loc(player, arena.getWaitingPos2())));

        player.sendMessage(Component.empty());
        var teams = arena.getTeams();
        player.sendMessage(ArenaInfo.text(player, Msg.INFO_TEAMS, RenderContext.of(player).with("count", teams.size()))
                .colorIfAbsent(NamedTextColor.AQUA));
        for (Team team : teams.values()) {
            player.sendMessage(Component.text(team.getName(), team.textColor(), TextDecoration.BOLD)
                    .append(Component.text(":", NamedTextColor.WHITE).decoration(TextDecoration.BOLD, false)));
            for (ArenaInfo.TeamSetting setting : ArenaInfo.teamSettings(team)) {
                Component where = !setting.set() ? Component.empty()
                        : setting.area() ? ArenaInfo.loc(player, setting.pos1()).append(Component.text(" → ")).append(ArenaInfo.loc(player, setting.pos2()))
                        : ArenaInfo.loc(player, setting.pos1());
                player.sendMessage(Component.text("  ").append(ArenaInfo.tickText(player, setting.set())).append(Component.text(" "))
                        .append(Component.text(String.format("%-10s", TextOut.plain(setting.labelText(player))))).append(where));
            }
        }

        player.sendMessage(Component.empty());
        player.sendMessage(ArenaInfo.text(player, Msg.INFO_GENERATORS, RenderContext.of(player)
                .with("diamond", ArenaInfo.generatorCount(arena, GeneratorType.DIAMOND))
                .with("emerald", ArenaInfo.generatorCount(arena, GeneratorType.EMERALD))));

        if (isAdvanced) {
            player.sendMessage(Component.empty());
            player.sendMessage(text(player, Msg.INFO_ADVANCED).colorIfAbsent(NamedTextColor.AQUA));

            player.sendMessage(Component.text("  ").append(text(player, Msg.INFO_GAMERULES).colorIfAbsent(NamedTextColor.GREEN))
                    .append(Component.text(":", NamedTextColor.GREEN)));
            ArenaInfo.gamerules(arena.getGamerules()).forEach((name, value) ->
                    player.sendMessage(Component.text("    ").append(ArenaInfo.ruleLabel(player, name)).append(Component.text(": "))
                            .append(ArenaInfo.bool(player, value))));

            player.sendMessage(Component.text("  ").append(field(player, Msg.INFO_RESOURCE_PACK, ArenaInfo.value(player, arena.getResourcePackUrl()))));
            player.sendMessage(Component.text("  ").append(field(player, Msg.INFO_SHOP_GUI, ArenaInfo.value(player, arena.getShopGuiId()))));
            player.sendMessage(Component.text("  ").append(field(player, Msg.INFO_UPGRADE_GUI, ArenaInfo.value(player, arena.getUpgradeGuiId()))));

            GeneratorLeveling leveling = arena.getGeneratorsLeveling();
            player.sendMessage(Component.text("  ").append(field(player, Msg.INFO_GENERATOR_LEVELING,
                    ArenaInfo.value(player, leveling != null ? leveling.getId() : null))));
        }

        player.sendMessage(Component.empty());
        player.sendMessage(ArenaInfo.text(player, arena.canBeEnabled() ? Msg.INFO_READY : Msg.INFO_NOT_READY,
                RenderContext.of(player).withText("arena", arena.getArenaName())));

        player.sendMessage(line);
    }

    private static Component text(Player player, MessageKey key) {
        return ArenaInfo.text(player, key);
    }

    private static Component field(Player player, MessageKey key, Component value) {
        return text(player, key).colorIfAbsent(NamedTextColor.GREEN).append(Component.text(": ", NamedTextColor.GREEN)).append(value);
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        if (args.length == 2) {
            return List.of("gui");
        }
        return null;
    }
}
