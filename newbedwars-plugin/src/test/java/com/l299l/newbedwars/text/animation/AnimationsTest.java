package com.l299l.newbedwars.text.animation;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AnimationsTest {
    private final AtomicLong tick = new AtomicLong();

    @AfterEach
    void tearDown() {
        Animations.reset();
    }

    private void load(String yaml) {
        Animations.load(YamlConfiguration.loadConfiguration(new StringReader(yaml)), null);
        Animations.use(Map.of(), tick::get);
        Animations.load(YamlConfiguration.loadConfiguration(new StringReader(yaml)), null);
    }

    @Test
    void framesAdvanceEveryIntervalTicksAndWrap() {
        load("""
                Animations:
                  Shine:
                    Interval: 4
                    Frames: ["a", "b", "c"]
                """);
        Animation shine = Animations.find("SHINE");
        assertEquals("a", shine.frameAt(0));
        assertEquals("a", shine.frameAt(3));
        assertEquals("b", shine.frameAt(4));
        assertEquals("c", shine.frameAt(8));
        assertEquals("a", shine.frameAt(12));
    }

    @Test
    void expandReplacesTheTagWithTheCurrentFrameFromTheSharedClock() {
        load("""
                Animations:
                  Wave:
                    Interval: 2
                    Frames: ["<red>x", "<blue>y"]
                """);
        assertEquals("[<red>x]", Animations.expand("[{anim:wave}]"));
        tick.set(2);
        assertEquals("[<blue>y]", Animations.expand("[{anim:Wave}]"));
        assertEquals("{anim:nope}", Animations.expand("{anim:nope}"));
        assertEquals("plain", Animations.expand("plain"));
    }

    @Test
    void shortestIntervalLooksAtEveryTagInTheText() {
        load("""
                Animations:
                  Fast:
                    Interval: 3
                    Frames: ["a"]
                  Slow:
                    Interval: 20
                    Frames: ["b"]
                """);
        assertEquals(3, Animations.shortestInterval("{anim:slow} {anim:fast}"));
        assertEquals(20, Animations.shortestInterval("{anim:slow}"));
        assertEquals(0, Animations.shortestInterval("{anim:missing}"));
        assertEquals(0, Animations.shortestInterval("none"));
    }

    @Test
    void invalidEntriesAreSkipped() {
        load("""
                Animations:
                  NoFrames:
                    Interval: 5
                  NotASection: 3
                  Ok:
                    Frames: ["z"]
                """);
        assertNull(Animations.find("noframes"));
        assertNull(Animations.find("notasection"));
        assertEquals(10, Animations.find("ok").interval());
    }
}
