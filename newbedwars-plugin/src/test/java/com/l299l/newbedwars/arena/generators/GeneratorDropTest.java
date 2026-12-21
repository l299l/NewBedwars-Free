package com.l299l.newbedwars.arena.generators;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.events.GeneratorDropEvent;
import com.l299l.newbedwars.api.view.GeneratorKind;
import com.l299l.newbedwars.apiimpl.view.ApiGenerator;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.generators.leveling.CustomGeneratorSettings;
import com.l299l.newbedwars.arena.generators.leveling.GeneratorLeveling;
import com.l299l.newbedwars.arena.generators.leveling.GeneratorSettings;
import com.l299l.newbedwars.arena.team.Team;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.RegisteredListener;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import com.l299l.newbedwars.testsupport.MockServerExtension;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockServerExtension.class)
class GeneratorDropTest {
    private MockedStatic<Bukkit> bukkit;
    private MockedStatic<ArenaRegistry> registry;
    private PluginManager pm;
    private BukkitScheduler scheduler;
    private World world;
    private IArena arena;
    private GeneratorLeveling leveling;
    private Location location;
    private RegisteredListener registered;
    private Consumer<GeneratorDropEvent> handler = e -> {};

    @BeforeEach
    void setUp() {
        NewBedwars.plugin = mock(NewBedwars.class);
        bukkit = mockStatic(Bukkit.class, CALLS_REAL_METHODS);
        pm = mock(PluginManager.class);
        scheduler = mock(BukkitScheduler.class);
        bukkit.when(Bukkit::getPluginManager).thenReturn(pm);
        bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
        when(scheduler.runTaskTimer(any(), any(Runnable.class), anyLong(), anyLong())).thenReturn(mock(BukkitTask.class));
        world = mock(World.class);
        arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn("A1");
        leveling = mock(GeneratorLeveling.class);
        when(arena.getGeneratorsLeveling()).thenReturn(leveling);
        registry = mockStatic(ArenaRegistry.class);
        registry.when(() -> ArenaRegistry.byWorld(world)).thenReturn(arena);
        location = new Location(world, 1, 64, 1);
        doAnswer(inv -> {
            if (inv.getArgument(0) instanceof GeneratorDropEvent event) handler.accept(event);
            return null;
        }).when(pm).callEvent(any());
    }

    @AfterEach
    void tearDown() {
        if (registered != null) GeneratorDropEvent.getHandlerList().unregister(registered);
        registry.close();
        bukkit.close();
        NewBedwars.plugin = null;
    }

    private void listen() {
        registered = new RegisteredListener(new Listener() { }, (listener, event) -> { }, EventPriority.NORMAL,
                mock(Plugin.class), false);
        GeneratorDropEvent.getHandlerList().register(registered);
    }

    private static Generator generator(Location at) {
        Generator generator = mock(Generator.class);
        when(generator.getLocation()).thenReturn(at);
        return generator;
    }

    private Location dropAt() {
        return location.clone().add(0, 1, 0);
    }

    @Test
    void withoutListenersTheItemDropsUntouchedAndNoEventIsBuilt() {
        Generator generator = generator(location);
        ItemStack item = new ItemStack(Material.IRON_INGOT, 2);
        assertEquals(item, GeneratorDrops.drop(generator, dropAt(), item));
        verify(world).dropItem(dropAt(), item);
        verify(pm, never()).callEvent(any());
    }

    @Test
    void cancellingTheEventDropsNothing() {
        listen();
        handler = e -> e.setCancelled(true);
        assertNull(GeneratorDrops.drop(generator(location), dropAt(), new ItemStack(Material.IRON_INGOT)));
        verify(world, never()).dropItem(any(Location.class), any(ItemStack.class));
    }

    @Test
    void anEmptyReplacementCountsAsCancelling() {
        listen();
        handler = e -> e.setItem(null);
        assertNull(GeneratorDrops.drop(generator(location), dropAt(), new ItemStack(Material.IRON_INGOT)));
        verify(world, never()).dropItem(any(Location.class), any(ItemStack.class));
    }

    @Test
    void aReplacedItemDropsInsteadAndTheEventHoldsCopies() {
        listen();
        ItemStack original = new ItemStack(Material.IRON_INGOT, 3);
        handler = e -> {
            ItemStack seen = e.getItem();
            seen.setAmount(64);
            assertEquals(3, e.getItem().getAmount());
            e.setItem(new ItemStack(Material.GOLD_INGOT, 5));
        };
        ItemStack dropped = GeneratorDrops.drop(generator(location), dropAt(), original);
        assertEquals(Material.GOLD_INGOT, dropped.getType());
        assertEquals(5, dropped.getAmount());
        assertEquals(3, original.getAmount());
        verify(world).dropItem(dropAt(), dropped);
    }

