package com.l299l.newbedwars.events.gameplay;

import com.l299l.newbedwars.api.events.PlayerDeathArenaEvent;
import com.l299l.newbedwars.api.events.PlayerKillEvent;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.arena.team.Team;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.PluginManager;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PlayerDeathArenaFlowTest {
    private MockedStatic<Bukkit> bukkit;
    private final List<Event> fired = new ArrayList<>();
    private Consumer<PlayerDeathArenaEvent> handler = e -> {};
    private IArena arena;
    private Team team;
    private Player victim;
    private Player killer;
    private GamePlayer victimGp;
    private GamePlayer killerGp;
    private PlayerInventory killerInventory;
    private ItemStack iron;
    private CombatListener listener;

    @BeforeEach
    void setUp() {
        bukkit = mockStatic(Bukkit.class);
        PluginManager manager = mock(PluginManager.class);
        bukkit.when(Bukkit::getPluginManager).thenReturn(manager);
        doAnswer(inv -> {
            Event event = inv.getArgument(0);
            fired.add(event);
            if (event instanceof PlayerDeathArenaEvent death) handler.accept(death);
            return null;
        }).when(manager).callEvent(any());

        World world = mock(World.class);
        arena = mock(IArena.class);
        team = mock(Team.class);
        when(arena.getRespawnTime()).thenReturn(5);
        when(arena.getSpectators()).thenReturn(new ArrayList<>());
        when(arena.getArenaName()).thenReturn("A1");

        victim = player(world);
        killer = player(world);
        victimGp = mock(GamePlayer.class);
        killerGp = mock(GamePlayer.class);
        when(arena.isPlayerInArena(victim)).thenReturn(true);
        when(arena.isPlayerInArena(killer)).thenReturn(true);
        when(arena.getTeam(victim)).thenReturn(team);
        UUID victimId = victim.getUniqueId();
        UUID killerId = killer.getUniqueId();
        when(arena.getPlayer(victimId)).thenReturn(victimGp);
        when(arena.getPlayer(killerId)).thenReturn(killerGp);
        when(arena.getPlayers()).thenReturn(Set.of(victimId, killerId));
        killerInventory = killer.getInventory() instanceof PlayerInventory inv ? inv : null;

        iron = mock(ItemStack.class);
        when(iron.getType()).thenReturn(Material.IRON_INGOT);
        when(iron.clone()).thenReturn(iron);
        when(victim.getInventory().getContents()).thenReturn(new ItemStack[]{iron});
        when(killerInventory.addItem(any(ItemStack.class))).thenReturn(new HashMap<>());

        AttributeInstance maxHealth = mock(AttributeInstance.class);
        when(maxHealth.getValue()).thenReturn(20.0);
        when(victim.getAttribute(any())).thenReturn(maxHealth);

        listener = new CombatListener(new CombatTracker());
    }

    @AfterEach
    void tearDown() {
        bukkit.close();
    }

    private Player player(World world) {
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getWorld()).thenReturn(world);
        when(player.getLocation()).thenReturn(new Location(world, 1, 64, 2));
        PlayerInventory inventory = mock(PlayerInventory.class);
        when(inventory.getContents()).thenReturn(new ItemStack[0]);
        when(player.getInventory()).thenReturn(inventory);
        return player;
    }

    private EntityDamageEvent fall() {
        EntityDamageEvent damage = mock(EntityDamageEvent.class);
        when(damage.getCause()).thenReturn(DamageCause.FALL);
        return damage;
    }

    private PlayerDeathArenaEvent death() {
        return fired.stream().filter(PlayerDeathArenaEvent.class::isInstance).map(PlayerDeathArenaEvent.class::cast)
                .findFirst().orElseThrow();
    }

    private long kills() {
        return fired.stream().filter(PlayerKillEvent.class::isInstance).count();
    }

    @Test
    void deathEventCarriesTheDeathAndFiresBeforeTheKillEvent() {
        listener.handleDeath(victim, arena, fall(), killer);
        PlayerDeathArenaEvent event = death();
        assertEquals(victim, event.getVictim());
        assertEquals(killer, event.getKiller());
        assertEquals(DamageCause.FALL, event.getCause());
        assertFalse(event.isFinalDeath());
        assertEquals(5, event.getRespawnDelay());
        assertFalse(event.isKeepResources());
        assertEquals(1, event.getDrops().size());
        assertTrue(event.getDragonTeam().isEmpty());
        assertTrue(fired.indexOf(event) < fired.indexOf(fired.stream().filter(PlayerKillEvent.class::isInstance).findFirst().orElseThrow()));
        verify(arena).killPlayer(victim);
        verify(killerGp).addKill();
        verify(victimGp).addDeath();
    }

    @Test
    void dropsAreAnUnmodifiableCopy() {
        listener.handleDeath(victim, arena, fall(), killer);
        assertThrows(UnsupportedOperationException.class, () -> death().getDrops().clear());
    }

    @Test
    void respawnDelayIsAppliedToThePlayer() {
        handler = e -> e.setRespawnDelay(2);
        listener.handleDeath(victim, arena, fall(), killer);
        verify(victimGp).setRespawnDelay(2);
    }

    @Test
    void respawnDelayCannotBeNegative() {
        listener.handleDeath(victim, arena, fall(), killer);
        assertThrows(IllegalArgumentException.class, () -> death().setRespawnDelay(-1));
    }

    @Test
    void resourcesGoToTheKillerByDefault() {
        listener.handleDeath(victim, arena, fall(), killer);
        verify(killerInventory).addItem(iron);
        verify(victimGp, never()).setKeptResources(any());
    }

    @Test
    void keepResourcesKeepsThemWithTheVictimAndStillCountsTheKill() {
        handler = e -> e.setKeepResources(true);
        listener.handleDeath(victim, arena, fall(), killer);
        verify(killerInventory, never()).addItem(any(ItemStack.class));
        verify(victimGp).setKeptResources(List.of(iron));
        verify(killerGp).addKill();
        assertEquals(1, kills());
    }

    @Test
    void finalDeathIgnoresDelayAndKeepResources() {
        when(team.isBedDestroyed()).thenReturn(true);
        handler = e -> {
            e.setRespawnDelay(1);
            e.setKeepResources(true);
        };
        listener.handleDeath(victim, arena, fall(), killer);
        assertTrue(death().isFinalDeath());
        verify(victimGp, never()).setRespawnDelay(anyInt());
        verify(victimGp, never()).setKeptResources(any());
        verify(killerInventory).addItem(iron);
        verify(killerGp).addFinalKill();
    }

    @Test
    void cancelledDeathLetsThePlayerSurviveWithoutAnyBookkeeping() {
        handler = e -> e.setCancelled(true);
        listener.handleDeath(victim, arena, fall(), killer);
        verify(victim).setHealth(20.0);
        verify(victim).setFireTicks(0);
        verify(victim).setFallDistance(0f);
        verify(arena, never()).killPlayer(any());
        verify(victimGp, never()).addDeath();
        verify(killerGp, never()).addKill();
        verify(killerInventory, never()).addItem(any(ItemStack.class));
        assertEquals(0, kills());
    }

    @Test
    void cancelledVoidDeathIsHandledTheSameWay() {
        handler = e -> e.setCancelled(true);
        EntityDamageEvent voidDamage = mock(EntityDamageEvent.class);
        when(voidDamage.getCause()).thenReturn(DamageCause.VOID);
        listener.handleDeath(victim, arena, voidDamage, null);
        assertEquals(DamageCause.VOID, death().getCause());
        verify(arena, never()).killPlayer(any());
        assertEquals(0, kills());
    }

    @Test
    void voidDeathPathFiresTheDeathEvent() {
        listener.voidDeath(victim, arena);
        assertEquals(DamageCause.VOID, death().getCause());
        verify(arena).killPlayer(victim);
    }

    private PlayerKillEvent killEvent() {
        return fired.stream().filter(PlayerKillEvent.class::isInstance).map(PlayerKillEvent.class::cast)
                .findFirst().orElseThrow();
    }

    @Test
    void killEventCarriesLocationWeaponAndTheVoidFlag() {
        ItemStack sword = mock(ItemStack.class);
        when(sword.getType()).thenReturn(Material.IRON_SWORD);
        when(sword.clone()).thenReturn(sword);
        when(killerInventory.getItemInMainHand()).thenReturn(sword);
        listener.handleDeath(victim, arena, fall(), killer);
        PlayerKillEvent event = killEvent();
        assertEquals(1, event.getVictimLocation().getX());
        assertEquals(64, event.getVictimLocation().getY());
        assertEquals(2, event.getVictimLocation().getZ());
        assertEquals(Material.IRON_SWORD, event.getWeapon().getType());
        assertFalse(event.isVoid());
        assertTrue(event.getAssisters().isEmpty());
    }

    @Test
    void killEventWithoutAKillerOrWithAnEmptyHandHasNoWeapon() {
        ItemStack air = mock(ItemStack.class);
        when(air.getType()).thenReturn(Material.AIR);
        when(killerInventory.getItemInMainHand()).thenReturn(air);
        listener.handleDeath(victim, arena, fall(), killer);
        assertNull(killEvent().getWeapon());
        fired.clear();
        listener.voidDeath(victim, arena);
        assertNull(killEvent().getWeapon());
        assertTrue(killEvent().isVoid());
    }

    @Test
    void killEventListsRecentAssistersButNotTheKiller() {
        long[] now = {0L};
        CombatTracker tracker = new CombatTracker(() -> now[0]);
        Player helper = player(victim.getWorld());
        when(arena.isPlayerInArena(helper)).thenReturn(true);
        Player gone = player(victim.getWorld());
        BukkitScheduler scheduler = mock(BukkitScheduler.class);
        bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
        bukkit.when(() -> Bukkit.getPlayer(helper.getUniqueId())).thenReturn(helper);
        when(helper.isOnline()).thenReturn(true);
        tracker.record(victim.getUniqueId(), gone.getUniqueId(), false);
        now[0] = 1_000L;
        tracker.record(victim.getUniqueId(), helper.getUniqueId(), false);
        now[0] = 2_000L;
        tracker.record(victim.getUniqueId(), killer.getUniqueId(), false);
        new CombatListener(tracker).handleDeath(victim, arena, fall(), killer);
        assertEquals(List.of(helper), killEvent().getAssisters());
        assertThrows(UnsupportedOperationException.class, () -> killEvent().getAssisters().clear());
    }
}
