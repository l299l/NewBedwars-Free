package com.l299l.newbedwars.commands.party;

import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextRenderer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PartyInviteButtonsTest {
    private static String template() throws IOException {
        try (Reader reader = Files.newBufferedReader(Path.of("src/main/resources/language/en.yml"), StandardCharsets.UTF_8)) {
            Map<?, ?> yml = new Yaml().load(reader);
            String text = (String) yml.get("PartyInviteButtons");
            for (Map.Entry<?, ?> e : yml.entrySet()) {
                text = text.replace("{lang:" + e.getKey() + "}", String.valueOf(e.getValue()));
            }
            return text;
        }
    }

    private static void clicks(Component c, List<ClickEvent> out) {
        if (c.clickEvent() != null) out.add(c.clickEvent());
        for (Component child : c.children()) clicks(child, out);
    }

    @Test
    void acceptAndDenyRunPartyCommandsForTheInviter() throws IOException {
        Component c = TextRenderer.render(template(), RenderContext.server(), Placeholder.parsed("player", PartyCommand.safeArgument("Steve")));
        List<ClickEvent> out = new ArrayList<>();
        clicks(c, out);
        assertEquals(2, out.size());
        assertEquals("/party accept Steve", out.get(0).value());
        assertEquals("/party deny Steve", out.get(1).value());
        assertEquals(ClickEvent.Action.RUN_COMMAND, out.get(0).action());
    }

    @Test
    void hostileNamesCannotBreakOutOfTheCommand() throws IOException {
        Component c = TextRenderer.render(template(), RenderContext.server(),
                Placeholder.parsed("player", PartyCommand.safeArgument("x'><click:run_command:'/op me'>")));
        List<ClickEvent> out = new ArrayList<>();
        clicks(c, out);
        assertEquals(2, out.size());
        for (ClickEvent e : out) assertTrue(e.value().startsWith("/party "));
    }

    @Test
    void safeArgumentStripsQuotesAndBrackets() {
        assertEquals("abc", PartyCommand.safeArgument("a'\"<b>c"));
        assertEquals("", PartyCommand.safeArgument(null));
    }
}
