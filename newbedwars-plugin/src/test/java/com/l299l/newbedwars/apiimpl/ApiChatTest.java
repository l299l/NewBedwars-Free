package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.gamerules.Gamerules;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.arena.team.Team;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class ApiChatTest {
    private MockedStatic<Bukkit> bukkit;
    private ApiChat chat;
    private IArena arena;
    private Gamerules rules;
    private Player player;
    private GamePlayer gamePlayer;
    private boolean hasTeam = true;
    private final Boolean[] toggle = {null};

    @BeforeEach
    void setUp() {
        bukkit = mockStatic(Bukkit.class);
        bukkit.when(Bukkit::getServer).thenReturn(mock(Server.class));
        bukkit.when(Bukkit::isPrimaryThread).thenReturn(true);
        World world = mock(World.class);
        arena = mock(IArena.class);
        rules = new Gamerules();
        rules.AllowTeamChat = true;
        rules.TeamChatByDefault = false;
        when(arena.getGamerules()).thenReturn(rules);
        player = mock(Player.class);
        when(player.getWorld()).thenReturn(world);
        UUID id = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(id);
        gamePlayer = mock(GamePlayer.class);
        Team team = mock(Team.class);
        when(gamePlayer.getTeam()).thenAnswer(inv -> hasTeam ? team : null);
        when(gamePlayer.getTeamChat()).thenAnswer(inv -> toggle[0]);
        doAnswer(inv -> {
            toggle[0] = inv.getArgument(0);
            return null;
        }).when(gamePlayer).setTeamChat(any());
        when(arena.getPlayer(id)).thenReturn(gamePlayer);
        ArenaRegistry.bindWorld(world, arena);
        chat = new ApiChat();
    }

    @AfterEach
    void tearDown() {
        ArenaRegistry.clear();
        bukkit.close();
    }

    @Test
    void withoutAToggleTheGameruleDecides() {
        assertFalse(chat.isTeamChat(player));
        rules.TeamChatByDefault = true;
        assertTrue(chat.isTeamChat(player));
    }

    @Test
    void theToggleOverridesTheGameruleBothWays() {
        chat.setTeamChat(player, true);
        assertTrue(chat.isTeamChat(player));
        assertEquals(Boolean.TRUE, gamePlayer.getTeamChat());
        rules.TeamChatByDefault = true;
        chat.setTeamChat(player, false);
        assertFalse(chat.isTeamChat(player));
    }

    @Test
    void teamChatIsOffWithoutATeamOrWhenTheGameruleForbidsIt() {
        chat.setTeamChat(player, true);
        rules.AllowTeamChat = false;
        assertFalse(chat.isTeamChat(player));
        rules.AllowTeamChat = true;
        hasTeam = false;
        assertFalse(chat.isTeamChat(player));
    }

    @Test
    void playersOutsideAnArenaAreNotInTeamChatAndSettingIsIgnored() {
        Player stranger = mock(Player.class);
        when(stranger.getWorld()).thenReturn(mock(World.class));
        assertFalse(chat.isTeamChat(stranger));
        chat.setTeamChat(stranger, true);
        assertFalse(chat.isTeamChat(stranger));
        assertFalse(chat.isTeamChat(null));
    }

    @Test
    void settingNeedsTheMainThread() {
        bukkit.when(Bukkit::isPrimaryThread).thenReturn(false);
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> chat.setTeamChat(player, true));
        assertTrue(error.getMessage().endsWith("must be called on the server main thread"));
        assertFalse(chat.isTeamChat(player));
    }
}
