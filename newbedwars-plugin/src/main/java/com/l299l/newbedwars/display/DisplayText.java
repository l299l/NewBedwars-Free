package com.l299l.newbedwars.display;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.placeholder.PapiText;
import com.l299l.newbedwars.placeholder.registry.PlaceholderRegistry;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.text.TextRenderer;
import com.l299l.newbedwars.text.Tokens;
import com.l299l.newbedwars.text.animation.Animations;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DisplayText {
    public static final String RIGHT = "{right}";
    private static final Pattern PAPI = Pattern.compile("%(viewer|killer|victim):([^%\\s]+)%|%[A-Za-z0-9.\\-]+_[^%\\s]*%");

    private DisplayText() {
    }

    public static Component render(String template, RenderContext ctx) {
        if (template == null || template.isEmpty()) return Component.empty();
        return TextRenderer.render(Animations.expand(lang(template, ctx.viewer())), ctx);
    }

    public static String lang(String text, Player viewer) {
        if (text == null || !text.contains("{lang:") && !text.contains("/lang:")) return text;
        NewBedwars plugin = NewBedwars.plugin;
        Messages messages = plugin == null ? null : plugin.getMessages();
        int n = text.length();
        StringBuilder out = new StringBuilder(n + 32);
        int i = 0;
        while (i < n) {
            char c = text.charAt(i);
            if ((c == '{' || c == '/') && text.startsWith("lang:", i + 1)) {
                char close = c == '{' ? '}' : '/';
                int start = i + 6;
                int j = start;
                while (j < n && (isNameChar(text.charAt(j)) || text.charAt(j) == '-')) j++;
                if (j > start && j < n && text.charAt(j) == close) {
                    String value = messages == null ? null : messages.rawText(viewer, null, text.substring(start, j));
                    out.append(value == null ? "" : value);
                    i = j + 1;
                    continue;
                }
            }
            out.append(c);
            i++;
        }
        return out.toString();
    }

    public static String[] splitRight(String line) {
        int at = line.indexOf(RIGHT);
        if (at < 0) return new String[]{line, null};
        return new String[]{line.substring(0, at), line.substring(at + RIGHT.length())};
    }

    public static Component join(List<Component> lines) {
        return Component.join(JoinConfiguration.newlines(), lines);
    }

    public static boolean isBlank(Component component) {
        return component == null || TextOut.plain(component).isBlank();
    }

    public static boolean anyEmptyPlaceholder(String template, RenderContext ctx) {
        String text = Animations.expand(lang(template, ctx.viewer()));
        if (text == null || text.isEmpty()) return false;
        PlaceholderRegistry registry = PlaceholderRegistry.get();
        int n = text.length();
        int i = 0;
        while (i < n) {
            char c = text.charAt(i);
            if (c == '/' || c == '{') {
                char close = c == '/' ? '/' : '}';
                int j = i + 1;
                while (j < n && isNameChar(text.charAt(j))) j++;
                if (j > i + 1 && j < n && text.charAt(j) == close) {
                    String name = text.substring(i + 1, j);
                    Object value = ctx.values().get(Tokens.canonical(name));
                    if (value == null) {
                        Optional<Object> resolved = registry.resolveValue(name, ctx);
                        value = resolved.orElse(null);
                    }
                    if (value instanceof Component component && isBlank(component)) return true;
                    if (value != null) {
                        i = j + 1;
                        continue;
                    }
                }
            }
            i++;
        }
        if (PapiText.isEnabled() && text.indexOf('%') >= 0) {
            Matcher matcher = PAPI.matcher(text);
            while (matcher.find()) {
                if (matcher.group(1) != null) continue;
                Player subject = ctx.subjectPlayer();
                String token = matcher.group();
                String resolved = PapiText.applyRaw(subject, token);
                if (resolved != null && (resolved.equals(token) || resolved.isBlank())) return true;
            }
        }
        return false;
    }

    private static boolean isNameChar(char c) {
        return c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9' || c == '_' || c == '.';
    }
}
