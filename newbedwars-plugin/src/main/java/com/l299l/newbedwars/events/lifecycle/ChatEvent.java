package com.l299l.newbedwars.events.lifecycle;

import com.l299l.newbedwars.commands.CommandLabels;
import com.l299l.newbedwars.config.MessageChannel;
import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.apiimpl.ApiEvents;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.view.NetworkMode;
import com.l299l.newbedwars.arena.Arena;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.network.NetworkManager;
import com.l299l.newbedwars.tablist.TablistRenderer;
import com.l299l.newbedwars.text.ChatTags;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.text.TextParser;
import com.l299l.newbedwars.text.TextRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;

public class ChatEvent implements Listener {
    static final String COLOR_PERMISSION = "newbedwars.chat.color";
    static final String PRIVATE_CHAT_BYPASS = "newbedwars.bw.admin";
    static final Set<String> PRIVATE_COMMANDS = Set.of("msg", "tell", "w", "whisper", "m", "t", "pm",
            "emsg", "epm", "etell", "ewhisper", "r", "reply", "er", "ereply");
    static final Set<String> REPLY_COMMANDS = Set.of("r", "reply", "er", "ereply");
    private static final long MAIN_THREAD_WAIT_SECONDS = 5;
    private static final long WARN_INTERVAL_MILLIS = 30_000L;
    private static final AtomicLong LAST_WARNING = new AtomicLong();
    private final NewBedwars plugin;

    public ChatEvent(NewBedwars plugin) {
        this.plugin = plugin;
    }

    record Plan(boolean cancel, Set<Audience> recipients, Map<Audience, Component> rendered, boolean direct) {
        Plan(boolean cancel, Set<Audience> recipients, Map<Audience, Component> rendered) {
            this(cancel, recipients, rendered, false);
        }

