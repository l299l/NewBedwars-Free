package com.l299l.newbedwars.api;

import com.l299l.newbedwars.api.command.AddonCommand;
import com.l299l.newbedwars.api.party.PartyProvider;
import com.l299l.newbedwars.api.registry.PhaseActionHandler;
import com.l299l.newbedwars.api.registry.ShopLogic;
import com.l299l.newbedwars.api.text.PlaceholderResolver;
import com.l299l.newbedwars.api.view.PartyView;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AddonImplementedTypesTest {

    private static final Map<Class<?>, List<String>> FROZEN = Map.of(
            AddonCommand.class, List.of("getDescription()", "getExample()", "getName()", "getSyntax()", "perform(Player,String[],ArenaView)"),
            ShopLogic.class, List.of("perform(Player,ArenaView)"),
            PhaseActionHandler.class, List.of("execute(ArenaView,String)"),
            PlaceholderResolver.class, List.of("resolve(Player,ArenaView,TeamView)"),
            PartyProvider.class, List.of("getParty(UUID)"),
            PartyView.class, List.of("getLeader()", "getMembers()")
    );

    @Test
    void typesThatAddonsImplementGetNoNewAbstractMethods() {
        StringBuilder all = new StringBuilder();
        FROZEN.forEach((type, expected) -> {
            TreeSet<String> actual = Arrays.stream(type.getMethods())
                    .filter(m -> Modifier.isAbstract(m.getModifiers()))
                    .map(AddonImplementedTypesTest::signature)
                    .collect(Collectors.toCollection(TreeSet::new));
            all.append(type.getSimpleName()).append(actual).append('\n');
        });
        StringBuilder want = new StringBuilder();
        FROZEN.forEach((type, expected) -> want.append(type.getSimpleName()).append(new TreeSet<>(expected)).append('\n'));
        assertEquals(want.toString(), all.toString());
    }

    private static String signature(Method method) {
        return method.getName() + Arrays.stream(method.getParameterTypes()).map(Class::getSimpleName)
                .collect(Collectors.joining(",", "(", ")"));
    }
}
