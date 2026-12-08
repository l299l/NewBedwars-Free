package com.l299l.newbedwars.text.animation;

import java.util.List;

public record Animation(String name, int interval, List<String> frames) {
    public Animation {
        interval = Math.max(1, interval);
        frames = List.copyOf(frames);
    }

    public String frameAt(long tick) {
        if (frames.isEmpty()) return "";
        return frames.get((int) ((tick / interval) % frames.size()));
    }
}
