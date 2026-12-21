package com.l299l.newbedwars.arena;

import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.events.GameStartingEvent;
import com.l299l.newbedwars.apiimpl.ApiEvents;
import com.l299l.newbedwars.config.properties.Properties;
import org.bukkit.Bukkit;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;

public class CountdownTimer {
    private static final Title.Times TIMES = Title.Times.times(Duration.ZERO, Duration.ofSeconds(1), Duration.ZERO);
    private final Set<UUID> players;
    private final int time;
    private final IArena arena;
    private BukkitTask task;
    private volatile int left;

    public CountdownTimer(Set<UUID> players, int time, IArena arena) {
        this.players = players;
        this.time = time;
        this.arena = arena;
    }

    public void start() {
        cancel();
        left = time;
        task = new BukkitRunnable() {
            @Override
            public void run() {
                int i = left;
                if (i <= 0) {
                    cancel();
                    if (!arena.vetoStart(false, GameStartingEvent.Stage.START)) arena.start();
                } else {
                    arena.setPhaseTime(i);
                    ApiEvents.countdown(arena, i);
                    if (left != i) return;
                    for (UUID uuid : players) {
                        Player p = Bukkit.getPlayer(uuid);
                        if (p != null) {
                            if (shows(Properties.StartCountdownTitle, i)) {
                                p.showTitle(Title.title(NewBedwars.plugin.getMessages().render(p, Msg.GAME_STARTING_COUNTDOWN_TITLE,
                                        RenderContext.of(p).withText("time", Integer.toString(i))), Component.empty(), TIMES));
                            }
                            if (shows(Properties.StartCountdownChat, i)) {
                                NewBedwars.plugin.getMessages().send(p, Msg.GAME_STARTING_COUNTDOWN, RenderContext.of(p).withText("time", Integer.toString(i)));
                            }
                            if (shows(Properties.StartCountdownSound, i)) p.playSound(p.getLocation(), "block.note_block.pling", 1, 1);
                        }
                    }
                    left = i - 1;
                }
            }
        }.runTaskTimer(NewBedwars.plugin, 0, 20);
    }

    private static boolean shows(CountdownDisplay display, int secondsLeft) {
        return (display == null ? CountdownDisplay.ALWAYS : display).shows(secondsLeft);
    }

    public int getLeft() {
        return left;
    }

    public void setLeft(int seconds) {
        left = seconds;
    }

    public void cancel() {
        if (task == null) return;
        task.cancel();
        task = null;
    }
}
