package com.l299l.newbedwars.panel.command;

import com.l299l.newbedwars.panel.NewBedwarsPanel;
import com.l299l.newbedwars.panel.PanelMessages;
import com.l299l.newbedwars.panel.auth.Account;
import com.l299l.newbedwars.panel.auth.SecretFile;
import com.l299l.newbedwars.panel.network.NetworkService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.RemoteConsoleCommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

public final class PanelCommand implements TabExecutor {
    public static final String PERMISSION = "newbedwars.panel.manage";
    public static final String SECRET_FILE = "network-secret.txt";
    private static final List<String> ROOT = List.of("status", "user", "network");
    private static final List<String> NETWORK = List.of("status", "secret", "forget");
    private static final List<String> USER = List.of("create", "reset", "delete", "list");

    private final NewBedwarsPanel plugin;

    public PanelCommand(NewBedwarsPanel plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERMISSION)) {
            send(sender, "NoPermission");
            return true;
        }
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("status")) {
            status(sender);
        } else if (sub.equals("user") && args.length >= 2) {
            user(sender, args);
        } else if (sub.equals("network")) {
            network(sender, args);
        } else {
            send(sender, "Usage");
        }
        return true;
    }

    private void status(CommandSender sender) {
        NewBedwarsPanel.Status status = plugin.status();
        if (status.url() == null) {
            send(sender, "StatusStopped");
        } else {
            send(sender, "StatusRunning", status.url());
            String certificate;
            if (status.fingerprint() != null) certificate = text(sender, "StatusSelfSigned", status.fingerprint());
            else if (status.https()) certificate = text(sender, "StatusOwnCertificate");
            else certificate = text(sender, "StatusPlainHttp");
            send(sender, "StatusCertificate", certificate);
        }
        UserCommands users = plugin.userCommands();
        if (users == null) return;
        int count = users.list().size();
        send(sender, "StatusAccounts", count, status.sessions());
        if (count == 0) send(sender, "StatusNoAdmin");
    }

    private void network(CommandSender sender, String[] args) {
        String sub = args.length < 2 ? "status" : args[1].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "secret" -> {
                byte[] bytes = new byte[36];
                new SecureRandom().nextBytes(bytes);
                String secret = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
                if (sender instanceof Player) {
                    send(sender, "NetworkSecret", secret);
                    send(sender, "NetworkSecretNote");
                } else {
                    Path file = plugin.getDataFolder().toPath().resolve(SECRET_FILE);
                    try {
                        SecretFile.writeAtomically(file, (secret + System.lineSeparator()).getBytes(StandardCharsets.UTF_8));
                        send(sender, "NetworkSecretFile", file.toAbsolutePath().toString());
                    } catch (IOException e) {
                        send(sender, "NetworkSecretFileFailed", file.toAbsolutePath().toString());
                    }
                }
            }
            case "forget" -> {
                if (!mayChange(sender)) {
                    send(sender, "UserNeedsOp");
                    return;
                }
                if (args.length != 3) {
                    send(sender, "NetworkUsageForget");
                    return;
                }
                if (plugin.peerPins() == null) {
                    send(sender, "NetworkNotGateway");
                    return;
                }
                send(sender, plugin.peerPins().remove(args[2]) ? "NetworkForgot" : "NetworkNotPinned", args[2]);
            }
            case "status" -> {
                send(sender, "NetworkRole", plugin.networkRole().name(), plugin.networkId() == null ? "-" : plugin.networkId());
                if (plugin.network() == null) return;
                for (NetworkService.PeerStatus peer : plugin.network().statuses()) {
                    String state = peer.status() == null ? text(sender, "NetworkNotContacted") : peer.status().name();
                    sender.sendMessage(color(text(sender, "NetworkPeer", peer.id(), peer.url(), state, peer.pinSource())));
                }
            }
            default -> send(sender, "NetworkUsage");
        }
    }

    private void user(CommandSender sender, String[] args) {
        UserCommands users = plugin.userCommands();
        if (users == null) {
            send(sender, "NotRunning");
            return;
        }
        String actor = sender instanceof Player ? sender.getName() : "console";
        String action = args[1].toLowerCase(Locale.ROOT);
        if (!action.equals("list") && !mayChange(sender)) {
            send(sender, "UserNeedsOp");
            return;
        }
        switch (action) {
            case "create" -> {
                if (args.length != 4) {
                    send(sender, "UsageCreate", String.join(", ", users.roleNames()));
                    return;
                }
                runAsync(sender, () -> users.create(actor, args[2], args[3]));
            }
            case "reset" -> {
                if (args.length != 3) {
                    send(sender, "UsageReset");
                    return;
                }
                runAsync(sender, () -> users.reset(actor, args[2]));
            }
            case "delete" -> {
                if (args.length != 3) {
                    send(sender, "UsageDelete");
                    return;
                }
                report(sender, users.delete(actor, args[2]));
            }
            case "list" -> list(sender, users);
            default -> send(sender, "Usage");
        }
    }

    private static boolean mayChange(CommandSender sender) {
        if (sender instanceof Player) return sender.isOp();
        return sender instanceof ConsoleCommandSender || sender instanceof RemoteConsoleCommandSender;
    }

    private void list(CommandSender sender, UserCommands users) {
        List<Account> accounts = users.list();
        if (accounts.isEmpty()) {
            send(sender, "ListEmpty");
            return;
        }
        send(sender, "ListHeader", accounts.size());
        for (Account account : accounts) {
            String note = account.mustChangePassword() ? text(sender, "ListMustChange") : "";
            sender.sendMessage(color(text(sender, "ListEntry", account.name(), account.role(), note)));
        }
    }

    private void runAsync(CommandSender sender, Supplier<UserCommands.Result> task) {
        send(sender, "Working");
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            UserCommands.Result result = task.get();
            Bukkit.getScheduler().runTask(plugin, () -> report(sender, result));
        });
    }

    private void report(CommandSender sender, UserCommands.Result result) {
        switch (result.code()) {
            case CREATED -> {
                send(sender, "UserCreated", result.name(), result.role());
                password(sender, result.password());
            }
            case RESET -> {
                send(sender, "PasswordReset", result.name());
                password(sender, result.password());
            }
            case DELETED -> send(sender, "UserDeleted", result.name());
            case EXISTS -> send(sender, "UserExists", result.name());
            case NOT_FOUND -> send(sender, "UserNotFound", result.name());
            case INVALID_NAME -> send(sender, "InvalidName", result.name());
            case UNKNOWN_ROLE -> send(sender, "UnknownRole", result.role(),
                    String.join(", ", plugin.userCommands() == null ? List.of() : plugin.userCommands().roleNames()));
            case LAST_ADMIN -> send(sender, "LastAdmin");
            case SAVE_FAILED -> send(sender, "SaveFailed");
        }
    }

    private void password(CommandSender sender, String password) {
        send(sender, "OneTimePassword", password);
        send(sender, "OneTimePasswordNote");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission(PERMISSION)) return List.of();
        if (args.length == 1) return matching(ROOT, args[0]);
        if (args[0].equalsIgnoreCase("network")) {
            if (args.length == 2) return matching(NETWORK, args[1]);
            if (args.length == 3 && args[1].equalsIgnoreCase("forget") && plugin.network() != null) {
                return matching(plugin.network().statuses().stream().map(NetworkService.PeerStatus::id).toList(), args[2]);
            }
            return List.of();
        }
        if (!args[0].equalsIgnoreCase("user")) return List.of();
        if (args.length == 2) return matching(USER, args[1]);
        UserCommands users = plugin.userCommands();
        if (users == null) return List.of();
        String sub = args[1].toLowerCase(Locale.ROOT);
        if (args.length == 3 && (sub.equals("reset") || sub.equals("delete"))) {
            return matching(users.list().stream().map(Account::name).toList(), args[2]);
        }
        if (args.length == 4 && sub.equals("create")) return matching(users.roleNames(), args[3]);
        return List.of();
    }

    private static List<String> matching(List<String> options, String typed) {
        String prefix = typed.toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(prefix)) result.add(option);
        }
        return result;
    }

    private String language(CommandSender sender) {
        PanelMessages messages = plugin.messages();
        return messages.language(sender instanceof Player player && player.locale() != null ? player.locale().toString() : null);
    }

    private String text(CommandSender sender, String key, Object... args) {
        return plugin.messages().get(language(sender), key, args);
    }

    private void send(CommandSender sender, String key, Object... args) {
        sender.sendMessage(color(text(sender, "Prefix") + text(sender, key, args)));
    }

    private static Component color(String text) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(text);
    }
}
