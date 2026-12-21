package com.l299l.newbedwars.scoreboard;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.events.ScoreboardUpdateEvent;
import com.l299l.newbedwars.apiimpl.ApiEvents;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.display.DisplayText;
import com.l299l.newbedwars.display.PlayerBoard;
import com.l299l.newbedwars.display.PlayerBoards;
import com.l299l.newbedwars.text.TextEffect;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.text.animation.ComponentAnimator;
import com.l299l.newbedwars.utils.ErrorOnce;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.util.ArrayList;
import java.util.Objects;
import java.util.List;

public class NScoreboard {
    public static final String HOLDER = "sidebar";
    private static final String OBJECTIVE_ID = "nbw";

    private final String name;
    private final IArena arena;
    private final Player player;
    private final PlayerBoard playerBoard;
    private final Scoreboard scoreboard;
    private final Objective objective;
    private final SidebarLines sidebar;
    private final ScoreboardManager scoreboardManager;
    private final ScoreboardSave save;
    private final BukkitTask task;
    private final BukkitTask effectTask;
    private final ComponentAnimator animator;
    private List<String> rendered;
    private Component baseTitle = Component.empty();
    private Component shownTitle;
    private Component titleOverride;
    private boolean killed;

    public NScoreboard(String name, ScoreboardSave save, ScoreboardManager scoreboardManager, IArena arena, Player player, PlayerBoard playerBoard) {
        this.name = name;
        this.save = save;
        this.scoreboardManager = scoreboardManager;
        this.arena = arena;
        this.player = player;
        this.playerBoard = playerBoard;
        this.scoreboard = playerBoard.scoreboard();
        Objective existing = scoreboard.getObjective(OBJECTIVE_ID);
        if (existing != null) existing.unregister();
        this.baseTitle = scoreboardManager.title(name, arena, player);
        this.objective = scoreboard.registerNewObjective(OBJECTIVE_ID, Criteria.DUMMY, baseTitle);
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        objective.numberFormat(save.hideNumbers() ? NumberFormat.blank() : null);
        this.sidebar = new SidebarLines(scoreboard, objective);
        TextEffect effect = save.textEffect();
        this.animator = effect == null || effect == TextEffect.NONE ? null : new ComponentAnimator(effect, baseTitle);
        long period = scoreboardManager.updatePeriod(save, player);
        task = new BukkitRunnable() {
            @Override
            public void run() {
                ErrorOnce.run(NewBedwars.plugin.getLogger(), "scoreboard update", name, NScoreboard.this::update);
            }
        }.runTaskTimer(NewBedwars.plugin, 0, period);
        effectTask = animator == null ? null : new BukkitRunnable() {
            @Override
            public void run() {
                if (titleOverride != null || killed) return;
                show(animator.next(baseTitle));
            }
        }.runTaskTimer(NewBedwars.plugin, 0, animator.period(2));
    }

    public void update() {
        if (killed) return;
        if (!player.isOnline()) {
            kill();
            return;
        }
        List<SidebarRow> rows = scoreboardManager.render(name, arena, player);
        if (rows == null) {
            kill();
            return;
        }
        baseTitle = scoreboardManager.title(name, arena, player);
        String titleText = TextOut.legacy(baseTitle);
        List<String> lineTexts = new ArrayList<>(rows.size());
        for (SidebarRow row : rows) lineTexts.add(legacy(row));
        List<String> draft = new ArrayList<>(lineTexts.size() + 1);
        draft.add(titleText);
        draft.addAll(lineTexts);
        if (draft.equals(rendered)) return;
        rendered = draft;
        List<Component> lefts = new ArrayList<>(rows.size());
        List<Component> rights = new ArrayList<>(rows.size());
        for (SidebarRow row : rows) {
            lefts.add(row.left());
            rights.add(row.right());
        }
        ScoreboardUpdateEvent event = ApiEvents.scoreboardUpdate(player, arena, name, baseTitle, lefts, rights);
        if (event == null) return;
        List<Component> eventLefts = event.getLineComponents();
        List<Component> eventRights = event.getRightComponents();
        List<SidebarRow> applied = new ArrayList<>(eventLefts.size());
        for (int i = 0; i < eventLefts.size(); i++) {
            applied.add(i < rows.size() && eventLefts.get(i).equals(lefts.get(i)) && Objects.equals(eventRights.get(i), rights.get(i))
                    ? rows.get(i) : new SidebarRow(eventLefts.get(i), eventRights.get(i)));
        }
        sidebar.apply(ScoreboardManager.fitRows(applied));
        if (!event.getTitleComponent().equals(baseTitle)) {
            titleOverride = event.getTitleComponent();
            show(titleOverride);
        } else {
            boolean wasOverridden = titleOverride != null;
            titleOverride = null;
            if (animator == null || wasOverridden || shownTitle == null) show(baseTitle);
        }
    }

    private static String legacy(SidebarRow row) {
        String left = TextOut.legacy(row.left());
        return row.right() == null ? left : left + DisplayText.RIGHT + TextOut.legacy(row.right());
    }

    private void show(Component title) {
        if (title.equals(shownTitle)) return;
        shownTitle = title;
        objective.displayName(title);
    }

    public void refresh() {
        rendered = null;
        update();
    }

    public void kill() {
        if (killed) return;
        killed = true;
        task.cancel();
        if (effectTask != null) effectTask.cancel();
        sidebar.clear();
        try {
            objective.unregister();
        } catch (IllegalStateException ignored) {
        }
        scoreboardManager.forget(this);
        PlayerBoards.release(player, HOLDER);
    }

    public String getId() {
        return OBJECTIVE_ID;
    }

    public String getName() {
        return name;
    }

    public IArena getArena() {
        return arena;
    }

    public Player getPlayer() {
        return player;
    }

    public Scoreboard getScoreboard() {
        return scoreboard;
    }

    public PlayerBoard getPlayerBoard() {
        return playerBoard;
    }

    public ScoreboardManager getScoreboardManager() {
        return scoreboardManager;
    }
}
