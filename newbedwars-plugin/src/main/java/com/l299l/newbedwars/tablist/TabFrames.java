package com.l299l.newbedwars.tablist;

import java.util.List;

public record TabFrames(List<List<String>> frames, int interval) {
    public TabFrames {
        interval = Math.max(1, interval);
        frames = List.copyOf(frames);
    }

    public List<String> at(long tick) {
        if (frames.isEmpty()) return List.of();
        return frames.get((int) ((tick / interval) % frames.size()));
    }
}
