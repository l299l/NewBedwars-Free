package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.utils.MainThread;
import com.l299l.newbedwars.api.display.NametagService;
import com.l299l.newbedwars.apiimpl.adapter.ApiRegistrations;
import com.l299l.newbedwars.display.AddonDisplay;
import com.l299l.newbedwars.text.TextParser;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.HashSet;
import java.util.Set;

public final class ApiNametags implements NametagService {
    private final ApiRegistrations registrations;
    private final Set<Plugin> tracked = new HashSet<>();

    public ApiNametags(ApiRegistrations registrations) {
        this.registrations = registrations;
    }

    static synchronized void track(ApiRegistrations registrations, Set<Plugin> tracked, Plugin owner) {
        if (tracked.add(owner)) {
            registrations.add(owner, () -> {
                synchronized (ApiNametags.class) {
                    tracked.remove(owner);
                }
                AddonDisplay.get().clearOwner(owner);
            });
        }
    }

    private static void check(Plugin owner, Player target) {
        if (owner == null) throw new IllegalArgumentException("owner is null");
        if (target == null) throw new IllegalArgumentException("target is null");
    }

    @Override
    public void setPrefix(Plugin owner, Player target, Component prefix) {
        MainThread.require("NametagService.setPrefix");
        check(owner, target);
        track(registrations, tracked, owner);
        AddonDisplay.get().setPrefix(owner, target.getUniqueId(), prefix);
    }

    @Override
    public void setPrefix(Plugin owner, Player target, String prefix) {
        MainThread.require("NametagService.setPrefix");
        setPrefix(owner, target, prefix == null ? null : TextParser.parse(prefix));
    }

    @Override
    public void setSuffix(Plugin owner, Player target, Component suffix) {
        MainThread.require("NametagService.setSuffix");
        check(owner, target);
        track(registrations, tracked, owner);
        AddonDisplay.get().setSuffix(owner, target.getUniqueId(), suffix);
    }

    @Override
    public void setSuffix(Plugin owner, Player target, String suffix) {
        MainThread.require("NametagService.setSuffix");
        setSuffix(owner, target, suffix == null ? null : TextParser.parse(suffix));
    }

    @Override
    public void clear(Plugin owner, Player target) {
        MainThread.require("NametagService.clear");
        check(owner, target);
        AddonDisplay.get().clearTag(owner, target.getUniqueId());
    }
}
