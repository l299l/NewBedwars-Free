package com.l299l.newbedwars.events.lifecycle;

import com.l299l.newbedwars.api.events.ChatFormatEvent;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.events.ArenaChatEvent;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.gamerules.Gamerules;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.arena.team.TeamSelectorManager;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.placeholder.PapiText;
import com.l299l.newbedwars.placeholder.registry.RegistryDefaults;
import com.l299l.newbedwars.text.ChatTags;
import com.l299l.newbedwars.text.TextOut;
import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.chat.SignedMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.plugin.PluginManager;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.concurrent.TimeoutException;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

class ChatEventTest {
    private NewBedwars plugin;
    private Messages messages;
    private Player sender;
    private World world;
    private IArena arena;
    private Gamerules rules;
    private PluginManager pluginManager;

    @BeforeEach
    void setUp() {
        RegistryDefaults.install();
        plugin = mock(NewBedwars.class);
        NewBedwars.plugin = plugin;
        messages = mock(Messages.class);
        when(plugin.getMessages()).thenReturn(messages);
        sender = mock(Player.class);
        world = mock(World.class);
        when(sender.getWorld()).thenReturn(world);
        when(sender.getName()).thenReturn("Steve");
        arena = mock(IArena.class);
        rules = mock(Gamerules.class);
        rules.AllowGlobalChat = true;
        rules.AllowTeamChat = true;
        rules.TeamChatByDefault = false;
        when(arena.getGamerules()).thenReturn(rules);
        when(arena.status()).thenReturn(GameStatus.playing);
        when(arena.coloredName(sender)).thenReturn(Component.text("Name"));
        when(arena.getPlayers()).thenReturn(Set.of());
        when(arena.getSpectators()).thenReturn(new ArrayList<>());
        ArenaRegistry.bindWorld(world, arena);
        pluginManager = mock(PluginManager.class);
        Properties.ArenaChatEnabled = true;
        Properties.LobbyChatEnabled = false;
        Properties.ChatAllowedTags = new ArrayList<>(ChatTags.DEFAULT_NAMES);
    }

    @AfterEach
    void tearDown() {
        ArenaRegistry.clear();
        NewBedwars.plugin = null;
        PapiText.disable();
        Properties.LobbyChatEnabled = false;
    }

    private void format(String key, String value) {
        when(messages.rawText(any(), isNull(), eq(key))).thenReturn(value);
    }

    private Player reader(String name) {
        Player p = mock(Player.class);
        when(p.getName()).thenReturn(name);
        when(p.getWorld()).thenReturn(world);
        return p;
    }

    private AsyncChatEvent event(Player from, String text, Set<Audience> viewers) {
        return new AsyncChatEvent(true, from, viewers, ChatRenderer.defaultRenderer(), Component.text(text),
                Component.text(text), mock(SignedMessage.class));
    }

