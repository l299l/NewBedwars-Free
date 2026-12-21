package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.utils.SafeRead;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.text.PlaceholderResolver;
import com.l299l.newbedwars.api.text.PlaceholderScope;
import com.l299l.newbedwars.api.text.TextService;
import com.l299l.newbedwars.apiimpl.adapter.AddonGuard;
import com.l299l.newbedwars.apiimpl.adapter.ApiRegistrations;
import com.l299l.newbedwars.apiimpl.adapter.ApiRegistrations.Kind;
import com.l299l.newbedwars.utils.MainThread;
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

import java.util.Map;

public final class ApiText implements TextService {
    private final ApiRegistrations registrations;
    private final ApiMessages messages;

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
        return SafeRead.retry(() -> TextRenderer.render(template, context(viewer)), Component.empty());
    }

    @Override
    public Component message(Player viewer, String key, Map<String, Component> values) {
        return SafeRead.retry(() -> buildMessage(viewer, key, values), Component.empty());
    }

    private Component buildMessage(Player viewer, String key, Map<String, Component> values) {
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
        MainThread.require("TextService.registerPlaceholder");
        if (owner == null) throw new IllegalArgumentException("owner is null");
        if (scope == null || resolver == null) throw new IllegalArgumentException("scope and resolver are required");
        com.l299l.newbedwars.placeholder.registry.PlaceholderScope mapped =
                com.l299l.newbedwars.placeholder.registry.PlaceholderScope.valueOf(scope.name());
        PlaceholderRegistry.get().register(owner, name, mapped, ctx -> {
            Player player = ctx.subjectPlayer() != null ? ctx.subjectPlayer() : ctx.viewer();
            IArena arena = ctx.arena();
            Team team = ctx.team();
            if (team == null && arena != null && player != null) team = arena.getTeam(player);
            final Team resolvedTeam = team;
            return AddonGuard.call(owner, "placeholder " + name,
                    () -> resolver.resolve(player, arena == null ? null : new ApiArena(arena),
                            resolvedTeam == null ? null : new ApiTeam(resolvedTeam)), null);
        });
        registrations.add(owner, Kind.PLACEHOLDER, name, () -> PlaceholderRegistry.get().unregister(owner, name));
    }

    @Override
    public boolean unregisterPlaceholder(Plugin owner, String name) {
        MainThread.require("TextService.unregisterPlaceholder");
        MainThread.require("unregisterPlaceholder");
        return registrations.release(owner, Kind.PLACEHOLDER, name);
    }

    @Override
    public void registerLanguage(Plugin owner, String code, Map<String, String> texts) {
        MainThread.require("TextService.registerLanguage");
        String lang = code == null ? null : Languages.resolve(code);
        if (lang == null) throw new IllegalArgumentException("unknown language " + code + " (use "
                + String.join(", ", Languages.codes()) + ")");
        messages.merge(owner, lang, texts);
        if (!registrations.has(owner, Kind.MESSAGES, lang)) {
            registrations.add(owner, Kind.MESSAGES, lang, () -> messages.release(owner, lang));
        }
    }
}
