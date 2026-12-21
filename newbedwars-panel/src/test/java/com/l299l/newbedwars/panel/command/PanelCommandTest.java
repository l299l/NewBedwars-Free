package com.l299l.newbedwars.panel.command;

import com.l299l.newbedwars.panel.NewBedwarsPanel;
import com.l299l.newbedwars.panel.PanelMessages;
import com.l299l.newbedwars.panel.network.PeerPins;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.BlockCommandSender;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;

import java.nio.file.Files;
import java.nio.file.Path;
import org.mockito.ArgumentMatchers;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PanelCommandTest {
    @TempDir
    Path dir;

    private NewBedwarsPanel plugin;
    private PeerPins pins;
    private UserCommands users;
    private PanelCommand command;

    @BeforeEach
    void setUp() {
        plugin = mock(NewBedwarsPanel.class);
        when(plugin.getDataFolder()).thenReturn(dir.toFile());
        PanelMessages messages = mock(PanelMessages.class, invocation ->
                invocation.getMethod().getName().equals("get") ? invocation.getArgument(1) : "en");
        pins = mock(PeerPins.class);
        users = mock(UserCommands.class);
        when(plugin.messages()).thenReturn(messages);
        when(plugin.peerPins()).thenReturn(pins);
        when(plugin.userCommands()).thenReturn(users);
        command = new PanelCommand(plugin);
    }

    private <T extends CommandSender> T allowed(Class<T> type) {
        T sender = mock(type);
        when(sender.hasPermission(PanelCommand.PERMISSION)).thenReturn(true);
        return sender;
    }

    @Test
    void forgetNeedsOpForPlayers() {
        Player player = allowed(Player.class);
        when(player.isOp()).thenReturn(false);
        command.onCommand(player, null, "nbwpanel", new String[]{"network", "forget", "game1"});
        verify(pins, never()).remove(anyString());
        verify(player).sendMessage(ArgumentMatchers.<Component>argThat(c -> PlainTextComponentSerializer.plainText().serialize(c).contains("UserNeedsOp")));
    }

    @Test
    void forgetWorksForOpsAndConsole() {
        Player op = allowed(Player.class);
        when(op.isOp()).thenReturn(true);
        command.onCommand(op, null, "nbwpanel", new String[]{"network", "forget", "game1"});
        command.onCommand(allowed(ConsoleCommandSender.class), null, "nbwpanel", new String[]{"network", "forget", "game2"});
        verify(pins).remove("game1");
        verify(pins).remove("game2");
    }

    @Test
    void commandBlocksCanNotChangeAccountsOrPins() {
        BlockCommandSender block = allowed(BlockCommandSender.class);
        command.onCommand(block, null, "nbwpanel", new String[]{"network", "forget", "game1"});
        command.onCommand(block, null, "nbwpanel", new String[]{"user", "delete", "bob"});
        command.onCommand(block, null, "nbwpanel", new String[]{"user", "reset", "bob"});
        verify(pins, never()).remove(anyString());
        verify(users, never()).delete(anyString(), anyString());
        verify(users, never()).reset(anyString(), anyString());
    }

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    @Test
    void consoleGetsTheSecretInAFileNotInTheLog() throws Exception {
        ConsoleCommandSender console = allowed(ConsoleCommandSender.class);
        command.onCommand(console, null, "nbwpanel", new String[]{"network", "secret"});
        Path file = dir.resolve(PanelCommand.SECRET_FILE);
        String secret = Files.readString(file).trim();
        assertTrue(secret.length() >= 32);
        ArgumentCaptor<Component> sent = ArgumentCaptor.forClass(Component.class);
        verify(console, atLeastOnce()).sendMessage(sent.capture());
        for (Component c : sent.getAllValues()) assertFalse(plain(c).contains(secret));
        assertTrue(sent.getAllValues().stream().anyMatch(c -> plain(c).contains("NetworkSecretFile")));
    }

    @Test
    void playersGetTheSecretInChat() {
        Player player = allowed(Player.class);
        command.onCommand(player, null, "nbwpanel", new String[]{"network", "secret"});
        verify(player, atLeastOnce()).sendMessage(ArgumentMatchers.<Component>argThat(c -> plain(c).endsWith("NetworkSecret") || plain(c).contains("NetworkSecret") && !plain(c).contains("NetworkSecretFile")));
        assertFalse(Files.exists(dir.resolve(PanelCommand.SECRET_FILE)));
    }
}
