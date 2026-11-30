package com.l299l.newbedwars.testsupport;

import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.tablist.TablistRenderer;
import com.l299l.newbedwars.text.TextOut;
import org.bukkit.entity.Player;

import java.util.List;

public final class TabText {
    private TabText() {
    }

    public static String render(String template, Player viewer, IArena arena, Player target) {
        return TextOut.legacy(TablistRenderer.render(template, viewer, arena, target));
    }

    public static String join(List<String> lines, Player viewer, IArena arena, Player target) {
        return TextOut.legacy(TablistRenderer.join(lines, viewer, arena, target));
    }
}
