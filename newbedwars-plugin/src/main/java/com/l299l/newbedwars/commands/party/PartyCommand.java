package com.l299l.newbedwars.commands.party;

import net.kyori.adventure.text.Component;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.parties.Party;
import com.l299l.newbedwars.parties.PartyManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import com.l299l.newbedwars.text.RenderContext;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class PartyCommand implements TabExecutor {
    private final Messages msg;

    public PartyCommand() {
        msg = NewBedwars.plugin.getMessages();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage(msg.render(null, Msg.ONLY_PLAYER, RenderContext.server()));
            return true;
        }

        if (!p.hasPermission("newbedwars.party")) {
            msg.send(p, Msg.NO_PERMISSIONS);
            return true;
        }

        if (args.length == 0) {
            sendHelp(p);
            return true;
        }

        PartyManager pm = NewBedwars.plugin.getPartyManager();

        switch (args[0].toLowerCase()) {
            case "invite" -> handleInvite(p, args, pm);
            case "accept" -> handleAccept(p, pm);
            case "deny" -> handleDeny(p, pm);
            case "leave" -> handleLeave(p, pm);
            case "list" -> handleList(p, pm);
            case "remove", "kick" -> handleKick(p, args, pm);
            case "admin" -> handleAdmin(p, args, pm);
            default -> sendHelp(p);
        }
        return true;
    }

    private void handleInvite(Player p, String[] args, PartyManager pm) {
        if (args.length < 2) {
            sendHelp(p);
            return;
        }
        String targetName = args[1];
        if (targetName.equalsIgnoreCase(p.getName())) {
            msg.send(p, Msg.PARTY_CANT_INVITE_SELF);
            return;
        }
        Player target = Bukkit.getPlayer(targetName);
        if (target == null) {
            msg.send(p, Msg.PARTY_PLAYER_NOT_FOUND, RenderContext.named(p, targetName).withText("player", targetName));
            return;
        }
        actions(pm).invite(p, target);
    }

    private PartyActions actions(PartyManager pm) {
        return new PartyActions(pm, msg);
    }

    private void handleAccept(Player p, PartyManager pm) {
        actions(pm).accept(p);
    }

    private void handleDeny(Player p, PartyManager pm) {
        if (!pm.hasPendingInvite(p)) {
            msg.send(p, Msg.PARTY_NO_PENDING_INVITE);
            return;
        }
        Party party = pm.getPendingInvite(p);
        String adminName = "?";
        if (party != null) {
            Player admin = Bukkit.getPlayer(party.getAdmin());
            if (admin != null) adminName = admin.getName();
        }
        final String finalAdminName = adminName;
        pm.declineInvite(p);
        msg.send(p, Msg.PARTY_DENIED, RenderContext.named(p, finalAdminName).withText("player", finalAdminName));
        if (party != null) {
            Player admin = Bukkit.getPlayer(party.getAdmin());
            if (admin != null) {
                final String denierName = p.getName();
                msg.send(admin, Msg.PARTY_MEMBER_DENIED, RenderContext.named(admin, denierName).withText("player", denierName));
            }
        }
    }

    private void handleLeave(Player p, PartyManager pm) {
        actions(pm).leave(p);
    }

    private void handleList(Player p, PartyManager pm) {
        Party party = pm.getParty(p);
        if (party == null) {
            msg.send(p, Msg.PARTY_NO_PARTY);
            return;
        }
        msg.send(p, Msg.PARTY_LIST, RenderContext.of(p).withText("size", String.valueOf(party.size())));
        for (UUID memberId : party.getMembers()) {
            Player member = Bukkit.getPlayer(memberId);
            String name = member != null ? member.getName() : memberId.toString().substring(0, 8) + "..";
            boolean isAdmin = party.isAdmin(memberId);
            msg.send(p, Msg.PARTY_LIST_MEMBER, RenderContext.about(p, member).withText("player", name).with("admin", isAdmin ? msg.component(p, Msg.PARTY_LIST_ADMIN_TAG, RenderContext.of(p)) : Component.empty()));
        }
    }

    private void handleKick(Player p, String[] args, PartyManager pm) {
        Party party = leaderParty(p, pm);
        if (party == null) return;
        if (args.length < 2) {
            sendHelp(p);
            return;
        }
        String targetName = args[1];
        UUID targetId = targetName.equalsIgnoreCase(p.getName()) ? p.getUniqueId() : memberByName(party, targetName);
        actions(pm).kick(p, targetId, targetName);
    }

    private void handleAdmin(Player p, String[] args, PartyManager pm) {
        Party party = leaderParty(p, pm);
        if (party == null) return;
        if (args.length < 2) {
            sendHelp(p);
            return;
        }
        String targetName = args[1];
        actions(pm).transfer(p, memberByName(party, targetName), targetName);
    }

    private Party leaderParty(Player p, PartyManager pm) {
        Party party = pm.getParty(p);
        if (party == null) {
            msg.send(p, Msg.PARTY_NO_PARTY);
            return null;
        }
        if (!party.isAdmin(p.getUniqueId())) {
            msg.send(p, Msg.PARTY_NOT_ADMIN);
            return null;
        }
        return party;
    }

    private static UUID memberByName(Party party, String name) {
        for (UUID memberId : party.getMembers()) {
            Player member = Bukkit.getPlayer(memberId);
            if (member != null && member.getName().equalsIgnoreCase(name)) return memberId;
        }
        return null;
    }

    static String safeArgument(String value) {
        if (value == null) return "";
        return value.replace("'", "").replace("\"", "").replace("<", "").replace(">", "");
    }

    private void sendHelp(Player p) {
        p.sendMessage(msg.render(p, Msg.PARTY_HELP, RenderContext.of(p)));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, String[] args) {
        if (!(sender instanceof Player p)) return null;
        PartyManager pm = NewBedwars.plugin.getPartyManager();

        if (args.length == 1) {
            List<String> subs = Arrays.asList("invite", "accept", "deny", "leave", "list", "kick", "remove", "admin");
            return subs.stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }

        if (args.length == 2) {
            String sub = args[0].toLowerCase();
            if (sub.equals("invite")) {
                return Bukkit.getOnlinePlayers().stream()
                        .map(Player::getName)
                        .filter(n -> !n.equals(p.getName()) && n.toLowerCase().startsWith(args[1].toLowerCase()))
                        .collect(Collectors.toList());
            }
            if (sub.equals("kick") || sub.equals("remove") || sub.equals("admin")) {
                Party party = pm.getParty(p);
                if (party != null && party.isAdmin(p.getUniqueId())) {
                    return party.getMembers().stream()
                            .filter(id -> !id.equals(p.getUniqueId()))
                            .map(id -> {
                                Player m = Bukkit.getPlayer(id);
                                return m != null ? m.getName() : null;
                            })
                            .filter(n -> n != null && n.toLowerCase().startsWith(args[1].toLowerCase()))
                            .collect(Collectors.toList());
                }
            }
        }
        return new ArrayList<>();
    }
}
