package com.l299l.newbedwars.bossbar;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.events.BossBarUpdateEvent;
import com.l299l.newbedwars.apiimpl.ApiEvents;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.text.animation.ComponentAnimator;
import com.l299l.newbedwars.text.TextEffect;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.text.TextRenderer;
import com.l299l.newbedwars.utils.ErrorOnce;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ManagedBossBar {
    static final long RESOLVE_INTERVAL_TICKS = 20;
    private static final char PERCENT_GUARD = '';

    private final String id;
    private final BossBarSave save;
    private final IArena arena;
    private final boolean perPlayer;
    private final BossBar shared;
    private final Map<UUID, Player> sharedPlayers = new LinkedHashMap<>();
    private final Map<UUID, Viewer> viewers = new LinkedHashMap<>();
    private final List<BukkitTask> tasks = new ArrayList<>();
    private BukkitTask effectTask;
    private int step;
    private BarColor color;
    private BarStyle style;
    private Component overrideShared;
    private long tick;
    private boolean visible = true;
    private boolean removed;

    ManagedBossBar(String id, BossBarSave save, IArena arena, boolean perPlayer) {
        this.id = id;
        this.save = save;
        this.arena = arena;
        this.perPlayer = perPlayer;
        this.color = save.getColor()[0];
        this.style = save.getStyle()[0];
        this.shared = perPlayer ? null : newBar(BossBarManager.render(save.getTexts()[0], arena, null));
    }

    private BossBar newBar(Component name) {
        return BossBar.bossBar(name, save.getProgress().compute(save.getValue(), arena),
                BossBarMapping.color(color), BossBarMapping.overlay(style));
    }

    void start() {
        showStep(0, true);
        if (save.isAnimated()) {
            tasks.add(new BukkitRunnable() {
                int i = 1;

                @Override
                public void run() {
                    final int step = i;
                    ErrorOnce.run(NewBedwars.plugin.getLogger(), "boss bar update", describe(), () -> showStep(step, false));
                    i++;
                    if (i == save.getTexts().length) i = 0;
                }
            }.runTaskTimer(NewBedwars.plugin, 0, 20L * save.getTime()));
        }
        if (save.getProgress() != ProgressMode.FIXED) {
            tasks.add(new BukkitRunnable() {
                @Override
                public void run() {
                    ErrorOnce.run(NewBedwars.plugin.getLogger(), "boss bar progress", describe(), () -> updateProgress());
                }
            }.runTaskTimer(NewBedwars.plugin, 20, 20));
        }
    }

    private String describe() {
        return arena == null ? id : id + "@" + arena.getArenaName();
    }

    public boolean isPerPlayer() {
        return perPlayer;
    }

    public BossBar getSharedBar() {
        return shared;
    }

    public List<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        if (shared != null) {
            sharedPlayers.values().removeIf(p -> !p.isOnline());
            players.addAll(sharedPlayers.values());
        } else {
            for (Viewer viewer : viewers.values()) players.add(viewer.player);
        }
        return players;
    }

    public void addPlayer(Player player) {
        if (removed || player == null) return;
        if (shared != null) {
            sharedPlayers.put(player.getUniqueId(), player);
            if (visible) player.showBossBar(shared);
            return;
        }
        if (viewers.containsKey(player.getUniqueId())) return;
        Viewer viewer = new Viewer(player);
        viewers.put(player.getUniqueId(), viewer);
        viewer.refresh(true);
        viewer.bar = BossBar.bossBar(viewer.title(), save.getProgress().compute(save.getValue(), arena),
                BossBarMapping.color(color), BossBarMapping.overlay(style));
        if (visible) player.showBossBar(viewer.bar);
    }

    public void removePlayer(Player player) {
        if (player == null) return;
        if (shared != null) {
            if (sharedPlayers.remove(player.getUniqueId()) != null) player.hideBossBar(shared);
            return;
        }
        Viewer viewer = viewers.remove(player.getUniqueId());
        if (viewer != null) viewer.discard();
    }

    public void setVisible(boolean visible) {
        if (this.visible == visible) return;
        this.visible = visible;
        if (shared != null) {
            for (Player player : sharedPlayers.values()) {
                if (visible) player.showBossBar(shared);
                else player.hideBossBar(shared);
            }
        }
        for (Viewer viewer : viewers.values()) {
            if (visible) viewer.player.showBossBar(viewer.bar);
            else viewer.player.hideBossBar(viewer.bar);
        }
    }

    void remove() {
        removed = true;
        for (BukkitTask task : tasks) task.cancel();
        tasks.clear();
        effectTask = null;
        for (Viewer viewer : viewers.values()) viewer.discard();
        viewers.clear();
        if (shared != null) {
            for (Player player : sharedPlayers.values()) player.hideBossBar(shared);
            sharedPlayers.clear();
        }
    }

    private void showStep(int i, boolean first) {
        if (removed) return;
        String template = save.getTexts()[i];
        BarColor stepColor = save.getColor()[i];
        BarStyle stepStyle = save.getStyle()[i];
        float progress = save.getProgress().compute(save.getValue(), arena);
        if (shared != null) {
            Component resolved = BossBarManager.render(template, arena, null);
            Component text = resolved;
            BarColor newColor = stepColor;
            BarStyle newStyle = stepStyle;
            BossBarUpdateEvent event = ApiEvents.bossBarUpdate(arena, id, null, resolved, stepColor, stepStyle);
            if (event == null) {
                if (!first) return;
            } else {
                text = event.getTextComponent();
                newColor = event.getColor();
                newStyle = event.getStyle();
            }
            step = i;
            color = newColor;
            style = newStyle;
            overrideShared = text.equals(resolved) ? null : text;
            stopEffect();
            shared.name(overrideShared != null ? overrideShared : resolved);
            shared.color(BossBarMapping.color(color));
            shared.overlay(BossBarMapping.overlay(style));
            shared.progress(progress);
            if (overrideShared == null) startEffect(template);
            return;
        }
        prune();
        step = i;
        color = stepColor;
        style = stepStyle;
        stopEffect();
        for (Viewer viewer : viewers.values()) {
            Component resolved = BossBarManager.render(template, arena, viewer.player);
            BossBarUpdateEvent event = ApiEvents.bossBarUpdate(arena, id, viewer.player, resolved, stepColor, stepStyle);
            BarColor viewerColor = stepColor;
            BarStyle viewerStyle = stepStyle;
            viewer.override = null;
            viewer.frozen = false;
            if (event == null) {
                if (!first && viewer.bar != null) viewer.frozen = true;
            } else {
                Component text = event.getTextComponent();
                if (!text.equals(resolved)) viewer.override = resolveChanged(text, viewer.player);
                viewerColor = event.getColor();
                viewerStyle = event.getStyle();
            }
            if (viewer.frozen) continue;
            viewer.reset();
            viewer.bar.name(viewer.title());
            viewer.bar.color(BossBarMapping.color(viewerColor));
            viewer.bar.overlay(BossBarMapping.overlay(viewerStyle));
            viewer.bar.progress(progress);
        }
        startEffect(template);
    }

    private Component resolveChanged(Component text, Player viewer) {
        if (TextOut.plain(text).indexOf('%') < 0) return text;
        return TextRenderer.render(TextOut.mini(text), BossBarManager.context(arena, viewer));
    }

    private void stopEffect() {
        if (effectTask == null) return;
        effectTask.cancel();
        tasks.remove(effectTask);
        effectTask = null;
    }

    private void updateProgress() {
        if (removed) return;
        float progress = save.getProgress().compute(save.getValue(), arena);
        if (shared != null) shared.progress(progress);
        for (Viewer viewer : viewers.values()) viewer.bar.progress(progress);
    }

    private void startEffect(String template) {
        TextEffect effect = save.getEffects()[step];
        ComponentAnimator probe = new ComponentAnimator(effect, Component.empty());
        long period = probe.period(1);
        long delay = probe.effect() == TextEffect.NONE ? 20 : 0;
        BukkitRunnable runnable;
        if (shared != null) {
            ComponentAnimator animator = new ComponentAnimator(effect, BossBarManager.render(template, arena, null));
            runnable = new BukkitRunnable() {
                @Override
                public void run() {
                    Component base = BossBarManager.render(template, arena, null);
                    shared.name(animate(animator, base));
                }
            };
        } else {
            runnable = new BukkitRunnable() {
                @Override
                public void run() {
                    tick += period;
                    prune();
                    for (Viewer viewer : viewers.values()) {
                        viewer.refresh(false);
                        viewer.bar.name(viewer.title());
                    }
                }
            };
        }
        effectTask = runnable.runTaskTimer(NewBedwars.plugin, delay, period);
        tasks.add(effectTask);
    }

    private static Component animate(ComponentAnimator animator, Component base) {
        if (animator.effect() == TextEffect.NONE) return base;
        return animator.next(base);
    }

    private void prune() {
        Iterator<Viewer> it = viewers.values().iterator();
        while (it.hasNext()) {
            Viewer viewer = it.next();
            if (!viewer.player.isOnline()) {
                it.remove();
                viewer.discard();
            }
        }
    }

    private final class Viewer {
        final Player player;
        BossBar bar;
        ComponentAnimator animator;
        Component base;
        Component override;
        boolean frozen;
        long baseTick = Long.MIN_VALUE;
        int baseStep = -1;

        Viewer(Player player) {
            this.player = player;
        }

        void reset() {
            baseTick = Long.MIN_VALUE;
            animator = null;
            refresh(true);
        }

        void refresh(boolean force) {
            if (frozen) return;
            if (!force && base != null && baseStep == step && tick - baseTick < RESOLVE_INTERVAL_TICKS) return;
            if (override != null) {
                base = override;
            } else {
                base = BossBarManager.render(save.getTexts()[step], arena, player);
            }
            baseTick = tick;
            baseStep = step;
        }

        Component title() {
            TextEffect effect = save.getEffects()[step];
            if (frozen || override != null || effect == TextEffect.NONE) return base;
            if (animator == null) animator = new ComponentAnimator(effect, base);
            return animate(animator, base);
        }

        void discard() {
            if (bar == null) return;
            player.hideBossBar(bar);
        }
    }
}
