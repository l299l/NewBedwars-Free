package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.api.view.GamePlayerView;
import com.l299l.newbedwars.api.edit.TeamEditor;
import com.l299l.newbedwars.apiimpl.edit.ApiEditor;
import com.l299l.newbedwars.arena.player.GamePlayer;
import org.bukkit.plugin.Plugin;
import com.l299l.newbedwars.apiimpl.view.ApiArena;
import com.l299l.newbedwars.apiimpl.view.ApiGenerator;
import com.l299l.newbedwars.arena.generators.Generator;
import com.l299l.newbedwars.apiimpl.view.ApiTeam;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.team.Team;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import com.google.gson.JsonObject;
import com.l299l.newbedwars.apiimpl.view.ApiArenaGroup;
import com.l299l.newbedwars.apiimpl.view.ApiExtra;
import com.l299l.newbedwars.apiimpl.view.ApiParty;
import com.l299l.newbedwars.arena.group.ArenaGroup;
import com.l299l.newbedwars.parties.Party;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ApiThreadContractTest {
    private static final Set<String> ANY_THREAD = Set.of("getVersion", "getApiVersion", "getGameControl", "getShop",
            "getModes", "getTablists", "getScoreboards", "getBossBars", "getText", "getNametags", "getBelowNames",
            "getMaintenance", "getChat", "getParties", "getShopItemName", "getArenaCommandMode", "getArenaCommands", "getNetworkMode", "getServerId",
            "getLeaderboard", "loadStats", "findPlayers", "onPluginDisable", "equals", "hashCode", "toString",
            "parse", "legacy", "plain", "getPlayerData");

    private MockedStatic<Bukkit> bukkit;

    @BeforeEach
    void setUp() {
        bukkit = mockStatic(Bukkit.class);
        bukkit.when(Bukkit::getServer).thenReturn(mock(Server.class));
        bukkit.when(Bukkit::isPrimaryThread).thenReturn(false);
    }

    @AfterEach
    void tearDown() {
        bukkit.close();
    }

    private static Object argument(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0.0;
        if (type == float.class) return 0f;
        return null;
    }

    private static final Set<String> WRITES = Set.of("join", "leave", "spectate", "sendToLobby", "addStat", "edit",
            "requestNetworkJoin", "requestNetworkRejoin", "openShop", "createParty", "invite", "accept", "kick", "disband",
            "transferLeader", "createGroup", "deleteGroup", "addArenaToGroup", "removeArenaFromGroup", "openUpgrades", "createShopItem", "giveShopItem", "markPlacedBlock", "unmarkPlacedBlock", "show", "hide",
            "refresh");

    private static boolean isWrite(String name) {
        return WRITES.contains(name) || name.startsWith("register") || name.startsWith("unregister")
                || name.startsWith("set") || name.startsWith("clear") || name.equals("remove");
    }

    private static boolean threadError(Throwable t) {
        return t instanceof IllegalStateException ise && ise.getMessage() != null
                && ise.getMessage().endsWith("must be called on the server main thread");
    }

    private static List<String> notEnforced(Object target, Class<?> type) {
        return check(target, type, name -> true);
    }

    private static List<String> check(Object target, Class<?> type, Predicate<String> mustThrow) {
        List<String> wrong = new ArrayList<>();
        for (Method method : type.getMethods()) {
            if (Modifier.isStatic(method.getModifiers()) || method.getDeclaringClass() == Object.class) continue;
            if (ANY_THREAD.contains(method.getName())) continue;
            if (method.getReturnType().getName().equals("java.util.concurrent.CompletableFuture")) continue;
            Object[] args = new Object[method.getParameterCount()];
            for (int i = 0; i < args.length; i++) args[i] = argument(method.getParameterTypes()[i]);
            boolean expectThrow = mustThrow.test(method.getName());
            try {
                method.invoke(target, args);
                if (expectThrow) wrong.add(method.getName() + " did not throw");
            } catch (InvocationTargetException e) {
                if (expectThrow && !threadError(e.getCause())) wrong.add(method.getName() + " threw " + e.getCause());
                if (!expectThrow && threadError(e.getCause())) wrong.add(method.getName() + " is a read but needs the main thread");
            } catch (ReflectiveOperationException e) {
                wrong.add(method.getName() + " " + e);
            }
        }
        return wrong;
    }

    private static List<String> contract(Object target, Class<?> type) {
        return check(target, type, ApiThreadContractTest::isWrite);
    }

    @Test
    void writesOfTheApiEntryPointThrowAndReadsDoNotOffTheMainThread() {
        assertEquals(List.of(), contract(new NewBedwarsApiImpl(), NewBedwarsApiImpl.class));
    }

    @Test
    void readsOfArenaAndTeamViewsWorkAndWritesThrowOffTheMainThread() {
        IArena arena = mock(IArena.class);
        Team team = mock(Team.class);
        assertEquals(List.of(), contract(new ApiArena(arena), ApiArena.class));
        assertEquals(List.of(), contract(new ApiTeam(team), ApiTeam.class));
    }

    @Test
    void readsOfGamePlayerViewsWorkAndTheirDataWritesNeedTheMainThread() {
        IArena arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn("A1");
        Player player = mock(Player.class);
        UUID id = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(id);
        GamePlayer gamePlayer = mock(GamePlayer.class);
        when(gamePlayer.getPlayer()).thenReturn(player);
        when(gamePlayer.getExtra()).thenReturn(new JsonObject());
        when(arena.getPlayer(id)).thenReturn(gamePlayer);
        GamePlayerView view = new ApiArena(arena).getGamePlayer(id).orElseThrow();
        assertEquals(List.of(), contract(view, view.getClass()));
        Plugin owner = mock(Plugin.class);
        when(owner.getName()).thenReturn("Addon");
        assertTrue(threadError(assertThrows(IllegalStateException.class, () -> view.getExtra(owner).set("k", 1))));
        assertEquals(1, view.getExtra(owner).getInt("none", 1));
    }

    @Test
    void generatorViewReadsWorkOffTheMainThread() {
        Generator generator = mock(Generator.class);
        assertEquals(List.of(), contract(new ApiGenerator(generator), ApiGenerator.class));
    }

    @Test
    void readsOfTheOtherViewsWorkOffTheMainThread() {
        Party party = new Party(UUID.randomUUID());
        assertEquals(List.of(), contract(new ApiParty(null, party), ApiParty.class));
        assertEquals(List.of(), contract(new ApiArenaGroup(new ArenaGroup("g", "PAPER")), ApiArenaGroup.class));
    }

    @Test
    void extraDataReadsWorkAndWritesThrowOffTheMainThread() {
        JsonObject root = new JsonObject();
        ApiExtra extra = new ApiExtra(() -> root, "addon", () -> { });
        assertEquals("d", extra.getString("k", "d"));
        assertEquals(1, extra.getInt("k", 1));
        assertEquals(1.5, extra.getDouble("k", 1.5));
        assertTrue(extra.getBoolean("k", true));
        assertTrue(!extra.has("k"));
        assertTrue(extra.keys().isEmpty());
        assertTrue(threadError(assertThrows(IllegalStateException.class, () -> extra.set("k", 1))));
        assertTrue(threadError(assertThrows(IllegalStateException.class, () -> extra.set("k", "v"))));
        assertTrue(threadError(assertThrows(IllegalStateException.class, () -> extra.remove("k"))));
    }

    @Test
    void viewReadsSurviveConcurrentModification() {
        IArena arena = mock(IArena.class);
        when(arena.getSpectators()).thenReturn(new FlakyList<>(3));
        when(arena.getArenaName()).thenReturn("A");
        assertEquals(0, new ApiArena(arena).getSpectators().size());
        FlakyList<Player> some = new FlakyList<>(2);
        Player p = mock(Player.class);
        some.add(p);
        when(arena.getSpectators()).thenReturn(some);
        assertEquals(List.of(p), new ApiArena(arena).getSpectators());
    }

    @Test
    void editorsThrowOffTheMainThread() {
        IArena arena = mock(IArena.class);
        when(arena.status()).thenReturn(GameStatus.waiting);
        ApiEditor editor = new ApiEditor(arena);
        assertEquals(List.of(), notEnforced(editor, ApiEditor.class));
        bukkit.when(Bukkit::isPrimaryThread).thenReturn(true);
        when(arena.getTeam("Red")).thenReturn(mock(Team.class));
        TeamEditor team = editor.getTeam("Red").orElseThrow();
        bukkit.when(Bukkit::isPrimaryThread).thenReturn(false);
        assertEquals(List.of(), check(team, team.getClass(), name -> !name.equals("getName")));
    }

    @Test
    void servicesWriteOnlyOnTheMainThreadAndReadFromAnywhere() {
        NewBedwarsApiImpl api = new NewBedwarsApiImpl();
        assertEquals(List.of(), contract(api.getBossBars(), api.getBossBars().getClass()));
        assertEquals(List.of(), contract(api.getScoreboards(), api.getScoreboards().getClass()));
        assertEquals(List.of(), contract(api.getTablists(), api.getTablists().getClass()));
        assertEquals(List.of(), contract(api.getNametags(), api.getNametags().getClass()));
        assertEquals(List.of(), contract(api.getBelowNames(), api.getBelowNames().getClass()));
        assertEquals(List.of(), contract(api.getText(), api.getText().getClass()));
        assertEquals(List.of(), contract(api.getChat(), api.getChat().getClass()));
        assertEquals(List.of(), contract(api.getParties(), api.getParties().getClass()));
    }

    @Test
    void anyThreadMethodsAndServiceGettersWorkOffTheMainThread() {
        NewBedwarsApiImpl api = new NewBedwarsApiImpl();
        assertEquals(3, api.getApiVersion());
        assertTrue(api.getText().plain(null).isEmpty());
        assertTrue(api.getText().legacy(null).isEmpty());
        assertTrue(api.getText().parse(null) != null);
        assertTrue(api.getGameControl() != null && api.getMaintenance() != null && api.getShop() != null
                && api.getModes() != null && api.getBossBars() != null);
    }

    @Test
    void theMessageNamesTheMethodAndTheMainThread() {
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> new ApiArena(mock(IArena.class)).markPlacedBlock(null));
        assertEquals("ArenaView.markPlacedBlock must be called on the server main thread", e.getMessage());
    }

    @Test
    void aReadWorksOffTheMainThread() {
        IArena arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn("A1");
        assertEquals("A1", new ApiArena(arena).getName());
    }

    @Test
    void aWriteWorksOnTheMainThread() {
        IArena arena = mock(IArena.class);
        bukkit.when(Bukkit::isPrimaryThread).thenReturn(true);
        new ApiArena(arena).markPlacedBlock(null);
        verify(arena).addPlacedBlock(null);
    }

    private static final class FlakyList<T> extends ArrayList<T> {
        private int failures;

        FlakyList(int failures) {
            this.failures = failures;
        }

        @Override
        public Iterator<T> iterator() {
            if (failures-- > 0) throw new ConcurrentModificationException();
            return super.iterator();
        }
    }
}
