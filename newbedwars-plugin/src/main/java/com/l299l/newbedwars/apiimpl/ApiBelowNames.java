package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.utils.MainThread;
import com.l299l.newbedwars.api.display.BelowNameService;
import com.l299l.newbedwars.apiimpl.adapter.ApiRegistrations;
import com.l299l.newbedwars.display.AddonDisplay;
import com.l299l.newbedwars.text.TextParser;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.HashSet;
import java.util.Set;

public final class ApiBelowNames implements BelowNameService {
    private final ApiRegistrations registrations;
    private final Set<Plugin> tracked = new HashSet<>();

    public ApiBelowNames(ApiRegistrations registrations) {
        this.registrations = registrations;
    }

    @Override
    public void setText(Plugin owner, Player target, Component text) {
        MainThread.require("BelowNameService.setText");
        if (owner == null) throw new IllegalArgumentException("owner is null");
        if (target == null) throw new IllegalArgumentException("target is null");
        if (text == null) {
            AddonDisplay.get().clearBelow(owner, target.getUniqueId());
            return;
        }
        ApiNametags.track(registrations, tracked, owner);
        AddonDisplay.get().setBelow(owner, target.getUniqueId(), text);
    }

    @Override
    public void setText(Plugin owner, Player target, String text) {
        MainThread.require("BelowNameService.setText");
        setText(owner, target, text == null ? null : TextParser.parse(text));
    }

    @Override
    public void clear(Plugin owner, Player target) {
        MainThread.require("BelowNameService.clear");
        if (owner == null) throw new IllegalArgumentException("owner is null");
        if (target == null) throw new IllegalArgumentException("target is null");
        AddonDisplay.get().clearBelow(owner, target.getUniqueId());
    }
}
