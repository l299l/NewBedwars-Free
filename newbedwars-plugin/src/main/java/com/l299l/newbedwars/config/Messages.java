package com.l299l.newbedwars.config;

import com.l299l.newbedwars.config.data.IOExecutor;
import com.l299l.newbedwars.config.data.json.arenas.AtomicFileWriter;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.setup.Setup;
import com.l299l.newbedwars.config.properties.LangMessages;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.text.TextRenderer;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.io.*;
import java.io.File;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.logging.Level;
import com.l299l.newbedwars.player.PlayerProfile;

public class Messages {
    private final LangMessages langMessages;
    private final Updater updater;

    public Messages(NewBedwars plugin, Updater updater) {
        langMessages = plugin.getLangMessages();
        this.updater = updater;
    }

    public void send(Player p, String text) {
        sendRaw(p, rawText(p, null, text), RenderContext.of(p));
    }

    public void send(Player p, MessageKey key) {
        send(p, key.name());
    }

    public void sendToConsole(MessageKey key) {
        sendToConsole(key.name());
    }

    public String getMsg(Player p, MessageKey key) {
        return getMsg(p, key.name());
    }

    public String getMsg(String languageCode, MessageKey key) {
        return getMsg(languageCode, key.name());
    }

    public String getMsgToConsole(MessageKey key) {
        return getMsgToConsole(key.name());
    }

    public String getRaw(Player viewer, MessageKey key) {
        return getRaw(viewer, key.name());
    }

    public String rawText(Player viewer, String languageCode, MessageKey key) {
        return rawText(viewer, languageCode, key.name());
    }

    public Component render(Player viewer, MessageKey key, RenderContext ctx, TagResolver... extra) {
        return render(viewer, key.name(), ctx, extra);
    }

    public void sendValue(Player p, MessageKey key, Object value) {
        sendValue(p, key.name(), value);
    }

    public void sendTemplate(Player p, MessageKey key, RenderContext ctx) {
        sendTemplate(p, key.name(), ctx);
    }

    public void sendRaw(Player p, String raw, RenderContext ctx) {
        sendRaw(p, raw, ctx, UnaryOperator.identity());
    }

    public void sendRaw(Player p, String raw, RenderContext ctx, UnaryOperator<Component> filter) {
        MessageChannel.Parsed parsed = MessageChannel.parse(raw);
        switch (parsed.channel()) {
            case NONE -> {
            }
            case CHAT -> {
                Component text = filter.apply(TextRenderer.render(parsed.body(), ctx));
                if (text != null) p.sendMessage(text);
            }
            case ACTIONBAR -> {
                Component text = filter.apply(TextRenderer.render(parsed.body(), ctx));
                if (text != null) p.sendActionBar(text);
            }
            case TITLE -> {
                Component text = filter.apply(TextRenderer.render(parsed.body(), ctx));
                if (text != null) p.showTitle(Title.title(text, TextRenderer.render(parsed.subtitle(), ctx)));
            }
        }
    }

    public void sendToConsole(String text) {
        Bukkit.getConsoleSender().sendMessage(render(null, text, RenderContext.server()));
    }

    public String getMsg(Player p, String text) {
        String body = MessageChannel.parse(rawText(p, null, text)).body();
        return TextOut.legacy(TextRenderer.render(body, RenderContext.of(p)));
    }

    public String getMsg(String languageCode, String text) {
        return langMessages.getMsg(languageCode, text);
    }

    public String getRaw(Player viewer, String key) {
        return rawText(viewer, null, key);
    }

    public String raw(Player viewer, MessageKey key) {
        return rawText(viewer, null, key.name());
    }

    public String rawText(Player viewer, String languageCode, String key) {
        String code = languageCode != null ? languageCode : languageCode(viewer);
        return langMessages.getRaw(code, key);
    }

    public String languageCode(Player viewer) {
        if (viewer == null) return Languages.defaultCode();
        return playerLanguage(viewer);
    }

    public Component component(Player viewer, MessageKey key, RenderContext ctx) {
        return render(viewer, key.name(), ctx);
    }

    public Component render(Player viewer, String key, RenderContext ctx, TagResolver... extra) {
        String body = MessageChannel.parse(rawText(viewer, ctx.language(), key)).body();
        return TextRenderer.render(body, ctx, extra);
    }

