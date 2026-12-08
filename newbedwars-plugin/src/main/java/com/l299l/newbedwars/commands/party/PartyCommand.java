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
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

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
        if (pm.isPlayerInParty(target)) {
            msg.send(p, Msg.PARTY_PLAYER_ALREADY_IN_PARTY, RenderContext.named(p, target.getName()).withText("player", target.getName()));
            return;
        }

        Party party = pm.getParty(p);
        if (party == null) {
            party = pm.createParty(p);
        } else if (!party.isAdmin(p.getUniqueId())) {
            msg.send(p, Msg.PARTY_NOT_ADMIN);
            return;
        }

        if (!pm.canSendInvite(party)) {
            msg.send(p, Msg.PARTY_TOO_MANY_INVITES);
            return;
        }

        final Party finalParty = party;
        pm.sendInvite(p, target, finalParty);
        msg.send(p, Msg.PARTY_INVITE_SENT, RenderContext.named(p, target.getName()).withText("player", target.getName()));
        final String inviterName = p.getName();
        msg.send(target, Msg.PARTY_INVITE_RECEIVED, RenderContext.named(target, inviterName).withText("player", inviterName));
        sendInviteButtons(target, inviterName);
    }

    private void handleAccept(Player p, PartyManager pm) {
        if (!pm.hasPendingInvite(p)) {
            msg.send(p, Msg.PARTY_NO_PENDING_INVITE);
            return;
        }
        if (pm.isPlayerInParty(p)) {
            pm.declineInvite(p);
            msg.send(p, Msg.PARTY_ALREADY_IN_PARTY);
            return;
        }
        Party party = pm.getPendingInvite(p);
        String adminName = "?";
        if (party != null) {
            Player admin = Bukkit.getPlayer(party.getAdmin());
            if (admin != null) adminName = admin.getName();
        }
        final String finalAdminName = adminName;
        if (!pm.acceptInvite(p)) {
            msg.send(p, Msg.PARTY_NO_PENDING_INVITE);
            return;
        }
        msg.send(p, Msg.PARTY_ACCEPTED, RenderContext.named(p, finalAdminName).withText("player", finalAdminName));
        if (party != null) {
            final String joinName = p.getName();
            for (UUID memberId : party.getMembers()) {
                if (memberId.equals(p.getUniqueId())) continue;
                Player member = Bukkit.getPlayer(memberId);
                if (member != null) {
                    msg.send(member, Msg.PARTY_MEMBER_JOINED, RenderContext.named(member, joinName).withText("player", joinName));
                }
            }
        }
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
        Party party = pm.getParty(p);
        if (party == null) {
            msg.send(p, Msg.PARTY_NO_PARTY);
            return;
        }
        List<UUID> membersBefore = new ArrayList<>(party.getMembers());
        pm.leaveParty(p);
        msg.send(p, Msg.PARTY_LEFT);

        if (party.size() == 0) {
            return;
        }

        final String leaverName = p.getName();
        for (UUID memberId : membersBefore) {
            if (memberId.equals(p.getUniqueId())) continue;
            Player member = Bukkit.getPlayer(memberId);
            if (member != null) {
                msg.send(member, Msg.PARTY_MEMBER_LEFT, RenderContext.named(member, leaverName).withText("player", leaverName));
            }
        }

        if (party.size() == 1) {
            Player lastMember = Bukkit.getPlayer(party.getMembers().get(0));
            pm.disbandParty(party);
            if (lastMember != null) {
                msg.send(lastMember, Msg.PARTY_DISBANDED);
            }
        }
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
        Party party = pm.getParty(p);
        if (party == null) {
            msg.send(p, Msg.PARTY_NO_PARTY);
            return;
        }
        if (!party.isAdmin(p.getUniqueId())) {
            msg.send(p, Msg.PARTY_NOT_ADMIN);
            return;
        }
        if (args.length < 2) {
            sendHelp(p);
            return;
        }
        String targetName = args[1];
        if (targetName.equalsIgnoreCase(p.getName())) {
            msg.send(p, Msg.PARTY_CANT_KICK_SELF);
            return;
        }
        UUID targetId = null;
        for (UUID memberId : party.getMembers()) {
            Player member = Bukkit.getPlayer(memberId);
            if (member != null && member.getName().equalsIgnoreCase(targetName)) {
                targetId = memberId;
                break;
            }
        }
        if (targetId == null) {
            msg.send(p, Msg.PARTY_NOT_FOUND, RenderContext.named(p, targetName).withText("player", targetName));
            return;
        }
        final UUID finalTargetId = targetId;
        final String finalTargetName = targetName;
        Player targetPlayer = Bukkit.getPlayer(targetId);
        pm.kickFromParty(party, targetId);
        msg.send(p, Msg.PARTY_KICKED, RenderContext.named(p, finalTargetName).withText("player", finalTargetName));
        if (targetPlayer != null) {
            msg.send(targetPlayer, Msg.PARTY_YOU_WERE_KICKED);
        }
        for (UUID memberId : party.getMembers()) {
            if (memberId.equals(p.getUniqueId())) continue;
            Player member = Bukkit.getPlayer(memberId);
            if (member != null) {
                msg.send(member, Msg.PARTY_KICKED, RenderContext.named(member, finalTargetName).withText("player", finalTargetName));
            }
        }
    }

    private void handleAdmin(Player p, String[] args, PartyManager pm) {
        Party party = pm.getParty(p);
        if (party == null) {
            msg.send(p, Msg.PARTY_NO_PARTY);
            return;
        }
        if (!party.isAdmin(p.getUniqueId())) {
            msg.send(p, Msg.PARTY_NOT_ADMIN);
            return;
        }
        if (args.length < 2) {
            sendHelp(p);
            return;
        }
        String targetName = args[1];
        UUID targetId = null;
        for (UUID memberId : party.getMembers()) {
            Player member = Bukkit.getPlayer(memberId);
            if (member != null && member.getName().equalsIgnoreCase(targetName)) {
                targetId = memberId;
                break;
            }
        }
        if (targetId == null) {
            msg.send(p, Msg.PARTY_NOT_FOUND, RenderContext.named(p, targetName).withText("player", targetName));
            return;
        }
        final UUID finalTargetId = targetId;
        final String finalTargetName = targetName;
        pm.transferAdmin(party, targetId);
        msg.send(p, Msg.PARTY_ADMIN_TRANSFERRED, RenderContext.named(p, finalTargetName).withText("player", finalTargetName));
        Player newAdmin = Bukkit.getPlayer(targetId);
        if (newAdmin != null) {
            msg.send(newAdmin, Msg.PARTY_YOU_ARE_ADMIN);
        }
        for (UUID memberId : party.getMembers()) {
            if (memberId.equals(p.getUniqueId()) || memberId.equals(finalTargetId)) continue;
            Player member = Bukkit.getPlayer(memberId);
            if (member != null) {
                msg.send(member, Msg.PARTY_ADMIN_TRANSFERRED, RenderContext.named(member, finalTargetName).withText("player", finalTargetName));
            }
        }
    }

    private void sendInviteButtons(Player target, String inviterName) {
        target.sendMessage(msg.render(target, Msg.PARTY_INVITE_BUTTONS, RenderContext.of(target),
                Placeholder.parsed("player", safeArgument(inviterName))));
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
