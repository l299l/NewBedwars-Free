package com.l299l.newbedwars.bossbar;

import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;

import java.util.Locale;

public enum ProgressMode {
    FIXED,
    PHASE,
    COUNTDOWN,
    WAITING;

    public static ProgressMode parse(String value) {
        if (value == null) return FIXED;
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public float compute(double fixedValue, IArena arena) {
        if (this == FIXED || arena == null) return clamp(fixedValue);
        return switch (this) {
            case PHASE -> {
                int total = arena.getPhaseDuration();
                yield total <= 0 ? 1f : clamp((double) arena.getPhaseTime() / total);
            }
            case COUNTDOWN -> {
                int total = arena.getWaitingTime();
                yield arena.status() != GameStatus.starting || total <= 0 ? 1f : clamp((double) arena.getPhaseTime() / total);
            }
            case WAITING -> {
                int min = arena.getMinPlayers();
                yield min <= 0 ? 1f : clamp((double) arena.getActivePlayerCount() / min);
            }
            default -> clamp(fixedValue);
        };
    }

    static float clamp(double value) {
        if (Double.isNaN(value)) return 0f;
        return (float) Math.max(0, Math.min(1, value));
    }
}