        static Plan cancelled() {
            return new Plan(true, Set.of(), Map.of(), false);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onChat(AsyncChatEvent event) {
        if (event.isCancelled()) return;
        Player sender = event.getPlayer();
        boolean inArenaWorld = ArenaRegistry.isArenaWorld(sender.getWorld());
        if (!inArenaWorld) {
            event.viewers().removeIf(viewer -> viewer instanceof Player p && ArenaRegistry.isArenaWorld(p.getWorld()));
            if (!Properties.LobbyChatEnabled) return;
        }
        String message = PlainTextComponentSerializer.plainText().serialize(event.message());
        Set<Audience> lobbyViewers = inArenaWorld ? Set.of() : new LinkedHashSet<>(event.viewers());
        Plan plan = planOnMainThread(sender, message, lobbyViewers);
        if (plan == null) return;
        if (plan.cancel()) {
            event.setCancelled(true);
            return;
        }
        if (plan.direct()) {
            event.setCancelled(true);
            for (Map.Entry<Audience, Component> entry : plan.rendered().entrySet()) {
                if (plan.recipients().contains(entry.getKey())) entry.getKey().sendMessage(entry.getValue());
            }
            return;
        }
        Set<Audience> viewers = event.viewers();
        viewers.clear();
        viewers.addAll(plan.recipients());
        Map<Audience, Component> rendered = plan.rendered();
        event.renderer((source, name, text, viewer) -> {
            Component line = rendered.get(viewer);
            return line != null ? line : Component.translatable("chat.type.text", name, text);
        });
    }

    private Plan planOnMainThread(Player sender, String message, Set<Audience> lobbyViewers) {
        if (Bukkit.isPrimaryThread()) return plan(sender, message, lobbyViewers);
        AtomicInteger state = new AtomicInteger();
        Future<Plan> future = null;
        try {
            future = Bukkit.getScheduler().callSyncMethod(plugin, () -> {
                if (!state.compareAndSet(0, 1)) return Plan.cancelled();
                return plan(sender, message, lobbyViewers);
            });
            return future.get(MAIN_THREAD_WAIT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            state.set(2);
            cancel(future);
            return Plan.cancelled();
        } catch (TimeoutException e) {
            if (state.compareAndSet(0, 2)) {
                cancel(future);
                return dropped(sender, e);
            }
            try {
                return future.get(MAIN_THREAD_WAIT_SECONDS, TimeUnit.SECONDS);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return Plan.cancelled();
            } catch (Exception again) {
                cancel(future);
                return dropped(sender, again);
            }
        } catch (Exception e) {
            state.set(2);
            cancel(future);
            return dropped(sender, e);
        }
    }

    private static void cancel(Future<Plan> future) {
        if (future != null) future.cancel(false);
    }

    static void resetWarnings() {
        LAST_WARNING.set(0);
    }

    private Plan dropped(Player sender, Exception cause) {
        long now = System.currentTimeMillis();
        long last = LAST_WARNING.get();
        if (now - last >= WARN_INTERVAL_MILLIS && LAST_WARNING.compareAndSet(last, now)) {
            plugin.getLogger().log(Level.WARNING, "Chat message dropped: the main thread did not handle it in time or failed", cause);
        }
        plugin.getMessages().send(sender, Msg.CHAT_FAILED);
        return Plan.cancelled();
    }

    Plan plan(Player sender, String message, Set<Audience> lobbyViewers) {
        IArena arena = ArenaRegistry.byWorld(sender.getWorld());
        if (arena == null) {
            return Properties.LobbyChatEnabled ? lobbyPlan(sender, message, lobbyViewers) : null;
        }
        return arenaPlan(sender, arena, message);
    }

    private Plan lobbyPlan(Player sender, String message, Set<Audience> viewers) {
        Component body = body(sender, message);
        Map<Audience, Component> rendered = new LinkedHashMap<>();
        Set<Audience> cancelled = new LinkedHashSet<>();
        for (Audience viewer : viewers) {
            Player reader = viewer instanceof Player p ? p : null;
            String template = formatFor(reader, Msg.LOBBY_CHAT_FORMAT, null);
            if (template.isEmpty()) continue;
            RenderContext ctx = RenderContext.about(reader, sender).with("player", Component.text(sender.getName()))
                    .with("team", Component.empty()).with("message", body);
            Component line = ApiEvents.chatFormat(null, sender, reader, null, false, TextRenderer.render(template, ctx));
            if (line == null) {
                cancelled.add(viewer);
                continue;
            }
            rendered.put(viewer, line);
        }
        viewers.removeAll(cancelled);
        return new Plan(false, viewers, rendered);
    }

    private Plan arenaPlan(Player sender, IArena arena, String message) {
        if (!Properties.ArenaChatEnabled) {
            plugin.getMessages().send(sender, Msg.ARENA_CHAT_DISABLED);
            return Plan.cancelled();
        }
        boolean prefixed = message.startsWith("!");
        boolean teamAllowed = Boolean.TRUE.equals(arena.getGamerules().AllowTeamChat);
        Team team = arena.getTeam(sender);
        Team shownTeam = TablistRenderer.teamOf(arena, sender);
        GamePlayer senderPlayer = arena.getPlayer(sender.getUniqueId());
        Boolean chosen = senderPlayer == null ? null : senderPlayer.getTeamChat();
        boolean teamByDefault = chosen != null ? chosen : Boolean.TRUE.equals(arena.getGamerules().TeamChatByDefault);
        boolean toTeam = teamByDefault ? !prefixed && teamAllowed && team != null : prefixed && teamAllowed;
        String body = prefixed ? message.substring(1).trim() : message;
        if (prefixed && (teamByDefault || toTeam) && body.isEmpty()) return Plan.cancelled();
        if (prefixed && !teamByDefault && !toTeam) body = message;

        Component bodyComponent = body(sender, body);
        Set<Audience> recipients = new LinkedHashSet<>();
        Component playerValue;
        Component teamValue;
        MessageKey formatKey;
        if (toTeam) {
            if (team == null) return Plan.cancelled();
            recipients.addAll(team.getPlayers());
            playerValue = team.coloredName(sender.getName());
            teamValue = team.coloredName();
            formatKey = Msg.TEAM_CHAT_FORMAT;
        } else if (Boolean.TRUE.equals(arena.getGamerules().AllowGlobalChat)) {
            for (UUID uuid : arena.getPlayers()) {
                Player p = Bukkit.getPlayer(uuid);
                if (p != null) recipients.add(p);
            }
            recipients.addAll(arena.getSpectators());
            playerValue = team == null && shownTeam != null ? shownTeam.coloredName(sender.getName()) : arena.coloredName(sender);
            teamValue = shownTeam == null ? Component.empty() : shownTeam.coloredName();
            formatKey = globalFormatKey(arena, sender);
        } else {
            plugin.getMessages().send(sender, Msg.ARENA_CHAT_DISABLED);
            return Plan.cancelled();
        }
        if (!ApiEvents.arenaChat(arena, sender, plain(body), bodyComponent, toTeam, team)) return Plan.cancelled();
        Map<Audience, Component> rendered = new LinkedHashMap<>();
        Set<Audience> cancelled = new LinkedHashSet<>();
        for (Audience recipient : recipients) {
            Player reader = (Player) recipient;
            String template = formatFor(reader, formatKey, Msg.ARENA_CHAT_FORMAT);
            RenderContext ctx = RenderContext.about(reader, sender).arena(arena).team(shownTeam)
                    .with("player", playerValue).with("team", teamValue).with("message", bodyComponent);
            Component line = ApiEvents.chatFormat(arena, sender, reader, team, toTeam, TextRenderer.render(template, ctx));
            if (line == null) {
                cancelled.add(recipient);
                continue;
            }
            rendered.put(recipient, line);
        }
        recipients.removeAll(cancelled);
        return new Plan(false, recipients, rendered, toTeam);
    }

    private MessageKey globalFormatKey(IArena arena, Player sender) {
        GameStatus status = arena.status();
        if (status == GameStatus.waiting || status == GameStatus.starting) return Msg.WAITING_CHAT_FORMAT;
        if (status == GameStatus.playing && arena.getSpectators().contains(sender)) return Msg.SPECTATOR_CHAT_FORMAT;
        return Msg.ARENA_CHAT_FORMAT;
    }

    private String formatFor(Player reader, MessageKey key, MessageKey fallbackKey) {
        String template = plugin.getMessages().rawText(reader, null, key.name());
        if ((template == null || template.isEmpty()) && fallbackKey != null) {
            template = plugin.getMessages().rawText(reader, null, fallbackKey.name());
        }
        return template == null ? "" : MessageChannel.parse(template).body();
    }

    static Component body(Player sender, String message) {
        if (!sender.hasPermission(COLOR_PERMISSION)) return Component.text(message);
        return ChatTags.parseBody(message);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPrivateMessage(PlayerCommandPreprocessEvent event) {
        String[] parts = CommandLabels.parts(event.getMessage());
        String command = CommandLabels.root(event.getMessage());
        if (command == null) return;
        if (!PRIVATE_COMMANDS.contains(command)) return;
        Player sender = event.getPlayer();
        if (sender.hasPermission(PRIVATE_CHAT_BYPASS)) return;
        boolean blocked = privateChatBlocked(sender);
        if (!blocked && !REPLY_COMMANDS.contains(command) && parts.length > 1) {
            Player target = Bukkit.getPlayerExact(parts[1]);
            blocked = target != null && privateChatBlocked(target);
        }
        if (!blocked) return;
        event.setCancelled(true);
        plugin.getMessages().send(sender, Msg.PRIVATE_CHAT_DISABLED);
    }

    static String commandName(String label) {
        return CommandLabels.name(label);
    }

    static boolean privateChatBlocked(Player player) {
        IArena arena = ArenaRegistry.byWorld(player.getWorld());
        if (arena == null || arena.status() != GameStatus.playing || arena.getGamerules() == null) return false;
        if (!arena.isPlayerInArena(player) && !arena.getSpectators().contains(player)) return false;
        return Boolean.FALSE.equals(arena.getGamerules().AllowPrivateChat);
    }

    static String plain(String message) {
        return TextOut.plain(TextParser.parseRestricted(message, TagResolver.empty()));
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onJoin(PlayerJoinEvent event) {
        event.joinMessage(null);
        Player joined = event.getPlayer();
        Arena.updateTablist(joined);
        if (!showServerJoinMessages()) return;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (ArenaRegistry.byWorld(p.getWorld()) == null) {
                sendServerMessage(p, Msg.PLAYER_JOINED_SERVER, joined);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onQuit(PlayerQuitEvent event) {
        event.quitMessage(null);
        Player quitting = event.getPlayer();
        if (!showServerJoinMessages()) return;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!p.equals(quitting) && ArenaRegistry.byWorld(p.getWorld()) == null) {
                sendServerMessage(p, Msg.PLAYER_LEFT_SERVER, quitting);
            }
        }
    }

    private void sendServerMessage(Player viewer, MessageKey key, Player subject) {
        plugin.getMessages().sendTemplate(viewer, key, RenderContext.about(viewer, subject).withText("player", subject.getName()));
    }

    static boolean showServerJoinMessages() {
        if (Boolean.FALSE.equals(Properties.LobbyJoinMessages)) return false;
        NetworkMode mode = NetworkManager.mode();
        if (mode == NetworkMode.GAME) return false;
        if (mode == NetworkMode.LOBBY) {
            return !Boolean.FALSE.equals(Properties.NetworkLobbyJoinMessages);
        }
        return true;
    }
}