    @Test
    void theEventCarriesTheGeneratorView() {
        listen();
        Generator generator = generator(location);
        when(generator.getType()).thenReturn(GeneratorType.DIAMOND);
        GeneratorDrops.drop(generator, dropAt(), new ItemStack(Material.DIAMOND));
        ArgumentCaptor<GeneratorDropEvent> captor = ArgumentCaptor.forClass(GeneratorDropEvent.class);
        verify(pm).callEvent(captor.capture());
        assertEquals(GeneratorKind.DIAMOND, captor.getValue().getGenerator().getKind());
        assertEquals("A1", captor.getValue().getArena().getName());
    }

    @Test
    void basicGeneratorExposesLevelAmountsDelayAndCountsDroppedItems() {
        GeneratorSettings settings = mock(GeneratorSettings.class);
        when(settings.getMaxLevel()).thenReturn(2);
        when(settings.getIronSpawnRate()).thenReturn(List.of(1.0, 1.0));
        when(settings.getIronSpawnAmount()).thenReturn(List.of(4, 6));
        when(settings.getSpawnDelay()).thenReturn(List.of(2.0, 1.5));
        when(leveling.getDefaultGeneratorSettings()).thenReturn(settings);
        BasicGenerator generator = new BasicGenerator(location);
        assertEquals(1, generator.getLevel());
        assertEquals(Map.of(Material.IRON_INGOT, 4), generator.maxAmounts());
        assertEquals(2.0, generator.spawnDelaySeconds());
        assertEquals(0, generator.droppedItems());
        generator.upgrade();
        assertEquals(Map.of(Material.IRON_INGOT, 6), generator.maxAmounts());
        assertEquals(1.5, generator.spawnDelaySeconds());

        generator.start();
        ArgumentCaptor<Runnable> run = ArgumentCaptor.forClass(Runnable.class);
        verify(scheduler).runTaskTimer(any(), run.capture(), anyLong(), anyLong());
        run.getValue().run();
        assertTrue(generator.droppedItems() >= 1 && generator.droppedItems() <= 6);
        int afterOne = generator.droppedItems();

        listen();
        handler = e -> e.setCancelled(true);
        run.getValue().run();
        assertEquals(afterOne, generator.droppedItems());

        generator.stop();
        assertEquals(0, generator.droppedItems());
        assertEquals(1, generator.getLevel());
    }

    @Test
    void diamondGeneratorExposesItsAmountAndWholeSecondDelay() {
        GeneratorSettings settings = mock(GeneratorSettings.class);
        when(settings.getMaxLevel()).thenReturn(1);
        when(settings.getDiamondSpawnRate()).thenReturn(List.of(1.0));
        when(settings.getDiamondSpawnAmount()).thenReturn(List.of(2));
        when(settings.getSpawnDelay()).thenReturn(List.of(29.4));
        when(leveling.getDiamondGeneratorSettings()).thenReturn(settings);
        DiamondGenerator generator = new DiamondGenerator(location);
        assertEquals(Map.of(Material.DIAMOND, 2), generator.maxAmounts());
        assertEquals(30.0, generator.spawnDelaySeconds());
        assertEquals(1, generator.getLevel());
    }

    @Test
    void customGeneratorHasNoLevelsAndReportsItsSettings() {
        CustomGeneratorSettings settings = new CustomGeneratorSettings("gold", Material.GOLD_NUGGET, 3, 12,
                Material.GOLD_BLOCK, "Gold", true);
        when(leveling.getCustomGenerator("gold")).thenReturn(settings);
        CustomGenerator generator = new CustomGenerator(location, "gold");
        assertEquals(0, generator.getLevel());
        assertEquals(Map.of(Material.GOLD_NUGGET, 3), generator.maxAmounts());
        assertEquals(12.0, generator.spawnDelaySeconds());
        assertEquals(0, generator.droppedItems());
    }

    @Test
    void theViewFindsTheTeamThatOwnsTheGenerator() {
        Generator generator = generator(location);
        when(generator.getLevel()).thenReturn(3);
        when(generator.maxAmounts()).thenReturn(new LinkedHashMap<>(Map.of(Material.EMERALD, 2)));
        when(generator.spawnDelaySeconds()).thenReturn(4.5);
        when(generator.droppedItems()).thenReturn(9);
        Team team = mock(Team.class);
        when(team.getGenerator()).thenReturn(generator);
        when(team.getName()).thenReturn("Red");
        when(arena.getTeams()).thenReturn(Map.of("Red", team));
        ApiGenerator view = new ApiGenerator(generator);
        assertEquals(3, view.getLevel());
        assertEquals("Red", view.getTeam().orElseThrow().getName());
        assertEquals(4.5, view.getSpawnDelay());
        assertEquals(9, view.getDroppedItems());
        Map<Material, Integer> copy = view.getMaxAmounts();
        copy.put(Material.DIAMOND, 1);
        assertEquals(Map.of(Material.EMERALD, 2), view.getMaxAmounts());
        assertFalse(new ApiGenerator(generator(location)).getTeam().isPresent());
        assertNotNull(view.getLocation());
    }
}