    public void sendValue(Player p, String key, Object value) {
        String raw = rawText(p, null, key);
        String lower = raw.toLowerCase(Locale.ROOT);
        if (!lower.contains("/value/") && !lower.contains("{value}")) raw = raw + "/value/";
        RenderContext ctx = RenderContext.of(p).withText("value", String.valueOf(value));
        sendRaw(p, raw, ctx);
    }

    public void sendUsage(Player p, String syntax) {
        p.sendMessage(render(p, Msg.CORRECT_USAGE, RenderContext.of(p)).append(Component.text(syntax)));
    }

    public void sendTemplate(Player p, String key, RenderContext ctx) {
        sendRaw(p, rawText(p, ctx.language(), key), ctx);
    }

    public void send(Player p, MessageKey key, RenderContext ctx) {
        sendRaw(p, rawText(p, ctx.language(), key.name()), ctx);
    }

    public void send(Player p, String key, RenderContext ctx, UnaryOperator<Component> filter) {
        sendRaw(p, rawText(p, ctx.language(), key), ctx, filter);
    }

    public String getMsgToConsole(String text) {
        return langMessages.getMsg(Languages.defaultCode(), text);
    }

    public Component yes(Player p, Boolean yes) {
        return TextRenderer.render(rawText(p, null, yes ? Msg.ANSWER_YES : Msg.ANSWER_NO), RenderContext.of(p));
    }

    public void sendConf(Player player, Setup setup) {
        String key = switch (setup) {
            case NORMAL_SETUP -> Msg.NORMAL_SETUP_TEXT.name();
            case ADVANCED_SETUP -> Msg.ADVANCED_SETUP_TEXT.name();
            case AUTOMATIC_SETUP -> Msg.AUTOMATIC_MODE_TEXT.name();
            default -> null;
        };
        if (key == null) return;
        player.sendMessage(TextRenderer.render(rawText(player, null, key).replace(";", "\n"), RenderContext.of(player)));
    }

    public void addCustomItemProperty(String name, String suffix) {
        langMessages.addCustomItemProperty(name, suffix);
        String key = "CustomItemsNames." + name + suffix;
        for (String lang : Languages.codes()) {
            FileConfiguration conf = langConf(lang);
            if (conf != null && !conf.contains(key)) {
                conf.set(key, name);
                saveLater(lang);
            }
        }
    }

    private final Set<String> pendingSaves = new LinkedHashSet<>();

    private void saveLater(String lang) {
        boolean first = pendingSaves.isEmpty();
        pendingSaves.add(lang);
        if (!first) return;
        try {
            Bukkit.getScheduler().runTask(NewBedwars.plugin, this::flushPendingSaves);
        } catch (RuntimeException e) {
            flushPendingSaves();
        }
    }

    private void flushPendingSaves() {
        for (String lang : List.copyOf(pendingSaves)) saveLangFile(lang, false);
        pendingSaves.clear();
    }

    public FileConfiguration langConf(String lang) {
        return updater.getLangConfs().get(lang);
    }

    public void saveLangFile(String lang, boolean backup) {
        FileConfiguration conf = langConf(lang);
        File file = updater.getLangFiles().get(lang);
        if (conf == null || file == null || !file.exists()) return;
        String content = conf.saveToString();
        Path backups = backup ? NewBedwars.plugin.getDataFolder().toPath()
                .resolve("data/backups/shop/language/" + lang) : null;
        int keep = backup ? Math.max(1, Properties.BackupsKeep) : 0;
        IOExecutor.submit(() -> {
            try {
                AtomicFileWriter.write(file.toPath(), content, backups, keep, ".yml");
            } catch (IOException e) {
                NewBedwars.plugin.getLogger().log(Level.WARNING, "Could not save " + file.getPath(), e);
            }
        });
    }

    private String playerLanguage(Player p) {
        PlayerProfile profile = NewBedwars.plugin.getPlayerManager().getPlayer(p.getName());
        if (profile == null || profile.language() == null) return Languages.defaultCode();
        String code = profile.language();
        return Languages.exists(code) ? code : Languages.defaultCode();
    }
}
