package com.l299l.newbedwars.scoreboard;

import com.l299l.newbedwars.text.TextEffect;

import java.util.List;

public record ScoreboardSave(boolean enabled, String title, TextEffect textEffect, List<String> lines, boolean hideNumbers) {
    public ScoreboardSave(boolean enabled, String title, TextEffect textEffect, List<String> lines) {
        this(enabled, title, textEffect, lines, true);
    }
}
