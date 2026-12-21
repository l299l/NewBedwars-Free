package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.party.PartyResult;
import com.l299l.newbedwars.api.party.PartyService;
import com.l299l.newbedwars.api.view.NetworkMode;
import com.l299l.newbedwars.commands.party.PartyActions;
import com.l299l.newbedwars.config.Messages;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.network.NetworkManager;
import com.l299l.newbedwars.parties.Party;
import com.l299l.newbedwars.parties.PartyManager;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.utils.MainThread;
import org.bukkit.entity.Player;

import java.util.function.Function;

public final class ApiParties implements PartyService {
    private static PartyResult run(String method, Function<PartyActions, PartyResult> action, Player... players) {
        MainThread.require("PartyService." + method);
        for (Player player : players) {
            if (player == null) throw new IllegalArgumentException("player is null");
        }
        if (NetworkManager.mode() != NetworkMode.NONE) return PartyResult.UNAVAILABLE;
        return action.apply(new PartyActions(manager(), NewBedwars.plugin.getMessages()));
    }

    private static PartyManager manager() {
        return NewBedwars.plugin.getPartyManager();
    }

    @Override
    public PartyResult createParty(Player leader) {
        return run("createParty", actions -> actions.create(leader), leader);
    }

    @Override
    public PartyResult invite(Player leader, Player target) {
        return run("invite", actions -> {
            if (target.isOnline()) return actions.invite(leader, target);
            Messages msg = NewBedwars.plugin.getMessages();
            msg.send(leader, Msg.PARTY_PLAYER_NOT_FOUND, RenderContext.named(leader, target.getName()).withText("player", target.getName()));
            return PartyResult.TARGET_OFFLINE;
        }, leader, target);
    }

    @Override
    public PartyResult accept(Player target, Player leader) {
        return run("accept", actions -> {
            Party invite = manager().getPendingInvite(target);
            if (invite == null || !invite.isAdmin(leader.getUniqueId())) {
                NewBedwars.plugin.getMessages().send(target, Msg.PARTY_NO_PENDING_INVITE);
                return PartyResult.NO_INVITE;
            }
            return actions.accept(target);
        }, target, leader);
    }

    @Override
    public PartyResult leave(Player player) {
        return run("leave", actions -> actions.leave(player), player);
    }

    @Override
    public PartyResult kick(Player leader, Player target) {
        return run("kick", actions -> actions.kick(leader, target.getUniqueId(), target.getName()), leader, target);
    }

    @Override
    public PartyResult disband(Player leader) {
        return run("disband", actions -> actions.disband(leader), leader);
    }

    @Override
    public PartyResult transferLeader(Player leader, Player target) {
        return run("transferLeader", actions -> leader.getUniqueId().equals(target.getUniqueId())
                ? PartyResult.SELF
                : actions.transfer(leader, target.getUniqueId(), target.getName()), leader, target);
    }
}
