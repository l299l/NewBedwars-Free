package com.l299l.newbedwars.commands.party;

import com.l299l.newbedwars.api.party.PartyResult;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.parties.Party;
import com.l299l.newbedwars.parties.PartyManager;
import com.l299l.newbedwars.text.RenderContext;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class PartyActions {
    private final PartyManager pm;
    private final Messages msg;

    public PartyActions(PartyManager pm, Messages msg) {
        this.pm = pm;
        this.msg = msg;
    }

    public PartyResult create(Player p) {
        if (pm.getParty(p) != null) {
            msg.send(p, Msg.PARTY_ALREADY_IN_PARTY);
            return PartyResult.ALREADY_IN_PARTY;
        }
        pm.createParty(p);
        return PartyResult.SUCCESS;
    }

    public PartyResult invite(Player p, Player target) {
        if (target.getUniqueId().equals(p.getUniqueId())) {
            msg.send(p, Msg.PARTY_CANT_INVITE_SELF);
            return PartyResult.SELF;
        }
        if (pm.isPlayerInParty(target)) {
            msg.send(p, Msg.PARTY_PLAYER_ALREADY_IN_PARTY, RenderContext.named(p, target.getName()).withText("player", target.getName()));
            return PartyResult.ALREADY_IN_PARTY;
        }

        Party party = pm.getParty(p);
        if (party == null) {
            party = pm.createParty(p);
        } else if (!party.isAdmin(p.getUniqueId())) {
            msg.send(p, Msg.PARTY_NOT_ADMIN);
            return PartyResult.NOT_LEADER;
        }

        if (!pm.canSendInvite(party)) {
            msg.send(p, Msg.PARTY_TOO_MANY_INVITES);
            return PartyResult.TOO_MANY_INVITES;
        }

        pm.sendInvite(p, target, party);
        msg.send(p, Msg.PARTY_INVITE_SENT, RenderContext.named(p, target.getName()).withText("player", target.getName()));
        final String inviterName = p.getName();
        msg.send(target, Msg.PARTY_INVITE_RECEIVED, RenderContext.named(target, inviterName).withText("player", inviterName));
        target.sendMessage(msg.render(target, Msg.PARTY_INVITE_BUTTONS, RenderContext.of(target),
                Placeholder.parsed("player", PartyCommand.safeArgument(inviterName))));
        return PartyResult.SUCCESS;
    }

    public PartyResult accept(Player p) {
        if (!pm.hasPendingInvite(p)) {
            msg.send(p, Msg.PARTY_NO_PENDING_INVITE);
            return PartyResult.NO_INVITE;
        }
        if (pm.isPlayerInParty(p)) {
            pm.declineInvite(p);
            msg.send(p, Msg.PARTY_ALREADY_IN_PARTY);
            return PartyResult.ALREADY_IN_PARTY;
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
            return PartyResult.NO_INVITE;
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
        return PartyResult.SUCCESS;
    }

    public PartyResult leave(Player p) {
        Party party = pm.getParty(p);
        if (party == null) {
            msg.send(p, Msg.PARTY_NO_PARTY);
            return PartyResult.NOT_IN_PARTY;
        }
        List<UUID> membersBefore = new ArrayList<>(party.getMembers());
        pm.leaveParty(p);
        msg.send(p, Msg.PARTY_LEFT);

        if (party.size() == 0) {
            return PartyResult.SUCCESS;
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
        return PartyResult.SUCCESS;
    }

    private Party ledBy(Player p) {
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

    private PartyResult refusal(Player p) {
        return pm.getParty(p) == null ? PartyResult.NOT_IN_PARTY : PartyResult.NOT_LEADER;
    }

    public PartyResult kick(Player p, UUID targetId, String targetName) {
        Party party = ledBy(p);
        if (party == null) return refusal(p);
        if (p.getUniqueId().equals(targetId)) {
            msg.send(p, Msg.PARTY_CANT_KICK_SELF);
            return PartyResult.SELF;
        }
        if (targetId == null || !party.contains(targetId)) {
            msg.send(p, Msg.PARTY_NOT_FOUND, RenderContext.named(p, targetName).withText("player", targetName));
            return PartyResult.NOT_MEMBER;
        }
        Player targetPlayer = Bukkit.getPlayer(targetId);
        pm.kickFromParty(party, targetId);
        msg.send(p, Msg.PARTY_KICKED, RenderContext.named(p, targetName).withText("player", targetName));
        if (targetPlayer != null) {
            msg.send(targetPlayer, Msg.PARTY_YOU_WERE_KICKED);
        }
        for (UUID memberId : party.getMembers()) {
            if (memberId.equals(p.getUniqueId())) continue;
            Player member = Bukkit.getPlayer(memberId);
            if (member != null) {
                msg.send(member, Msg.PARTY_KICKED, RenderContext.named(member, targetName).withText("player", targetName));
            }
        }
        return PartyResult.SUCCESS;
    }

    public PartyResult transfer(Player p, UUID targetId, String targetName) {
        Party party = ledBy(p);
        if (party == null) return refusal(p);
        if (targetId == null || !party.contains(targetId)) {
            msg.send(p, Msg.PARTY_NOT_FOUND, RenderContext.named(p, targetName).withText("player", targetName));
            return PartyResult.NOT_MEMBER;
        }
        pm.transferAdmin(party, targetId);
        msg.send(p, Msg.PARTY_ADMIN_TRANSFERRED, RenderContext.named(p, targetName).withText("player", targetName));
        Player newAdmin = Bukkit.getPlayer(targetId);
        if (newAdmin != null) {
            msg.send(newAdmin, Msg.PARTY_YOU_ARE_ADMIN);
        }
        for (UUID memberId : party.getMembers()) {
            if (memberId.equals(p.getUniqueId()) || memberId.equals(targetId)) continue;
            Player member = Bukkit.getPlayer(memberId);
            if (member != null) {
                msg.send(member, Msg.PARTY_ADMIN_TRANSFERRED, RenderContext.named(member, targetName).withText("player", targetName));
            }
        }
        return PartyResult.SUCCESS;
    }

    public PartyResult disband(Player p) {
        Party party = ledBy(p);
        if (party == null) return refusal(p);
        List<UUID> members = new ArrayList<>(party.getMembers());
        pm.disbandParty(party);
        for (UUID memberId : members) {
            Player member = Bukkit.getPlayer(memberId);
            if (member != null) msg.send(member, Msg.PARTY_DISBANDED);
        }
        return PartyResult.SUCCESS;
    }
}
