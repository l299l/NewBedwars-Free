package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.text.PlaceholderResolver;
import com.l299l.newbedwars.api.text.PlaceholderScope;
import com.l299l.newbedwars.api.text.TextService;
import com.l299l.newbedwars.apiimpl.adapter.ApiRegistrations;
import com.l299l.newbedwars.apiimpl.view.ApiArena;
import com.l299l.newbedwars.apiimpl.view.ApiTeam;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.config.Languages;
import com.l299l.newbedwars.config.MessageChannel;
import com.l299l.newbedwars.placeholder.registry.PlaceholderRegistry;
import com.l299l.newbedwars.player.PlayerManager;
import com.l299l.newbedwars.player.PlayerProfile;
import com.l299l.newbedwars.tablist.TablistRenderer;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.text.TextParser;
import com.l299l.newbedwars.text.TextRenderer;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class ApiText implements TextService {
    private final ApiRegistrations registrations;
    private final ApiMessages messages;
    private final Set<Plugin> trackedPlaceholders = new HashSet<>();

    public ApiText(ApiRegistrations registrations, ApiMessages messages) {
        this.registrations = registrations;
        this.messages = messages;
    }

    @Override
    public Component parse(String text) {
        return TextParser.parse(text);
    }

    private static RenderContext context(Player viewer) {
        if (viewer == null) return RenderContext.server();
        IArena arena = ArenaRegistry.byWorld(viewer.getWorld());
        boolean member = arena != null && (arena.isPlayerInArena(viewer) || arena.getSpectators().contains(viewer));
        return TablistRenderer.context(viewer, member ? arena : null, viewer);
    }

    @Override
    public Component render(Player viewer, String template) {
        return TextRenderer.render(template, context(viewer));
    }

    @Override
    public Component message(Player viewer, String key, Map<String, Component> values) {
        if (key == null) return Component.empty();
        RenderContext ctx = context(viewer);
        if (values != null) {
            for (Map.Entry<String, Component> e : values.entrySet()) {
                if (e.getKey() != null) ctx = ctx.with(strip(e.getKey()), e.getValue());
            }
        }
        String addon = messages.find(languageOf(viewer), key);
        if (addon != null) return TextRenderer.render(MessageChannel.parse(addon).body(), ctx);
        return NewBedwars.plugin.getMessages().render(viewer, key, ctx);
    }

    static String languageOf(Player player) {
        PlayerManager pm = NewBedwars.plugin.getPlayerManager();
        PlayerProfile profile = player == null || pm == null ? null : pm.getPlayer(player.getUniqueId());
        return profile == null || profile.language() == null ? Languages.defaultCode() : profile.language();
    }

    private static String strip(String name) {
        if (name.length() > 2 && (name.charAt(0) == '/' && name.charAt(name.length() - 1) == '/'
                || name.charAt(0) == '{' && name.charAt(name.length() - 1) == '}')) {
            return name.substring(1, name.length() - 1);
        }
        return name;
    }

    @Override
    public String legacy(Component component) {
        return component == null ? "" : TextOut.legacy(component);
    }

    @Override
    public String plain(Component component) {
        return component == null ? "" : TextOut.plain(component);
    }

    @Override
    public void registerPlaceholder(Plugin owner, String name, PlaceholderScope scope, PlaceholderResolver resolver) {
        if (owner == null) throw new IllegalArgumentException("owner is null");
        if (scope == null || resolver == null) throw new IllegalArgumentException("scope and resolver are required");
        com.l299l.newbedwars.placeholder.registry.PlaceholderScope mapped =
                com.l299l.newbedwars.placeholder.registry.PlaceholderScope.valueOf(scope.name());
        PlaceholderRegistry.get().register(owner, name, mapped, ctx -> {
            Player player = ctx.subjectPlayer() != null ? ctx.subjectPlayer() : ctx.viewer();
            IArena arena = ctx.arena();
            Team team = ctx.team();
            if (team == null && arena != null && player != null) team = arena.getTeam(player);
            return resolver.resolve(player, arena == null ? null : new ApiArena(arena), team == null ? null : new ApiTeam(team));
        });
        boolean first;
        synchronized (trackedPlaceholders) {
            first = trackedPlaceholders.add(owner);
        }
        if (first) {
            registrations.add(owner, () -> {
                synchronized (trackedPlaceholders) {
                    trackedPlaceholders.remove(owner);
                }
                PlaceholderRegistry.get().unregisterAll(owner);
            });
        }
    }

    @Override
    public void registerLanguage(Plugin owner, String code, Map<String, String> texts) {
        String lang = code == null ? null : Languages.resolve(code);
        if (lang == null) throw new IllegalArgumentException("unknown language " + code + " (use "
                + String.join(", ", Languages.codes()) + ")");
        messages.merge(owner, lang, texts);
        registrations.add(owner, () -> messages.release(owner));
    }
}
