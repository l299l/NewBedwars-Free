package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.text.RenderContext;
import net.kyori.adventure.text.Component;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.game.GameControl;
import com.l299l.newbedwars.api.maintenance.MaintenanceResult;
import com.l299l.newbedwars.arena.game.GameControlService;
import com.l299l.newbedwars.arena.game.GameControlService.Action;
import com.l299l.newbedwars.text.TextOut;

import org.bukkit.inventory.meta.trim.ArmorTrim;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

public final class ApiGameControl implements GameControl {

    static MaintenanceResult toResult(GameControlService.Outcome outcome) {
        Component text = NewBedwars.plugin.getMessages().render(null, outcome.key(), outcome.context(RenderContext.server()));
        return new MaintenanceResult(outcome.code(), outcome.arena(), TextOut.plain(text), null);
    }

    private static CompletableFuture<MaintenanceResult> run(Supplier<GameControlService.Outcome> action) {
        return ApiMaintenance.onMain(() -> CompletableFuture.completedFuture(toResult(action.get())));
    }

    @Override
    public CompletableFuture<MaintenanceResult> start(String arena, String actor) {
        return run(() -> GameControlService.run(arena, Action.START, actor));
    }

    @Override
    public CompletableFuture<MaintenanceResult> forceStart(String arena, String actor) {
        return run(() -> GameControlService.run(arena, Action.FORCE_START, actor));
    }

    @Override
    public CompletableFuture<MaintenanceResult> stop(String arena, String actor) {
        return run(() -> GameControlService.run(arena, Action.STOP, actor));
    }

    @Override
    public CompletableFuture<MaintenanceResult> forceStop(String arena, String actor) {
        return run(() -> GameControlService.run(arena, Action.FORCE_STOP, actor));
    }

    @Override
    public CompletableFuture<MaintenanceResult> nextPhase(String arena, String actor) {
        return run(() -> GameControlService.run(arena, Action.NEXT_PHASE, actor));
    }

    @Override
    public CompletableFuture<MaintenanceResult> broadcast(String arena, String actor, String message) {
        return run(() -> GameControlService.broadcast(arena, actor, message));
    }

    @Override
    public CompletableFuture<MaintenanceResult> destroyBed(String arena, String team, String actor) {
        return run(() -> GameControlService.destroyBed(arena, team, actor));
    }

    @Override
    public CompletableFuture<MaintenanceResult> eliminateTeam(String arena, String team, String actor) {
        return run(() -> GameControlService.eliminateTeam(arena, team, actor));
    }

    @Override
    public CompletableFuture<MaintenanceResult> setUpgradeLevel(String arena, String team, String upgrade, int level, String actor) {
        return run(() -> GameControlService.setUpgradeLevel(arena, team, upgrade, level, actor));
    }

    @Override
    public CompletableFuture<MaintenanceResult> setArmorTrim(String arena, String team, ArmorTrim trim, String actor) {
        return run(() -> GameControlService.setArmorTrim(arena, team, trim, actor));
    }

    @Override
    public CompletableFuture<MaintenanceResult> clearArmorTrim(String arena, String team, String actor) {
        return run(() -> GameControlService.clearArmorTrim(arena, team, actor));
    }

    @Override
    public CompletableFuture<MaintenanceResult> endGame(String arena, String winnerTeam, String actor) {
        return run(() -> GameControlService.endGame(arena, winnerTeam, actor));
    }

    @Override
    public CompletableFuture<MaintenanceResult> setTeam(String arena, UUID player, String team, String actor) {
        return run(() -> GameControlService.setPlayerTeam(arena, player, team, actor));
    }

    @Override
    public CompletableFuture<MaintenanceResult> eliminatePlayer(String arena, UUID player, String actor) {
        return run(() -> GameControlService.eliminatePlayer(arena, player, actor));
    }

    @Override
    public CompletableFuture<MaintenanceResult> respawnPlayer(String arena, UUID player, String actor) {
        return run(() -> GameControlService.respawnPlayer(arena, player, actor));
    }

    @Override
    public CompletableFuture<MaintenanceResult> setPhaseTime(String arena, int seconds, String actor) {
        return run(() -> GameControlService.setPhaseTime(arena, seconds, actor));
    }

    @Override
    public CompletableFuture<MaintenanceResult> setCountdown(String arena, int seconds, String actor) {
        return run(() -> GameControlService.setCountdown(arena, seconds, actor));
    }

    @Override
    public CompletableFuture<MaintenanceResult> forfeitRejoin(String arena, UUID player, String actor) {
        return run(() -> GameControlService.forfeitRejoin(arena, player, actor));
    }
}
