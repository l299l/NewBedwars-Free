package com.l299l.newbedwars.bossbar;

import com.l299l.newbedwars.text.TextEffect;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;

public class BossBarSave {
    private final boolean animated;
    private final boolean enabled;
    private final String[] texts;
    private final BarColor[] color;
    private final int time;
    private final BarStyle[] style;
    private final TextEffect[] effects;
    private final BarAction action;
    private final ProgressMode progress;
    private final double value;

    public BossBarSave(boolean enabled, String[] texts, BarColor[] color, int time, BarStyle[] style, TextEffect[] effects, BarAction action) {
        this(enabled, texts, color, time, style, effects, action, ProgressMode.FIXED, 1.0);
    }

    public BossBarSave(boolean enabled, String[] texts, BarColor[] color, int time, BarStyle[] style, TextEffect[] effects, BarAction action,
                       ProgressMode progress, double value) {
        this.enabled = enabled;
        this.texts = texts;
        this.progress = progress == null ? ProgressMode.FIXED : progress;
        this.value = value;
        this.color = color;
        this.time = time;
        this.style = style;
        this.effects = effects;
        this.action = action;
        animated = texts.length > 1 && time > 0;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isAnimated() {
        return animated;
    }

    public String[] getTexts() {
        return texts;
    }

    public BarColor[] getColor() {
        return color;
    }

    public int getTime() {
        return time;
    }

    public BarStyle[] getStyle() {
        return style;
    }

    public TextEffect[] getEffects() {
        return effects;
    }

    public BarAction getAction() {
        return action;
    }

    public ProgressMode getProgress() {
        return progress;
    }

    public double getValue() {
        return value;
    }
}
