package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.command.AddonCommand;
import com.l299l.newbedwars.api.command.CommandContext;
import com.l299l.newbedwars.api.registry.UpgradeDefinition;
import com.l299l.newbedwars.api.text.PlaceholderScope;
import com.l299l.newbedwars.apiimpl.adapter.AddonGuard;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.phases.PhaseAction;
import com.l299l.newbedwars.arena.shops.Upgrade;
import com.l299l.newbedwars.arena.shops.customitems.CustomItemManager;
import com.l299l.newbedwars.arena.shops.customitems.customitemlogic.CustomLogicRegistry;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.commands.bedwars.MainCommand;
import com.l299l.newbedwars.commands.bedwars.SubCommand;
import com.l299l.newbedwars.placeholder.registry.PlaceholderRegistry;
import com.l299l.newbedwars.text.RenderContext;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AddonGuardTest {
    private final List<LogRecord> logged = new ArrayList<>();
    private final Handler handler = new Handler() {
        @Override
        public void publish(LogRecord record) {
            logged.add(record);
        }

        @Override
        public void flush() {
        }

        @Override
        public void close() {
        }
    };
    private final Logger logger = Logger.getLogger("NewBedwars");
    private NewBedwarsApiImpl api;
    private Plugin addon;
    private MainCommand main;

    @BeforeEach
    void setUp() {
        AddonGuard.reset();
        logger.addHandler(handler);
        api = new NewBedwarsApiImpl();
        addon = mock(Plugin.class);
        when(addon.getName()).thenReturn("BrokenAddon");
        main = mock(MainCommand.class);
        NewBedwars.plugin = mock(NewBedwars.class);
        when(NewBedwars.plugin.getMainCommand()).thenReturn(main);
        when(NewBedwars.plugin.getCustomItemManager()).thenReturn(mock(CustomItemManager.class));
    }

    @AfterEach
    void tearDown() {
        api.unregisterAll(addon);
        logger.removeHandler(handler);
        NewBedwars.plugin = null;
    }

    private IArena arena() {
        IArena arena = mock(IArena.class);
        when(arena.getArenaName()).thenReturn("A1");
        return arena;
    }

    private long warnings() {
        return logged.stream().filter(r -> r.getLevel() == Level.WARNING).count();
    }

    @Test
    void aFailingPhaseActionDoesNotStopTheOthersAndIsLoggedOnceWithTheAddonName() {
        List<String> ran = new ArrayList<>();
        api.registerPhaseAction(addon, "GUARD_BAD", (a, s) -> {
            throw new IllegalStateException("boom");
        });
        api.registerPhaseAction(addon, "GUARD_GOOD", (a, s) -> ran.add(s));
        IArena arena = arena();

        new PhaseAction("GUARD_BAD:1").execute(arena);
        new PhaseAction("GUARD_GOOD:2").execute(arena);
        new PhaseAction("GUARD_BAD:3").execute(arena);

        assertEquals(List.of("2"), ran);
        assertEquals(1, warnings());
        assertTrue(logged.get(0).getMessage().contains("BrokenAddon"));
        assertTrue(logged.get(0).getMessage().contains("GUARD_BAD"));
        assertEquals("boom", logged.get(0).getThrown().getMessage());
    }

    @Test
    void aLinkageErrorIsCaughtAndNamesTheApiHint() {
        api.registerPhaseAction(addon, "GUARD_OLD", (a, s) -> {
            throw new NoSuchMethodError("getColor");
        });
        IArena arena = arena();

        new PhaseAction("GUARD_OLD:1").execute(arena);
        new PhaseAction("GUARD_OLD:2").execute(arena);

        assertEquals(1, warnings());
        String message = logged.get(0).getMessage();
        assertTrue(message.contains("BrokenAddon was built for an older NewBedwars API; ask its author for a build for API 3"));
        assertTrue(message.contains("NoSuchMethodError"));
    }

    @Test
    void theSameCallbackOfAnotherAddonIsLoggedSeparately() {
        Plugin other = mock(Plugin.class);
        when(other.getName()).thenReturn("OtherAddon");
        AddonGuard.run(addon, "phase action X", () -> {
            throw new RuntimeException("a");
        });
        AddonGuard.run(other, "phase action X", () -> {
            throw new RuntimeException("b");
        });
        AddonGuard.run(addon, "phase action Y", () -> {
            throw new RuntimeException("c");
        });
        assertEquals(3, warnings());
    }

    @Test
    void errorsThatAreNotRuntimeOrLinkageErrorsAreNotSwallowed() {
        assertThrows(OutOfMemoryError.class, () -> AddonGuard.run(addon, "x", () -> {
            throw new OutOfMemoryError();
        }));
    }

    @Test
    void aFailingShopLogicCountsAsNotUsed() {
        api.registerShopLogic(addon, "GUARD_LOGIC", (player, arena) -> {
            throw new NoSuchMethodError();
        });
        var logic = CustomLogicRegistry.create("GUARD_LOGIC");
        assertNotNull(logic);

        assertFalse(logic.perform(mock(Player.class), arena()));
        assertFalse(logic.perform(mock(Player.class), arena(), "Item"));

        assertEquals(1, warnings());
    }

    @Test
    void aFailingCommandDoesNotBreakTheCommandHandling() {
        AddonCommand command = mock(AddonCommand.class);
        when(command.getName()).thenReturn("guard");
        doThrow(new IllegalStateException("x")).when(command).perform(any(), any(), any());
        when(command.tabComplete(any(), any())).thenThrow(new NoSuchMethodError());
        doThrow(new RuntimeException("c")).when(command).performConsole(any(), any());
        when(command.getDescription()).thenThrow(new RuntimeException("d"));
        api.registerCommand(addon, command, CommandContext.LOBBY);
        ArgumentCaptor<SubCommand> captor = ArgumentCaptor.forClass(SubCommand.class);
        verify(main).register(captor.capture(), eq(MainCommand.Context.LOBBY));
        SubCommand sub = captor.getValue();

        sub.perform(mock(Player.class), new String[0], null);
        assertEquals(List.of(), sub.getSubcommandArguments(mock(Player.class), new String[0]));
        sub.performConsole(mock(CommandSender.class), new String[0]);
        assertEquals("", sub.getDescription());
        assertTrue(warnings() >= 1);
        assertEquals("guard", sub.getName());
    }

    @Test
    void aFailingUpgradeEffectAndTrapAreCaught() {
        api.registerUpgrade(addon, UpgradeDefinition.upgrade("GuardUp", 1, Material.CACTUS, List.of(1), (p, t, l) -> {
            throw new NoSuchMethodError();
        }));
        api.registerUpgrade(addon, UpgradeDefinition.trap("GuardTrap", 1, Material.TNT, List.of(1), (e, t, a) -> {
            throw new IllegalStateException();
        }));
        Team team = mock(Team.class);
        Upgrade.valueOf("GUARDUP").handler().apply(mock(Player.class), team, 1);
        Upgrade.valueOf("GUARDTRAP").handler().trigger(mock(Player.class), team, arena());
        assertEquals(2, warnings());
    }

    @Test
    void aFailingPlaceholderRendersEmptyAndNamesTheAddon() {
        api.getText().registerPlaceholder(addon, "guard_ph", PlaceholderScope.SERVER, (v, a, t) -> {
            throw new NoSuchMethodError();
        });
        var value = PlaceholderRegistry.get().resolve("guard_ph", RenderContext.server());
        assertTrue(value.isPresent());
        assertTrue(value.get().equals(Component.empty()));
        PlaceholderRegistry.get().resolve("guard_ph", RenderContext.server());
        assertEquals(1, warnings());
        assertTrue(logged.get(0).getMessage().contains("BrokenAddon"));
    }
}
