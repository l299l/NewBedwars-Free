package com.l299l.newbedwars.commands;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.game.ArenaCommandMode;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.config.properties.Properties;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class ArenaCommandFilterTest {

    private NewBedwars plugin;
    private IArena arena;
    private ArrayList<Player> spectators;
    private ArrayList<UUID> setup;
    private Player player;
    private Player outside;
    private CommandMap commandMap;
    private MockedStatic<Bukkit> bukkit;
    private ArenaCommandMode savedMode;
    private List<String> savedCommands;

    @BeforeEach
    void setUp() {
        savedMode = Properties.ArenaCommandsMode;
        savedCommands = Properties.ArenaCommands;
        plugin = mock(NewBedwars.class);
        NewBedwars.plugin = plugin;
        World world = mock(World.class);
        arena = mock(IArena.class);
        spectators = new ArrayList<>();
        setup = new ArrayList<>();
        when(arena.status()).thenReturn(GameStatus.playing);
        when(arena.getSpectators()).thenReturn(spectators);
        when(arena.getPlayersOnSetup()).thenReturn(setup);
        ArenaRegistry.bindWorld(world, arena);
        player = mock(Player.class);
        when(player.getWorld()).thenReturn(world);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(arena.isPlayerInArena(player)).thenReturn(true);
        outside = mock(Player.class);
        when(outside.getWorld()).thenReturn(mock(World.class));
        commandMap = mock(CommandMap.class);
        bukkit = mockStatic(Bukkit.class);
        bukkit.when(Bukkit::getCommandMap).thenReturn(commandMap);
        Properties.ArenaCommandsMode = ArenaCommandMode.BLACKLIST;
        Properties.ArenaCommands = new ArrayList<>(List.of("spawn", "home"));
    }

    @AfterEach
    void tearDown() {
        bukkit.close();
        ArenaRegistry.clear();
        NewBedwars.plugin = null;
        Properties.ArenaCommandsMode = savedMode;
        Properties.ArenaCommands = savedCommands;
    }

    private Command command(String name, String... aliases) {
        Command command = mock(Command.class);
        when(command.getName()).thenReturn(name);
        when(command.getAliases()).thenReturn(List.of(aliases));
        when(commandMap.getCommand(name)).thenReturn(command);
        for (String alias : aliases) when(commandMap.getCommand(alias)).thenReturn(command);
        return command;
    }

    @Test
    void offAllowsEverything() {
        Properties.ArenaCommandsMode = ArenaCommandMode.OFF;
        assertFalse(ArenaCommandFilter.isBlocked(player, "/spawn"));
    }

    @Test
    void blacklistBlocksListedOnly() {
        assertTrue(ArenaCommandFilter.isBlocked(player, "/spawn"));
        assertTrue(ArenaCommandFilter.isBlocked(player, "/HOME now"));
        assertFalse(ArenaCommandFilter.isBlocked(player, "/kit"));
    }

    @Test
    void whitelistBlocksUnlistedOnly() {
        Properties.ArenaCommandsMode = ArenaCommandMode.WHITELIST;
        assertFalse(ArenaCommandFilter.isBlocked(player, "/spawn"));
        assertTrue(ArenaCommandFilter.isBlocked(player, "/kit"));
    }

    @Test
    void namespacedAndAliasFormsAreMatched() {
        command("warp", "spawn");
        assertTrue(ArenaCommandFilter.isBlocked(player, "/essentials:spawn"));
        Properties.ArenaCommands = new ArrayList<>(List.of("spawn"));
        assertTrue(ArenaCommandFilter.isBlocked(player, "/warp"));
        assertFalse(ArenaCommandFilter.isBlocked(player, "/kit"));
    }

    @Test
    void ownCommandsAreAlwaysAllowed() {
        PluginCommand own = mock(PluginCommand.class);
        when(own.getPlugin()).thenReturn(plugin);
        when(own.getName()).thenReturn("bw");
        when(own.getAliases()).thenReturn(List.of());
        when(commandMap.getCommand("bw")).thenReturn(own);
        when(commandMap.getCommand("newbedwars:bw")).thenReturn(own);
        Properties.ArenaCommandsMode = ArenaCommandMode.WHITELIST;
        Properties.ArenaCommands = new ArrayList<>();
        assertFalse(ArenaCommandFilter.isBlocked(player, "/bw leave"));
        assertFalse(ArenaCommandFilter.isBlocked(player, "/newbedwars:bw leave"));
    }

    @Test
    void adminAndBypassAreExempt() {
        when(player.hasPermission("newbedwars.bw.admin")).thenReturn(true);
        assertFalse(ArenaCommandFilter.isBlocked(player, "/spawn"));
        when(player.hasPermission("newbedwars.bw.admin")).thenReturn(false);
        when(player.hasPermission("newbedwars.commands.bypass")).thenReturn(true);
        assertFalse(ArenaCommandFilter.isBlocked(player, "/spawn"));
    }

    @Test
    void setupAndOutsidePlayersAreUnaffected() {
        setup.add(player.getUniqueId());
        assertFalse(ArenaCommandFilter.isBlocked(player, "/spawn"));
        assertFalse(ArenaCommandFilter.isBlocked(outside, "/spawn"));
    }

    @Test
    void spectatorsAndEveryRunningStatusAreCovered() {
        World world = player.getWorld();
        UUID id = UUID.randomUUID();
        Player spectator = mock(Player.class);
        when(spectator.getWorld()).thenReturn(world);
        when(spectator.getUniqueId()).thenReturn(id);
        spectators.add(spectator);
        for (GameStatus status : new GameStatus[]{GameStatus.waiting, GameStatus.starting, GameStatus.playing, GameStatus.ending}) {
            when(arena.status()).thenReturn(status);
            assertTrue(ArenaCommandFilter.isBlocked(spectator, "/spawn"), status.name());
            assertTrue(ArenaCommandFilter.isBlocked(player, "/spawn"), status.name());
        }
        when(arena.status()).thenReturn(GameStatus.restarting);
        assertFalse(ArenaCommandFilter.isBlocked(player, "/spawn"));
    }

    @Test
    void unknownCommandsAreMatchedByLabel() {
        when(commandMap.getCommand(anyString())).thenReturn(null);
        assertTrue(ArenaCommandFilter.isBlocked(player, "/spawn"));
    }

    @Test
    void foreignNamespacedCommandIsNotTreatedAsOwn() {
        PluginCommand own = mock(PluginCommand.class);
        when(own.getPlugin()).thenReturn(plugin);
        when(own.getName()).thenReturn("party");
        when(own.getAliases()).thenReturn(List.of());
        PluginCommand foreign = mock(PluginCommand.class);
        when(foreign.getPlugin()).thenReturn(mock(NewBedwars.class));
        when(foreign.getName()).thenReturn("party");
        when(foreign.getAliases()).thenReturn(List.of());
        when(commandMap.getCommand("party")).thenReturn(own);
        when(commandMap.getCommand("otherplugin:party")).thenReturn(foreign);
        Properties.ArenaCommandsMode = ArenaCommandMode.WHITELIST;
        Properties.ArenaCommands = new ArrayList<>();
        assertFalse(ArenaCommandFilter.isBlocked(player, "/party"));
        assertTrue(ArenaCommandFilter.isBlocked(player, "/otherplugin:party"));
    }

    @Test
    void sameResolvedCommandAsListedNameIsMatched() {
        Command msg = command("msg");
        when(commandMap.getCommand("w")).thenReturn(msg);
        Properties.ArenaCommands = new ArrayList<>(List.of("msg"));
        assertTrue(ArenaCommandFilter.isBlocked(player, "/w hi"));
        assertFalse(ArenaCommandFilter.isBlocked(player, "/kit"));
    }

    @Test
    void leadingWhitespaceAndNullLineAreHandled() {
        assertTrue(ArenaCommandFilter.isBlocked(player, "  /spawn"));
        assertTrue(ArenaCommandFilter.isBlocked(player, " spawn"));
        assertFalse(ArenaCommandFilter.isBlocked(player, null));
    }

    private abstract static class NodeCommand extends Command {
        CommandNode<Object> node;

        NodeCommand() {
            super("node");
        }
    }

    private void redirecting(String label, String target) {
        NodeCommand command = mock(NodeCommand.class);
        CommandNode<Object> redirect = LiteralArgumentBuilder.literal(target).build();
        command.node = LiteralArgumentBuilder.literal(label).redirect(redirect).build();
        when(command.getName()).thenReturn(label);
        when(command.getAliases()).thenReturn(List.of());
        when(commandMap.getCommand(label)).thenReturn(command);
        when(commandMap.getCommand("minecraft:" + label)).thenReturn(command);
    }

    @Test
    void vanillaAliasesFollowTheBlacklist() {
        Properties.ArenaCommands = new ArrayList<>(List.of("msg", "teleport"));
        for (String line : List.of("/msg a hi", "/tell a hi", "/w a hi", "/minecraft:tell a hi", "/minecraft:w a", "/tp a")) {
            assertTrue(ArenaCommandFilter.isBlocked(player, line), line);
        }
        assertFalse(ArenaCommandFilter.isBlocked(player, "/xp add"));
        Properties.ArenaCommands = new ArrayList<>(List.of("tell"));
        assertTrue(ArenaCommandFilter.isBlocked(player, "/minecraft:msg a"));
        assertTrue(ArenaCommandFilter.isBlocked(player, "/w a"));
    }

    @Test
    void vanillaAliasesFollowTheWhitelist() {
        Properties.ArenaCommandsMode = ArenaCommandMode.WHITELIST;
        Properties.ArenaCommands = new ArrayList<>(List.of("msg", "experience"));
        for (String line : List.of("/tell a", "/w a", "/minecraft:tell a", "/xp add")) {
            assertFalse(ArenaCommandFilter.isBlocked(player, line), line);
        }
        assertTrue(ArenaCommandFilter.isBlocked(player, "/tm hi"));
    }

    @Test
    void brigadierRedirectsAreResolved() {
        redirecting("whisper", "msg");
        Properties.ArenaCommands = new ArrayList<>(List.of("msg"));
        assertTrue(ArenaCommandFilter.isBlocked(player, "/whisper a"));
        assertTrue(ArenaCommandFilter.isBlocked(player, "/minecraft:whisper a"));
        Properties.ArenaCommandsMode = ArenaCommandMode.WHITELIST;
        assertFalse(ArenaCommandFilter.isBlocked(player, "/whisper a"));
    }

    @Test
    void pluginCommandsDoNotJoinVanillaAliasGroups() {
        PluginCommand own = mock(PluginCommand.class);
        when(own.getName()).thenReturn("w");
        when(own.getAliases()).thenReturn(List.of());
        when(commandMap.getCommand("w")).thenReturn(own);
        Properties.ArenaCommands = new ArrayList<>(List.of("msg"));
        assertFalse(ArenaCommandFilter.isBlocked(player, "/w"));
    }
}
