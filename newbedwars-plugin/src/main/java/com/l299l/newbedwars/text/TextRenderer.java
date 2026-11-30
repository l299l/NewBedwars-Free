package com.l299l.newbedwars.text;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.placeholder.PapiText;
import com.l299l.newbedwars.placeholder.registry.PlaceholderRegistry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TextRenderer {
    private static final String LANG_PREFIX = "lang:";
    private static final Pattern PAPI = Pattern.compile("%(viewer|killer|victim):([^%\\s]+)%|%[A-Za-z0-9.\\-]+_[^%\\s]*%");
    private static final MiniMessage ESCAPER = MiniMessage.miniMessage();

    private static volatile boolean miniMessageInPlaceholders = true;

    private TextRenderer() {
    }

    public static void miniMessageInPlaceholders(boolean enabled) {
        miniMessageInPlaceholders = enabled;
    }

    public static boolean miniMessageInPlaceholders() {
        return miniMessageInPlaceholders;
    }

    public static Component render(MessageKey key, RenderContext ctx) {
        return render(rawText(ctx, key.name()), ctx);
    }

    public static String renderLegacy(String template, RenderContext ctx) {
        return TextOut.legacy(render(template, ctx));
    }

    public static Component render(String template, RenderContext ctx) {
        return render(template, ctx, new TagResolver[0]);
    }

    public static Component render(String template, RenderContext ctx, TagResolver... extra) {
        if (template == null || template.isEmpty()) return Component.empty();
        if (!needsWork(template)) return Component.text(template);
        String text = expandLang(template, ctx);
        List<TagResolver> resolvers = new ArrayList<>(List.of(extra));
        text = ownPlaceholders(text, ctx, resolvers);
        text = papi(text, ctx);
        return resolvers.isEmpty() ? TextParser.parse(text) : TextParser.parse(text, resolvers.toArray(new TagResolver[0]));
    }

    private static boolean needsWork(String s) {
        for (int i = 0; i < s.length(); i++) {
            switch (s.charAt(i)) {
                case '/', '{', '%', '<', '&', '§', '#' -> {
                    return true;
                }
                default -> {
                }
            }
        }
        return false;
    }

    private static String rawText(RenderContext ctx, String key) {
        NewBedwars plugin = NewBedwars.plugin;
        Messages messages = plugin == null ? null : plugin.getMessages();
        if (messages == null) return "";
        String value = messages.rawText(ctx.viewer(), ctx.language(), key);
        return value == null ? "" : value;
    }

    private static String expandLang(String text, RenderContext ctx) {
        if (!text.contains("{lang:") && !text.contains("/lang:")) return text;
        int n = text.length();
        StringBuilder out = new StringBuilder(n + 32);
        int i = 0;
        while (i < n) {
            char c = text.charAt(i);
            if ((c == '{' || c == '/') && text.startsWith(LANG_PREFIX, i + 1)) {
                char close = c == '{' ? '}' : '/';
                int start = i + 1 + LANG_PREFIX.length();
                int j = start;
                while (j < n && isKeyChar(text.charAt(j))) j++;
                if (j > start && j < n && text.charAt(j) == close) {
                    out.append(rawText(ctx, text.substring(start, j)));
                    i = j + 1;
                    continue;
                }
            }
            out.append(c);
            i++;
        }
        return out.toString();
    }

    private static String ownPlaceholders(String text, RenderContext ctx, List<TagResolver> resolvers) {
        if (text.indexOf('/') < 0 && text.indexOf('{') < 0) return text;
        PlaceholderRegistry registry = PlaceholderRegistry.get();
        Map<String, Component> values = ctx.values();
        int n = text.length();
        StringBuilder out = new StringBuilder(n + 16);
        int i = 0;
        while (i < n) {
            char c = text.charAt(i);
            if (c == '/' || c == '{') {
                char close = c == '/' ? '/' : '}';
                int j = i + 1;
                while (j < n && isNameChar(text.charAt(j))) j++;
                if (j > i + 1 && j < n && text.charAt(j) == close) {
                    String name = text.substring(i + 1, j);
                    Object value = values.get(Tokens.canonical(name));
                    if (value == null) {
                        Optional<Object> resolved = registry.resolveValue(name, ctx);
                        value = resolved.orElse(null);
                    }
                    if (value != null) {
                        if (value instanceof TextColor color) {
                            out.append('<').append(colorTag(color)).append('>');
                        } else {
                            String tag = "nbwv_" + resolvers.size();
                            resolvers.add(Placeholder.component(tag, (Component) value));
                            out.append('<').append(tag).append('>');
                        }
                        i = j + 1;
                        continue;
                    }
                }
            }
            out.append(c);
            i++;
        }
        return out.toString();
    }

    private static String colorTag(TextColor color) {
        if (color instanceof NamedTextColor named) return NamedTextColor.NAMES.key(named);
        return color.asHexString();
    }

    private static String papi(String text, RenderContext ctx) {
        if (!PapiText.isEnabled() || text.indexOf('%') < 0) return text;
        Matcher matcher = PAPI.matcher(text);
        StringBuilder out = new StringBuilder(text.length() + 16);
        int done = 0;
        while (matcher.find()) {
            out.append(text, done, matcher.start());
            done = matcher.end();
            String role = matcher.group(1);
            if (role != null) {
                boolean isViewer = role.equals("viewer");
                if (!isViewer && !ctx.targets().containsKey(role)) {
                    out.append(matcher.group());
                    continue;
                }
                Player target = isViewer ? ctx.viewer() : ctx.targets().get(role);
                if (target != null) out.append(papiValue(target, "%" + matcher.group(2) + "%"));
            } else {
                Player subject = ctx.subjectPlayer();
                if (subject == null && !ctx.serverWide()) continue;
                out.append(papiValue(subject, matcher.group()));
            }
        }
        return out.append(text, done, text.length()).toString();
    }

    private static String papiValue(Player player, String token) {
        String out = PapiText.applyRaw(player, token);
        if (out == null || out.equals(token)) return token;
        if (!miniMessageInPlaceholders) out = ESCAPER.escapeTags(out);
        return TextParser.toMiniMessage(out);
    }

    private static boolean isNameChar(char c) {
        return c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9' || c == '_' || c == '.';
    }

    private static boolean isKeyChar(char c) {
        return isNameChar(c) || c == '-';
    }
}
