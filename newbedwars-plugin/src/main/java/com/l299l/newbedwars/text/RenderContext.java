package com.l299l.newbedwars.text;

import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.placeholder.MessageContext;
import com.l299l.newbedwars.placeholder.PapiText;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;

public record RenderContext(Player viewer, boolean aboutViewer, Player subject, Map<String, Player> targets, IArena arena,
                            Team team, Map<String, Component> values, String language) {
    public RenderContext {
        targets = targets == null ? Map.of() : Map.copyOf(targets);
        values = values == null ? Map.of() : Map.copyOf(values);
    }

    public static RenderContext of(Player viewer) {
        return new RenderContext(viewer, true, null, Map.of(), null, null, Map.of(), null);
    }

    public static RenderContext about(Player viewer, Player subject) {
        return new RenderContext(viewer, false, subject, Map.of(), null, null, Map.of(), null);
    }

    public static RenderContext named(Player viewer, String name) {
        boolean lookUp = PapiText.isEnabled() && name != null && !name.isEmpty();
        return about(viewer, lookUp ? Bukkit.getPlayerExact(name) : null);
    }

    public static RenderContext kill(Player viewer, Player victim, Player killer) {
        Map<String, Player> targets = new HashMap<>();
        if (victim != null) targets.put("victim", victim);
        if (killer != null) targets.put("killer", killer);
        return new RenderContext(viewer, false, victim, targets, null, null, Map.of(), null);
    }

    public static RenderContext server() {
        return new RenderContext(null, false, null, Map.of(), null, null, Map.of(), null);
    }

    public static RenderContext from(MessageContext ctx, Player viewer) {
        return new RenderContext(viewer, ctx.aboutViewer(), ctx.subject(), ctx.targets(), null, null, Map.of(), null);
    }

    public Player subjectPlayer() {
        return aboutViewer ? viewer : subject;
    }

    public boolean serverWide() {
        return viewer == null && subject == null;
    }

    public RenderContext arena(IArena arena) {
        return new RenderContext(viewer, aboutViewer, subject, targets, arena, team, values, language);
    }

    public RenderContext team(Team team) {
        return new RenderContext(viewer, aboutViewer, subject, targets, arena, team, values, language);
    }

    public RenderContext language(String language) {
        return new RenderContext(viewer, aboutViewer, subject, targets, arena, team, values, language);
    }

    public RenderContext with(String name, Component value) {
        Map<String, Component> copy = new HashMap<>(values);
        copy.put(Tokens.canonical(name), value == null ? Component.empty() : value);
        return new RenderContext(viewer, aboutViewer, subject, targets, arena, team, copy, language);
    }

    public RenderContext with(String name, String trustedText) {
        return with(name, TextParser.parse(trustedText));
    }

    public RenderContext withText(String name, String untrustedPlain) {
        return with(name, untrustedPlain == null || untrustedPlain.isEmpty() ? Component.empty() : Component.text(untrustedPlain));
    }

    public RenderContext with(String name, Number value) {
        return with(name, Component.text(String.valueOf(value)));
    }

    public RenderContext withReplacements(Map<String, String> replacements) {
        Map<String, Component> copy = new HashMap<>(values);
        for (Map.Entry<String, String> e : replacements.entrySet()) {
            String key = e.getKey();
            if (key.length() > 2 && (key.charAt(0) == '/' && key.charAt(key.length() - 1) == '/'
                    || key.charAt(0) == '{' && key.charAt(key.length() - 1) == '}')) {
                key = key.substring(1, key.length() - 1);
            }
            copy.put(Tokens.canonical(key), TextParser.parse(e.getValue()));
        }
        return new RenderContext(viewer, aboutViewer, subject, targets, arena, team, copy, language);
    }
}
