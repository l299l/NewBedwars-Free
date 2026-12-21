package com.l299l.newbedwars.apiimpl.view;

import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.view.ExtraData;
import com.l299l.newbedwars.api.view.GamePlayerView;
import com.l299l.newbedwars.api.view.TeamView;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.events.gameplay.CombatTracker;
import com.l299l.newbedwars.utils.SafeRead;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.Optional;
import java.util.UUID;

public final class ApiGamePlayer implements GamePlayerView {
    private final IArena arena;
    private final GamePlayer player;

    ApiGamePlayer(IArena arena, GamePlayer player) {
        this.arena = arena;
        this.player = player;
    }

    @Override
    public Player getPlayer() {
        return player.getPlayer();
    }

    @Override
    public String getName() {
        return player.getPlayer().getName();
    }

    @Override
    public UUID getUuid() {
        return player.getPlayer().getUniqueId();
    }

    @Override
    public Optional<TeamView> getTeam() {
        return player.getTeam() == null ? Optional.empty() : Optional.of(new ApiTeam(player.getTeam()));
    }

    @Override
    public int getKills() {
        return player.getKills();
    }

    @Override
    public int getFinalKills() {
        return player.getFinalKills();
    }

    @Override
    public int getDeaths() {
        return player.getDeaths();
    }

    @Override
    public int getBedsBroken() {
        return player.getBedsBroken();
    }

    @Override
    public State getState() {
        UUID id = getUuid();
        if (SafeRead.retry(() -> arena.getRejoinSlots().containsKey(id), false)) return State.REJOIN_WAITING;
        if (arena.getPlayer(id) == null) return State.ELIMINATED;
        if (player.isRespawning()) return State.RESPAWNING;
        if (SafeRead.retry(() -> arena.getSpectators().contains(player.getPlayer()), false)) return State.SPECTATOR;
        return State.ALIVE;
    }

    @Override
    public int getRespawnSecondsLeft() {
        return player.getRespawnSecondsLeft();
    }

    @Override
    public Optional<UUID> getLastAttacker() {
        NewBedwars plugin = NewBedwars.plugin;
        CombatTracker combat = plugin == null ? null : plugin.getCombatTracker();
        if (combat == null) return Optional.empty();
        return Optional.ofNullable(SafeRead.retry(() -> combat.lastAttacker(getUuid()), null));
    }

    @Override
    public ExtraData getExtra(Plugin owner) {
        return new ApiExtra(player::getExtra, owner.getName(), () -> { });
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ApiGamePlayer other && other.arena.getArenaName().equals(arena.getArenaName())
                && other.getUuid().equals(getUuid());
    }

    @Override
    public int hashCode() {
        return getUuid().hashCode();
    }
}
