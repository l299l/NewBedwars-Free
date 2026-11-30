package com.l299l.newbedwars.scoreboard;

import com.l299l.newbedwars.display.DisplayText;
import net.kyori.adventure.text.Component;

public record SidebarRow(Component left, Component right) {
    public static final SidebarRow BLANK = new SidebarRow(Component.empty(), null);

    public SidebarRow {
        left = left == null ? Component.empty() : left;
    }

    public boolean blank() {
        return DisplayText.isBlank(left) && right == null;
    }
}
