package com.l299l.newbedwars.utils.holograms;

import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextRenderer;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class Hologram {
    public static final double ARMOR_STAND_NAME_CENTER = 2.375;
    public static final double MARKER_NAME_CENTER = 0.4;
    private static final double LINE_STEP = 0.3;
    private static final double BASE_STEP = 0.5;
    private static final int LINE_WIDTH = 4000;

    private final TextDisplay display;
    private final String text;
    private final List<String> lines;
    private Component shown;

    public Hologram(String text, Location location, Map<String, String> replacements) {
        this(text, location, replacements, ARMOR_STAND_NAME_CENTER);
    }

    public Hologram(String text, Location location, Map<String, String> replacements, double nameCenter) {
        this.text = text == null ? "" : text;
        this.lines = splitLines(this.text);
        Location at = location.clone().add(0, BASE_STEP + LINE_STEP * Math.max(0, lines.size() - 1) + nameCenter, 0);
        Component initial = render(replacements);
        display = location.getWorld().spawn(at, TextDisplay.class, d -> {
            d.setPersistent(false);
            d.setBillboard(Display.Billboard.CENTER);
            d.setSeeThrough(true);
            d.setShadowed(false);
            d.setLineWidth(LINE_WIDTH);
            d.setGravity(false);
            d.text(initial);
        });
        shown = initial;
    }

    public static List<String> splitLines(String text) {
        List<String> lines = new ArrayList<>();
        for (String line : text.split(";|\n")) lines.add(line);
        return lines;
    }

    public List<String> getLines() {
        return Collections.unmodifiableList(lines);
    }

    private Component render(Map<String, String> replacements) {
        RenderContext ctx = RenderContext.server();
        if (replacements != null && !replacements.isEmpty()) ctx = ctx.withReplacements(replacements);
        Component out = Component.empty();
        boolean first = true;
        for (String line : lines) {
            if (!first) out = out.append(Component.newline());
            out = out.append(TextRenderer.render(line, ctx));
            first = false;
        }
        return out;
    }

    public void remove() {
        display.remove();
    }

    public void reload() {
        reload(null);
    }

    public void reload(Map<String, String> replacements) {
        Component next = render(replacements);
        if (next.equals(shown)) return;
        shown = next;
        display.text(next);
    }

    public boolean isValid() {
        return display.isValid();
    }

    public TextDisplay getDisplay() {
        return display;
    }

    public String getTemplate() {
        return text;
    }
}