    private void fire(AsyncChatEvent event, boolean primary) {
        BukkitScheduler scheduler = mock(BukkitScheduler.class);
        try {
            when(scheduler.callSyncMethod(eq(plugin), any(Callable.class))).thenAnswer(inv -> {
                Callable<?> task = inv.getArgument(1);
                return CompletableFuture.completedFuture(task.call());
            });
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::isPrimaryThread).thenReturn(primary);
            bukkit.when(Bukkit::getPluginManager).thenReturn(pluginManager);
            bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
            new ChatEvent(plugin).onChat(event);
        }
    }

    private static String line(AsyncChatEvent event, Player from, Audience viewer) {
        return TextOut.plain(event.renderer().render(from, Component.text(from.getName()), event.message(), viewer));
    }

    private static boolean hasInteraction(Component c) {
        if (c.clickEvent() != null || c.hoverEvent() != null || c.insertion() != null) return true;
        for (Component child : c.children()) if (hasInteraction(child)) return true;
        return false;
    }

    private static NamedTextColor colorOf(Component c, String text) {
        if (c instanceof TextComponent t && t.content().contains(text)
                && c.color() instanceof NamedTextColor n) return n;
        for (Component child : c.children()) {
            NamedTextColor found = colorOf(child, text);
            if (found != null) return found;
        }
        return null;
    }

    @Test
    void cancelledEventIsIgnored() {
        AsyncChatEvent event = event(sender, "hi", new HashSet<>());
        event.setCancelled(true);
        fire(event, true);
        verifyNoInteractions(messages);
        verify(arena, never()).getGamerules();
        assertTrue(event.isCancelled());
    }

    @Test
    void arenaChatReachesArenaPlayersAndSpectatorsOnlyAndNothingIsCancelled() {
        Player member = reader("Alex");
        Player spectator = reader("Spec");
        Player lobbyPlayer = mock(Player.class);
        when(arena.getPlayers()).thenReturn(Set.of());
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(spectator, member)));
        format("ArenaChatFormat", "[A] /player/: /message/");
        AsyncChatEvent event = event(sender, "hi", new HashSet<>(Set.of(lobbyPlayer, spectator)));
        fire(event, true);
        assertFalse(event.isCancelled());
        assertEquals(Set.of(spectator, member), event.viewers());
        assertEquals("[A] Name: hi", line(event, sender, spectator));
    }

    @Test
    void asyncChatIsPlannedOnTheMainThreadWithoutCancellingOrResending() {
        Player spectator = reader("Spec");
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(spectator)));
        format("ArenaChatFormat", "A:/message/");
        AsyncChatEvent event = event(sender, "hi", new HashSet<>());
        fire(event, false);
        assertFalse(event.isCancelled());
        assertEquals("A:hi", line(event, sender, spectator));
    }

    @Test
    void lobbyChatHidesArenaPlayersAndLeavesTheFormatAloneByDefault() {
        Player lobbySender = mock(Player.class);
        World lobby = mock(World.class);
        when(lobbySender.getWorld()).thenReturn(lobby);
        Player lobbyPlayer = mock(Player.class);
        when(lobbyPlayer.getWorld()).thenReturn(lobby);
        Player inArena = mock(Player.class);
        when(inArena.getWorld()).thenReturn(world);
        AsyncChatEvent event = event(lobbySender, "hi", new HashSet<>(Set.of(lobbyPlayer, inArena)));
        fire(event, false);
        assertFalse(event.isCancelled());
        assertEquals(Set.of(lobbyPlayer), event.viewers());
        assertEquals(Component.translatable("chat.type.text", Component.text("n"), event.message()),
                event.renderer().render(lobbySender, Component.text("n"), event.message(), lobbyPlayer));
        verifyNoInteractions(messages);
    }

    @Test
    void lobbyChatFormatIsUsedOnlyWhenEnabled() {
        Player lobbySender = mock(Player.class);
        World lobby = mock(World.class);
        when(lobbySender.getWorld()).thenReturn(lobby);
        when(lobbySender.getName()).thenReturn("Steve");
        Player lobbyPlayer = mock(Player.class);
        when(lobbyPlayer.getWorld()).thenReturn(lobby);
        Player inArena = mock(Player.class);
        when(inArena.getWorld()).thenReturn(world);
        format("LobbyChatFormat", "(L) /player/: /message/");
        Properties.LobbyChatEnabled = true;
        AsyncChatEvent event = event(lobbySender, "yo", new HashSet<>(Set.of(lobbyPlayer, inArena)));
        fire(event, true);
        assertEquals(Set.of(lobbyPlayer), event.viewers());
        assertEquals("(L) Steve: yo", line(event, lobbySender, lobbyPlayer));
    }

    @Test
    void formatIsRenderedInTheLanguageOfEachReader() {
        Player english = reader("Eng");
        Player polish = reader("Pol");
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(english, polish)));
        when(messages.rawText(eq(english), isNull(), eq(Msg.ARENA_CHAT_FORMAT.name()))).thenReturn("EN /player/ /message/");
        when(messages.rawText(eq(polish), isNull(), eq(Msg.ARENA_CHAT_FORMAT.name()))).thenReturn("PL /player/ /message/");
        AsyncChatEvent event = event(sender, "hi", new HashSet<>());
        fire(event, true);
        assertEquals("EN Name hi", line(event, sender, english));
        assertEquals("PL Name hi", line(event, sender, polish));
    }

    @Test
    void viewerPlaceholdersAboutTheSenderAndTheReaderStaySeparate() {
        Player reader = reader("Reader");
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(reader)));
        PapiText.use((p, text) -> text.replace("%player_name%", p.getName()));
        format("ArenaChatFormat", "%player_name% sees %viewer:player_name%: /message/");
        AsyncChatEvent event = event(sender, "hi", new HashSet<>());
        fire(event, true);
        assertEquals("Steve sees Reader: hi", line(event, sender, reader));
    }

    @Test
    void spectatorFormatIsUsedForSpectatorsInARunningArenaAndFallsBackWhenEmpty() {
        Player reader = reader("Reader");
        ArrayList<Player> spectators = new ArrayList<>(List.of(reader, sender));
        when(arena.getSpectators()).thenReturn(spectators);
        format("ArenaChatFormat", "A:/message/");
        format("SpectatorChatFormat", "S:/message/");
        AsyncChatEvent event = event(sender, "hi", new HashSet<>());
        fire(event, true);
        assertEquals("S:hi", line(event, sender, reader));

        format("SpectatorChatFormat", "");
        AsyncChatEvent second = event(sender, "hi", new HashSet<>());
        fire(second, true);
        assertEquals("A:hi", line(second, sender, reader));
    }

    @Test
    void spectatorFormatIsNotUsedWhileWaiting() {
        Player reader = reader("Reader");
        when(arena.status()).thenReturn(GameStatus.waiting);
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(reader, sender)));
        format("ArenaChatFormat", "A:/message/");
        format("SpectatorChatFormat", "S:/message/");
        format("WaitingChatFormat", "W:/message/");
        AsyncChatEvent event = event(sender, "hi", new HashSet<>());
        fire(event, true);
        assertEquals("W:hi", line(event, sender, reader));
    }

    @Test
    void bodyWithoutPermissionIsPlainTextNothingParsedNothingStripped() {
        Player reader = reader("Reader");
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(reader)));
        format("ArenaChatFormat", "/message/");
        when(sender.hasPermission("newbedwars.chat.color")).thenReturn(false);
        String body = "&cred <red>x</red> <click:run_command:/op> %player_name% &#ff0000y";
        AsyncChatEvent event = event(sender, body, new HashSet<>());
        PapiText.use((p, text) -> text.replace("%player_name%", "HACKED"));
        fire(event, true);
        Component rendered = event.renderer().render(sender, Component.text("n"), event.message(), reader);
        assertEquals(body, TextOut.plain(rendered));
        assertFalse(hasInteraction(rendered));
        assertNull(colorOf(rendered, "red"));
    }

    @Test
    void bodyWithPermissionAllowsColorsButNeverInteraction() {
        Player reader = reader("Reader");
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(reader)));
        format("ArenaChatFormat", "/message/");
        when(sender.hasPermission("newbedwars.chat.color")).thenReturn(true);
        String body = "&ahello <red>world</red> <click:run_command:/op>x</click> <hover:show_text:'a'>h</hover> "
                + "<insertion:abc>i</insertion> <selector:@a>s</selector> <nbt:block:0 0 0:Items>n</nbt> <key:key.jump>k</key> "
                + "<lang:chat.type.text>t</lang> %player_name%";
        PapiText.use((p, text) -> text.replace("%player_name%", "HACKED"));
        AsyncChatEvent event = event(sender, body, new HashSet<>());
        fire(event, true);
        Component rendered = event.renderer().render(sender, Component.text("n"), event.message(), reader);
        assertEquals(NamedTextColor.GREEN, colorOf(rendered, "hello"));
        assertEquals(NamedTextColor.RED, colorOf(rendered, "world"));
        assertFalse(hasInteraction(rendered));
        String plain = TextOut.plain(rendered);
        assertTrue(plain.contains("<click:run_command:/op>x</click>"));
        assertTrue(plain.contains("%player_name%"));
        assertFalse(plain.contains("HACKED"));
    }

    @Test
    void allowedTagsComeFromTheConfig() {
        Player reader = reader("Reader");
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(reader)));
        format("ArenaChatFormat", "/message/");
        when(sender.hasPermission("newbedwars.chat.color")).thenReturn(true);
        Properties.ChatAllowedTags = new ArrayList<>(List.of("bold"));
        AsyncChatEvent event = event(sender, "<red>a</red> <bold>b</bold>", new HashSet<>());
        fire(event, true);
        Component rendered = event.renderer().render(sender, Component.text("n"), event.message(), reader);
        assertEquals("<red>a</red> b", TextOut.plain(rendered));
    }

    @Test
    void formatsMayCarryHoverAndClickButTheBodyCannot() {
        Player reader = reader("Reader");
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(reader)));
        format("ArenaChatFormat", "<hover:show_text:'tip'><click:suggest_command:'/msg Steve '>/player/</click></hover>: /message/");
        AsyncChatEvent event = event(sender, "hi", new HashSet<>());
        fire(event, true);
        Component rendered = event.renderer().render(sender, Component.text("n"), event.message(), reader);
        assertTrue(hasInteraction(rendered));
        assertEquals("Name: hi", TextOut.plain(rendered));
    }

    @Test
    void chatFormatEventIsFiredPerReaderAndCanChangeTheLine() {
        Player reader = reader("Reader");
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(reader)));
        format("ArenaChatFormat", "/message/");
        Mockito.doAnswer(inv -> {
            if (inv.getArgument(0) instanceof ChatFormatEvent e) e.setFormat(Component.text("custom"));
            return null;
        }).when(pluginManager).callEvent(ArgumentMatchers.any(ChatFormatEvent.class));
        AsyncChatEvent event = event(sender, "hi", new HashSet<>());
        fire(event, true);
        ArgumentCaptor<Event> fired = ArgumentCaptor.forClass(Event.class);
        verify(pluginManager, Mockito.atLeastOnce()).callEvent(fired.capture());
        long formats = fired.getAllValues().stream().filter(ChatFormatEvent.class::isInstance).count();
        assertEquals(event.viewers().size(), formats);
        assertEquals("custom", TextOut.plain(event.renderer().render(sender, Component.text("n"), event.message(), reader)));
    }

    @Test
    void cancellingTheChatFormatEventHidesTheMessageFromThatReader() {
        Player reader = reader("Reader");
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(reader)));
        format("ArenaChatFormat", "/message/");
        Mockito.doAnswer(inv -> {
            if (inv.getArgument(0) instanceof ChatFormatEvent e && reader.equals(e.getReader())) e.setCancelled(true);
            return null;
        }).when(pluginManager).callEvent(ArgumentMatchers.any(ChatFormatEvent.class));
        AsyncChatEvent event = event(sender, "hi", new HashSet<>());
        fire(event, true);
        assertFalse(event.viewers().contains(reader));
    }

    @Test
    void arenaChatEventCarriesThePlainMessage() {
        Player reader = reader("Reader");
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(reader)));
        format("ArenaChatFormat", "/message/");
        AsyncChatEvent event = event(sender, "&cloud", new HashSet<>());
        fire(event, true);
        ArgumentCaptor<Event> fired = ArgumentCaptor.forClass(Event.class);
        verify(pluginManager, Mockito.atLeastOnce()).callEvent(fired.capture());
        ArenaChatEvent chat = fired.getAllValues().stream().filter(ArenaChatEvent.class::isInstance)
                .map(ArenaChatEvent.class::cast).findFirst().orElseThrow();
        assertEquals("loud", chat.getMessage());
        assertEquals("&cloud", TextOut.plain(chat.getMessageComponent()));
        assertFalse(chat.isTeamChat());
        assertSame(sender, chat.getPlayer());
    }

    @Test
    void disabledArenaChatCancelsAndTellsTheSender() {
        Properties.ArenaChatEnabled = false;
        AsyncChatEvent event = event(sender, "hi", new HashSet<>());
        fire(event, true);
        assertTrue(event.isCancelled());
        verify(messages).send(sender, Msg.ARENA_CHAT_DISABLED);
    }

    @Test
    void globalChatOffCancelsAndTellsTheSender() {
        rules.AllowGlobalChat = false;
        AsyncChatEvent event = event(sender, "hi", new HashSet<>());
        fire(event, true);
        assertTrue(event.isCancelled());
        verify(messages).send(sender, Msg.ARENA_CHAT_DISABLED);
    }

    private Team teamChat(String text, boolean teamByDefault, Player teammate, Player other) {
        rules.TeamChatByDefault = teamByDefault;
        Team team = mock(Team.class);
        when(team.coloredName(any())).thenAnswer(i -> Component.text((String) i.getArgument(0)));
        when(team.coloredName()).thenReturn(Component.text("Red"));
        when(team.getDisplayName()).thenReturn("Red");
        when(team.getPlayers()).thenReturn(new ArrayList<>(List.of(sender, teammate)));
        when(arena.getTeam(sender)).thenReturn(team);
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(other)));
        format("ArenaChatFormat", "G:/message/");
        format("TeamChatFormat", "T:/message/");
        AsyncChatEvent event = event(sender, text, new HashSet<>());
        fire(event, true);
        lastEvent = event;
        return team;
    }

    private GamePlayer choose(Boolean teamChat) {
        UUID id = UUID.randomUUID();
        when(sender.getUniqueId()).thenReturn(id);
        GamePlayer gamePlayer = mock(GamePlayer.class);
        when(gamePlayer.getTeamChat()).thenReturn(teamChat);
        when(arena.getPlayer(id)).thenReturn(gamePlayer);
        return gamePlayer;
    }

    @Test
    void cancellingTheArenaChatEventDropsTheMessageWithoutTellingTheSender() {
        doAnswer(inv -> {
            if (inv.getArgument(0) instanceof ArenaChatEvent chat) chat.setCancelled(true);
            return null;
        }).when(pluginManager).callEvent(any());
        Player teammate = reader("Mate");
        Player other = reader("Other");
        teamChat("hi", true, teammate, other);
        assertTrue(lastEvent.isCancelled());
        assertEquals(List.of(), sent(teammate));
        assertEquals(List.of(), sent(sender));
        assertEquals(List.of(), sent(other));
        verify(messages, never()).send(eq(sender), any(MessageKey.class));
        ArgumentCaptor<Event> fired = ArgumentCaptor.forClass(Event.class);
        verify(pluginManager, atLeastOnce()).callEvent(fired.capture());
        assertEquals(0, fired.getAllValues().stream().filter(ChatFormatEvent.class::isInstance).count());
    }

    @Test
    void cancellingAnArenaChatMessageKeepsItFromTheViewers() {
        doAnswer(inv -> {
            if (inv.getArgument(0) instanceof ArenaChatEvent chat) chat.setCancelled(true);
            return null;
        }).when(pluginManager).callEvent(any());
        Player other = reader("Other");
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(other)));
        format("ArenaChatFormat", "G:/message/");
        AsyncChatEvent event = event(sender, "hi", new HashSet<>());
        fire(event, true);
        assertTrue(event.isCancelled());
    }

    @Test
    void aPlayersTeamChatToggleRoutesMessagesWithoutBang() {
        choose(true);
        Player teammate = reader("Mate");
        Player other = reader("Other");
        teamChat("hi", false, teammate, other);
        assertTrue(lastEvent.isCancelled());
        assertEquals(List.of("T:hi"), sent(teammate));
        assertEquals(List.of(), sent(other));
    }

    @Test
    void aPlayersToggleOffSendsMessagesToEveryoneEvenWhenTheGameruleIsTeamByDefault() {
        choose(false);
        Player teammate = reader("Mate");
        Player other = reader("Other");
        teamChat("hi", true, teammate, other);
        assertFalse(lastEvent.isCancelled());
        assertEquals(Set.of(other), lastEvent.viewers());
    }

    @Test
    void withoutAToggleTheGameruleDecides() {
        choose(null);
        Player teammate = reader("Mate");
        Player other = reader("Other");
        teamChat("hi", true, teammate, other);
        assertTrue(lastEvent.isCancelled());
    }

    private AsyncChatEvent lastEvent;

    private static List<String> sent(Player to) {
        ArgumentCaptor<Component> captor = ArgumentCaptor.forClass(Component.class);
        verify(to, atLeast(0)).sendMessage(captor.capture());
        return captor.getAllValues().stream().map(TextOut::plain).toList();
    }

    @Test
    void teamChatIsCancelledAndSentDirectlyToTheTeamOnly() {
        Player teammate = reader("Mate");
        Player other = reader("Other");
        teamChat("hi", true, teammate, other);
        assertTrue(lastEvent.isCancelled());
        assertEquals(List.of("T:hi"), sent(teammate));
        assertEquals(List.of("T:hi"), sent(sender));
        assertEquals(List.of(), sent(other));
    }

    @Test
    void teamChatStillFiresTheApiEventsOnce() {
        Player teammate = reader("Mate");
        Player other = reader("Other");
        teamChat("hi", true, teammate, other);
        ArgumentCaptor<Event> fired = ArgumentCaptor.forClass(Event.class);
        verify(pluginManager, atLeastOnce()).callEvent(fired.capture());
        assertEquals(1, fired.getAllValues().stream().filter(ArenaChatEvent.class::isInstance).count());
        assertEquals(2, fired.getAllValues().stream().filter(ChatFormatEvent.class::isInstance).count());
        assertTrue(fired.getAllValues().stream().filter(ArenaChatEvent.class::isInstance)
                .map(ArenaChatEvent.class::cast).allMatch(ArenaChatEvent::isTeamChat));
    }

    @Test
    void arenaChatIsNotCancelledEvenWhenTeamChatIsEnabled() {
        Player teammate = reader("Mate");
        Player other = reader("Other");
        teamChat("!hi", true, teammate, other);
        assertFalse(lastEvent.isCancelled());
        assertEquals(List.of(), sent(teammate));
    }

    @Test
    void teamDefaultSendsBangMessagesToEveryone() {
        Player teammate = reader("Mate");
        Player other = reader("Other");
        teamChat("!hi", true, teammate, other);
        assertEquals(Set.of(other), lastEvent.viewers());
        assertEquals("G:hi", line(lastEvent, sender, other));
    }

    @Test
    void globalDefaultStillSendsBangMessagesToTheTeam() {
        Player teammate = reader("Mate");
        Player other = reader("Other");
        teamChat("!hi", false, teammate, other);
        assertTrue(lastEvent.isCancelled());
        assertEquals(List.of("T:hi"), sent(teammate));
    }

    @Test
    void emptyBangMessageIsSwallowed() {
        Player teammate = reader("Mate");
        Player other = reader("Other");
        teamChat("!  ", true, teammate, other);
        assertTrue(lastEvent.isCancelled());
    }

    @Test
    void teamPlaceholderIsTheColoredTeamNameAndEmptyWithoutATeam() {
        Player spectator = reader("Spec");
        Team team = mock(Team.class);
        when(team.coloredName()).thenReturn(Component.text("[Red]"));
        when(team.getDisplayName()).thenReturn("Red");
        when(arena.getTeam(sender)).thenReturn(team);
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(spectator)));
        format("ArenaChatFormat", "/team/ /player/: /message/");
        AsyncChatEvent event = event(sender, "hi", new HashSet<>());
        fire(event, true);
        assertEquals("[Red] Name: hi", line(event, sender, spectator));

        when(arena.getTeam(sender)).thenReturn(null);
        format("ArenaChatFormat", "[/team/]/player/: /message/");
        AsyncChatEvent second = event(sender, "hi", new HashSet<>());
        fire(second, true);
        assertEquals("[]Name: hi", line(second, sender, spectator));
    }

    private void setSelector(TeamSelectorManager value) throws Exception {
        Field f = TeamSelectorManager.class.getDeclaredField("instance");
        f.setAccessible(true);
        f.set(null, value);
    }

    private String pickedLine(GameStatus status, String pick) throws Exception {
        TeamSelectorManager previous = TeamSelectorManager.get();
        TeamSelectorManager selector = mock(TeamSelectorManager.class);
        try {
            setSelector(selector);
            Player spectator = reader("Spec");
            Team red = mock(Team.class);
            when(red.coloredName()).thenReturn(Component.text("[Red]"));
            when(red.coloredName("Steve")).thenReturn(Component.text("RedSteve"));
            Map<String, Team> teams = new LinkedHashMap<>();
            teams.put("red", red);
            when(arena.getTeams()).thenReturn(teams);
            when(arena.status()).thenReturn(status);
            when(arena.getTeam(sender)).thenReturn(null);
            when(selector.enabled(arena)).thenReturn(true);
            when(selector.pickedTeam(sender, arena)).thenReturn(pick);
            when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(spectator)));
            format("ArenaChatFormat", "/team/ /player/: /message/");
            format("WaitingChatFormat", "/team/ /player/: /message/");
            AsyncChatEvent event = event(sender, "hi", new HashSet<>());
            fire(event, true);
            return line(event, sender, spectator);
        } finally {
            setSelector(previous);
        }
    }

    @Test
    void waitingChatUsesThePickedTeamForNameAndTeam() throws Exception {
        assertEquals("[Red] RedSteve: hi", pickedLine(GameStatus.waiting, "red"));
        assertEquals("[Red] RedSteve: hi", pickedLine(GameStatus.starting, "red"));
    }

    @Test
    void waitingChatWithoutPickStaysPlain() throws Exception {
        assertEquals(" Name: hi", pickedLine(GameStatus.waiting, null));
    }

    @Test
    void playingChatIgnoresThePick() throws Exception {
        assertEquals(" Name: hi", pickedLine(GameStatus.playing, "red"));
    }

    @Test
    void senderNameStaysLiteralAndKeepsTheTeamColor() {
        Player spectator = reader("Spec");
        when(arena.coloredName(sender)).thenReturn(Component.text("<red>x", NamedTextColor.RED));
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(spectator)));
        format("ArenaChatFormat", "/player/: /message/");
        AsyncChatEvent event = event(sender, "hi", new HashSet<>());
        fire(event, true);
        Component rendered = event.renderer().render(sender, Component.text("Steve"), event.message(), spectator);
        assertEquals("<red>x: hi", TextOut.plain(rendered));
        assertEquals(NamedTextColor.RED, colorOf(rendered, "<red>x"));
        assertFalse(TextOut.plain(rendered).contains("\u00a7"));
    }

    @Test
    void waitingFormatIsUsedWhileWaitingAndStartingOnlyAndEmptyFallsBack() {
        Player spectator = reader("Spec");
        when(arena.getSpectators()).thenReturn(new ArrayList<>(List.of(spectator)));
        format("ArenaChatFormat", "A:/message/");
        format("WaitingChatFormat", "W:/message/");
        when(arena.status()).thenReturn(GameStatus.waiting);
        AsyncChatEvent waiting = event(sender, "hi", new HashSet<>());
        fire(waiting, true);
        assertEquals("W:hi", line(waiting, sender, spectator));
        when(arena.status()).thenReturn(GameStatus.starting);
        AsyncChatEvent starting = event(sender, "hi", new HashSet<>());
        fire(starting, true);
        assertEquals("W:hi", line(starting, sender, spectator));
        when(arena.status()).thenReturn(GameStatus.playing);
        AsyncChatEvent playing = event(sender, "hi", new HashSet<>());
        fire(playing, true);
        assertEquals("A:hi", line(playing, sender, spectator));
        format("WaitingChatFormat", "");
        when(arena.status()).thenReturn(GameStatus.waiting);
        AsyncChatEvent empty = event(sender, "hi", new HashSet<>());
        fire(empty, true);
        assertEquals("A:hi", line(empty, sender, spectator));
    }

    private record Dropped(Future<?> future, Callable<?>[] task) {
    }

    @SuppressWarnings("unchecked")
    private Dropped fireTimedOut(AsyncChatEvent event) throws Exception {
        BukkitScheduler scheduler = mock(BukkitScheduler.class);
        Future<Object> future = mock(Future.class);
        when(future.get(anyLong(), any())).thenThrow(new TimeoutException());
        Callable<?>[] captured = new Callable<?>[1];
        when(scheduler.callSyncMethod(eq(plugin), any(Callable.class))).thenAnswer(inv -> {
            captured[0] = inv.getArgument(1);
            return future;
        });
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::isPrimaryThread).thenReturn(false);
            bukkit.when(Bukkit::getPluginManager).thenReturn(pluginManager);
            bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
            new ChatEvent(plugin).onChat(event);
        }
        return new Dropped(future, captured);
    }

    @Test
    void timedOutChatIsCancelledTheSenderIsToldAndALateTaskDoesNothing() throws Exception {
        format("ArenaChatFormat", "A:/message/");
        when(plugin.getLogger()).thenReturn(Logger.getLogger("ChatEventTest-timeout"));
        ChatEvent.resetWarnings();
        AsyncChatEvent event = event(sender, "hi", new HashSet<>());
        Dropped dropped = fireTimedOut(event);
        assertTrue(event.isCancelled());
        verify(messages).send(sender, Msg.CHAT_FAILED);
        verify(dropped.future()).cancel(false);
        Object late = dropped.task()[0].call();
        assertTrue(((ChatEvent.Plan) late).cancel());
        verify(pluginManager, never()).callEvent(any());
        verify(arena, never()).getGamerules();
    }

    @Test
    void droppedChatWarningsAreRateLimited() throws Exception {
        List<LogRecord> records = new ArrayList<>();
        Logger logger = Logger.getLogger("ChatEventTest-ratelimit");
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                records.add(record);
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });
        when(plugin.getLogger()).thenReturn(logger);
        ChatEvent.resetWarnings();
        for (int i = 0; i < 3; i++) fireTimedOut(event(sender, "hi", new HashSet<>()));
        assertEquals(1, records.stream().filter(r -> r.getLevel() == Level.WARNING).count());
        verify(messages, times(3)).send(sender, Msg.CHAT_FAILED);
    }

    @Test
    void plainStripsColorCodesOnly() {
        assertEquals("red <b>x</b>", ChatEvent.plain("&cred <b>x</b>"));
        assertEquals("", ChatEvent.plain(""));
    }

    @Test
    void lobbyJoinMessagesCanBeSwitchedOff() {
        Properties.LobbyJoinMessages = false;
        try {
            assertFalse(ChatEvent.showServerJoinMessages());
        } finally {
            Properties.LobbyJoinMessages = true;
        }
    }

    @Test
    void lobbyJoinMessagesAreOnByDefault() {
        assertTrue(ChatEvent.showServerJoinMessages());
    }

    @Test
    void arenaWorldSnapshotFollowsTheRegistry() {
        World w = mock(World.class);
        assertFalse(ArenaRegistry.isArenaWorld(w));
        ArenaRegistry.bindWorld(w, mock(IArena.class));
        assertTrue(ArenaRegistry.isArenaWorld(w));
        ArenaRegistry.unbindWorld(w);
        assertFalse(ArenaRegistry.isArenaWorld(w));
        assertFalse(ArenaRegistry.isArenaWorld(null));
    }
}
