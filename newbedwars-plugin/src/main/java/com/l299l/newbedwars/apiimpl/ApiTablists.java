package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.utils.SafeRead;
import com.l299l.newbedwars.utils.MainThread;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.tablist.TablistService;
import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.apiimpl.adapter.ApiRegistrations;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.tablist.TablistManager;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ApiTablists implements TablistService {
    private final ApiRegistrations registrations;
    private final Set<Plugin> tracked = new HashSet<>();

    public ApiTablists(ApiRegistrations registrations) {
        this.registrations = registrations;
    }

    private static TablistManager manager() {
        return NewBedwars.plugin == null ? null : NewBedwars.plugin.getTablistManager();
    }

    @Override
    public boolean isEnabled() {
        return Properties.TablistEnabled;
    }

    @Override
    public List<String> getLayouts() {
        TablistManager manager = manager();
        if (manager == null) return List.of();
        List<String> ids = SafeRead.copy(manager.getConfig().layouts().keySet());
        ids.sort(Comparator.naturalOrder());
        return ids;
    }

    @Override
    public String getDefaultLayout() {
        return Properties.DefaultTablist;
    }

    @Override
    public String getEffectiveLayout(ArenaView arena) {
        TablistManager manager = manager();
        String own = arena == null ? null : arena.getTablist();
        if (manager != null) return manager.effectiveLayoutId(own);
        return own == null || own.isBlank() ? Properties.DefaultTablist : own;
    }

    @Override
    public boolean isLobbyEnabled() {
        TablistManager manager = manager();
        return manager != null && manager.getConfig().isLobbyEnabled();
    }

    private void track(Plugin owner) {
        boolean first;
        synchronized (tracked) {
            first = tracked.add(owner);
        }
        if (first) {
            registrations.add(owner, () -> {
                synchronized (tracked) {
                    tracked.remove(owner);
                }
                TablistManager manager = manager();
                if (manager != null) manager.releaseOwner(owner);
            });
        }
    }

    @Override
    public void setPlayerLayout(Plugin owner, Player player, String layoutId) {
        MainThread.require("TablistService.setPlayerLayout");
        if (owner == null) throw new IllegalArgumentException("owner is null");
        if (player == null) throw new IllegalArgumentException("player is null");
        TablistManager manager = manager();
        if (manager == null) throw new IllegalArgumentException("there is no tab list layout " + layoutId);
        manager.setOverride(owner, player, layoutId);
        track(owner);
    }

    @Override
    public void clearPlayerLayout(Plugin owner, Player player) {
        MainThread.require("TablistService.clearPlayerLayout");
        if (owner == null) throw new IllegalArgumentException("owner is null");
        TablistManager manager = manager();
        if (player != null && manager != null) manager.clearOverride(owner, player);
    }

    @Override
    public void refresh(Player player) {
        MainThread.require("TablistService.refresh");
        TablistManager manager = manager();
        if (player != null && manager != null) manager.refresh(player);
    }

    @Override
    public void refresh(ArenaView arena) {
        MainThread.require("TablistService.refresh");
        TablistManager manager = manager();
        IArena internal = arena == null ? null : ArenaRegistry.byName(arena.getName());
        if (manager != null && internal != null) manager.refresh(internal);
    }
}
