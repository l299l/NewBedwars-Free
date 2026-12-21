package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.api.events.ArenaSetupEvent;
import com.l299l.newbedwars.api.events.ArenaCreatedEvent;
import com.l299l.newbedwars.api.events.ArenaDeletedEvent;
import com.l299l.newbedwars.api.events.PlayerLanguageChangeEvent;
import com.l299l.newbedwars.api.display.NametagVisibility;
import com.l299l.newbedwars.api.events.ArenaChatEvent;
import com.l299l.newbedwars.api.events.ArenaMessageEvent;
import com.l299l.newbedwars.api.events.GeneratorDropEvent;
import com.l299l.newbedwars.api.events.ShopCloseEvent;
import com.l299l.newbedwars.api.events.ShopOpenEvent;
import com.l299l.newbedwars.apiimpl.view.ApiGenerator;
import com.l299l.newbedwars.arena.generators.Generator;
import com.l299l.newbedwars.api.events.ArenaStateChangeEvent;
import com.l299l.newbedwars.api.events.BedsDestroyedEvent;
import com.l299l.newbedwars.api.events.BossBarUpdateEvent;
import com.l299l.newbedwars.api.events.ChatFormatEvent;
import com.l299l.newbedwars.api.events.ArenaCountdownEvent;
import com.l299l.newbedwars.api.events.GamePhaseChangeEvent;
import com.l299l.newbedwars.api.events.GameStartingEvent;
import com.l299l.newbedwars.api.events.GeneratorUpgradeEvent;
import com.l299l.newbedwars.api.events.NametagUpdateEvent;
import com.l299l.newbedwars.api.events.NetworkArenasUpdateEvent;
import com.l299l.newbedwars.api.events.NetworkJoinRequestEvent;
import com.l299l.newbedwars.api.events.PartyChangeEvent;
import com.l299l.newbedwars.api.events.NewBedwarsReloadEvent;
import com.l299l.newbedwars.api.events.PlayerDeathArenaEvent;
import com.l299l.newbedwars.api.events.PlayerRespawnArenaEvent;
import com.l299l.newbedwars.api.events.PlayerSendToLobbyEvent;
import com.l299l.newbedwars.api.events.PlayerSpectateEvent;
import com.l299l.newbedwars.api.events.PlayerStatsChangeEvent;
import com.l299l.newbedwars.player.PlayerStats;
import com.l299l.newbedwars.api.events.ScoreboardUpdateEvent;
import com.l299l.newbedwars.api.events.ShopItemStackEvent;
import com.l299l.newbedwars.api.events.TablistSortEvent;
import com.l299l.newbedwars.api.events.TablistUpdateEvent;
import com.l299l.newbedwars.api.events.TeamEliminatedEvent;
import com.l299l.newbedwars.api.events.TeamsAssignedEvent;
import com.l299l.newbedwars.api.events.TrapTriggerEvent;
import com.l299l.newbedwars.api.view.ArenaState;
import com.l299l.newbedwars.api.view.GeneratorKind;
import com.l299l.newbedwars.api.view.NetworkArenaView;
import com.l299l.newbedwars.apiimpl.view.ApiArena;
import com.l299l.newbedwars.apiimpl.view.ApiArenaGroup;
import com.l299l.newbedwars.api.events.MapChosenEvent;
import com.l299l.newbedwars.api.events.MapVoteEvent;
import com.l299l.newbedwars.apiimpl.view.ApiParty;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.generators.GeneratorType;
import com.l299l.newbedwars.arena.group.ArenaGroup;
import com.l299l.newbedwars.apiimpl.view.ApiTeam;
import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.TeamView;
import com.l299l.newbedwars.api.events.ArenaResetEvent;
import com.l299l.newbedwars.api.events.ArmorEquipEvent;
import com.l299l.newbedwars.api.events.BedBreakEvent;
import com.l299l.newbedwars.api.events.GameEndEvent;
import com.l299l.newbedwars.api.events.GameStartEvent;
import com.l299l.newbedwars.api.events.LeaveReason;
import com.l299l.newbedwars.api.events.PlayerJoinArenaEvent;
import com.l299l.newbedwars.api.events.PlayerKillEvent;
import com.l299l.newbedwars.api.events.PlayerLeaveArenaEvent;
import com.l299l.newbedwars.api.events.ShopPurchaseEvent;
import com.l299l.newbedwars.api.events.TeamPickEvent;
import com.l299l.newbedwars.api.events.TeamUpgradeEvent;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.join.JoinRefusal;
import com.l299l.newbedwars.arena.group.VoteOption;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.common.protocol.payload.TargetKind;
import com.l299l.newbedwars.parties.Party;
import com.l299l.newbedwars.parties.PartyManager;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.PluginManager;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class ApiEvents {
    private ApiEvents() {}

    private static ArenaView view(IArena arena) {
        return new ApiArena(arena);
    }

    private static TeamView view(Team team) {
        return team == null ? null : new ApiTeam(team);
    }

    private static <E extends Event> E call(E event) {
        PluginManager manager;
        try {
            manager = Bukkit.getPluginManager();
        } catch (NullPointerException e) {
            return event;
        }
        if (manager != null) manager.callEvent(event);
        return event;
    }

    static ArenaState state(GameStatus status) {
        if (status == null) return null;
        return switch (status) {
            case waiting -> ArenaState.WAITING;
            case starting -> ArenaState.STARTING;
            case playing -> ArenaState.PLAYING;
            case ending -> ArenaState.ENDING;
            case restarting -> ArenaState.RESTARTING;
        };
    }

    public static ItemStack shopItemStack(Player player, String itemName, ShopItemStackEvent.Use use,
                                          ItemStack item) {
        if (player == null || item == null) return item;
        IArena arena = ArenaRegistry.byWorld(player.getWorld());
        Team team = arena == null ? null : arena.getTeam(player);
        return call(new ShopItemStackEvent(player, itemName, use, item,
                arena == null ? null : view(arena), view(team))).getItem();
    }

    public static void stateChange(IArena arena, GameStatus previous,
                                   GameStatus next) {
        call(new ArenaStateChangeEvent(view(arena), state(previous), state(next)));
    }

    public static void teamsAssigned(IArena arena) {
        call(new TeamsAssignedEvent(view(arena)));
    }

    public static void respawn(IArena arena, Player player, Team team) {
        call(new PlayerRespawnArenaEvent(view(arena), player, view(team)));
    }

    public static boolean spectate(IArena arena, Player player, PlayerSpectateEvent.Reason reason) {
        return !call(new PlayerSpectateEvent(view(arena), player, reason)).isCancelled();
    }

    public static boolean gameStarting(IArena arena, boolean forced, GameStartingEvent.Stage stage) {
        return call(new GameStartingEvent(view(arena), forced, stage)).isCancelled();
    }

    public static void countdown(IArena arena, int secondsLeft) {
        call(new ArenaCountdownEvent(view(arena), secondsLeft));
    }

    public static boolean trapTrigger(IArena arena, Team team, Player enemy, String trap) {
        return !call(new TrapTriggerEvent(view(arena), view(team), enemy, trap)).isCancelled();
    }

    public static void partyChange(PartyManager manager, Party party,
                                   UUID player, PartyChangeEvent.Change change) {
        call(new PartyChangeEvent(
                new ApiParty(manager, party), player, change));
    }

    public static void networkArenasUpdate(Collection<NetworkArenaView> arenas) {
        call(new NetworkArenasUpdateEvent(Collections.unmodifiableCollection(arenas)));
    }

    public static boolean networkJoinRequest(Player player, TargetKind kind, String target) {
        NetworkJoinRequestEvent.Kind k = switch (kind) {
            case ANY -> NetworkJoinRequestEvent.Kind.ANY;
            case GROUP -> NetworkJoinRequestEvent.Kind.GROUP;
            case ARENA -> NetworkJoinRequestEvent.Kind.ARENA;
            case REJOIN -> NetworkJoinRequestEvent.Kind.REJOIN;
            case SPECTATE -> NetworkJoinRequestEvent.Kind.SPECTATE;
        };
        return !call(new NetworkJoinRequestEvent(player, k, target)).isCancelled();
    }

    public static void gameStart(IArena arena) {
        call(new GameStartEvent(view(arena)));
    }

    public static void gameEnd(IArena arena, Team winner, GameEndEvent.Reason reason, List<UUID> winners) {
        call(new GameEndEvent(view(arena), view(winner), reason, winners));
    }

    public static PlayerDeathArenaEvent playerDeath(IArena arena, Player victim, Player killer, DamageCause cause,
                                                    boolean finalDeath, Team dragonTeam, int respawnDelay,
                                                    List<ItemStack> drops) {
        return call(new PlayerDeathArenaEvent(view(arena), victim, killer, cause, finalDeath, view(dragonTeam),
                respawnDelay, drops));
    }

    public static void reload(NewBedwarsReloadEvent.Stage stage) {
        call(new NewBedwarsReloadEvent(stage));
    }

    public static PlayerSendToLobbyEvent sendToLobby(Player player, PlayerSendToLobbyEvent.Reason reason, Location target) {
        return call(new PlayerSendToLobbyEvent(player, reason, target));
    }

    public static void arenaReset(IArena arena, ArenaResetEvent.Stage stage) {
        call(new ArenaResetEvent(view(arena), stage));
    }

    public static boolean playerJoin(IArena arena, Player player, boolean rejoin) {
        PlayerJoinArenaEvent event = call(new PlayerJoinArenaEvent(view(arena), player, rejoin));
        if (!event.isCancelled()) return true;
        Component message = event.getCancelMessage();
        if (message != null) {
            player.sendMessage(message);
            JoinRefusal.shown(player.getUniqueId());
        }
        return false;
    }

    public static boolean teamPick(IArena arena, Player player, Team team, Team previous, List<Player> moved) {
        return !call(new TeamPickEvent(view(arena), player, team == null ? null : view(team), previous == null ? null : view(previous), moved)).isCancelled();
    }

    public static int mapVote(IArena host, Player player, IArena voted) {
        return weight(call(new MapVoteEvent(view(host), player, view(voted))));
    }

    public static int mapVote(IArena host, Player player, VoteOption voted) {
        if (!voted.isRemote()) return mapVote(host, player, voted.localArena());
        return weight(call(new MapVoteEvent(view(host), player, null, voted.remoteArena())));
    }

    private static int weight(MapVoteEvent event) {
        return event.isCancelled() ? 0 : event.getWeight();
    }

    public static void mapChosen(IArena host, ArenaGroup group, IArena chosen) {
        call(new MapChosenEvent(view(host), new ApiArenaGroup(group), view(chosen)));
    }

    public static void mapChosen(IArena host, ArenaGroup group, VoteOption chosen) {
        if (!chosen.isRemote()) {
            mapChosen(host, group, chosen.localArena());
            return;
        }
        call(new MapChosenEvent(view(host), new ApiArenaGroup(group), null, chosen.remoteArena()));
    }

    public static void playerLeave(IArena arena, Player player, LeaveReason reason) {
        call(new PlayerLeaveArenaEvent(view(arena), player, reason));
    }

    public static boolean bedBreak(IArena arena, Team team, Player breaker) {
        Location bed = team.getTeamBed() == null ? null : team.getTeamBed().getLocation();
        if (bed == null) bed = new Location(null, 0, 0, 0);
        return !call(new BedBreakEvent(view(arena), view(team), breaker, bed)).isCancelled();
    }

    public static void playerKill(IArena arena, Player victim, Player killer, boolean finalKill, DamageCause cause,
                                  Team dragonTeam, Location victimLocation, ItemStack weapon, boolean voidDeath,
                                  List<Player> assisters) {
        call(new PlayerKillEvent(view(arena), victim, killer, finalKill, cause, view(dragonTeam), victimLocation,
                weapon, voidDeath, assisters));
    }

    private static boolean listening(HandlerList handlers) {
        return handlers.getRegisteredListeners().length > 0;
    }

    public static Component arenaMessage(IArena arena, String messageKey, Player viewer, Component text) {
        if (!listening(ArenaMessageEvent.getHandlerList())) return text;
        ArenaMessageEvent event = call(new ArenaMessageEvent(view(arena), messageKey, viewer, text));
        return event.isCancelled() ? null : event.getText();
    }

    public static ItemStack generatorDrop(IArena arena, Generator generator, ItemStack item) {
        if (arena == null || !listening(GeneratorDropEvent.getHandlerList())) return item;
        GeneratorDropEvent event = call(new GeneratorDropEvent(view(arena), new ApiGenerator(generator), item));
        return event.isCancelled() ? null : event.getItem();
    }

    public static boolean shopOpen(IArena arena, Player player, ShopOpenEvent.Kind kind, Team team) {
        return !call(new ShopOpenEvent(view(arena), player, kind, view(team))).isCancelled();
    }

    public static void shopClose(IArena arena, Player player, ShopOpenEvent.Kind kind, Team team) {
        call(new ShopCloseEvent(view(arena), player, kind, view(team)));
    }

    public static int shopPurchase(IArena arena, Player player, String item, ShopPurchaseEvent.Kind kind, String priceType,
                                   int price, Team team) {
        ShopPurchaseEvent event = call(new ShopPurchaseEvent(view(arena), player, item, kind, priceType, price, view(team)));
        return event.isCancelled() ? -1 : event.getPrice();
    }

    public static boolean teamUpgrade(IArena arena, Team team, String upgrade, int newLevel, Player buyer) {
        return !call(new TeamUpgradeEvent(view(arena), view(team), upgrade, newLevel, buyer)).isCancelled();
    }

    public static void phaseChange(IArena arena, String previous, String next, boolean forced) {
        call(new GamePhaseChangeEvent(view(arena), previous, next, forced));
    }

    public static Component[] tablistUpdate(Player player, IArena arena, String layout,
                                                                     Component header,
                                                                     Component footer,
                                                                     Component listName) {
        TablistUpdateEvent event = call(new TablistUpdateEvent(
                player, arena == null ? null : view(arena), layout, header, footer, listName));
        if (event.isCancelled()) return null;
        return new Component[]{event.getHeaderComponent(), event.getFooterComponent(),
                event.getPlayerListNameComponent()};
    }

    public static ScoreboardUpdateEvent scoreboardUpdate(Player player, IArena arena, String scoreboard,
                                                                                         Component title,
                                                                                         List<Component> lefts,
                                                                                         List<Component> rights) {
        ScoreboardUpdateEvent event = call(new ScoreboardUpdateEvent(
                player, arena == null ? null : view(arena), scoreboard, title, lefts, rights));
        return event.isCancelled() ? null : event;
    }

    public static BossBarUpdateEvent bossBarUpdate(IArena arena, String bossBar, Player viewer,
                                                                                   Component text,
                                                                                   BarColor color, BarStyle style) {
        BossBarUpdateEvent event = call(new BossBarUpdateEvent(
                arena == null ? null : view(arena), bossBar, viewer, text, color, style));
        return event.isCancelled() ? null : event;
    }

    public static boolean arenaChat(IArena arena, Player player, String message, Component component,
                                    boolean teamChat, Team team) {
        return !call(new ArenaChatEvent(view(arena), player, message, component, teamChat, view(team))).isCancelled();
    }

    public static NametagUpdateEvent nametagUpdate(Player viewer, Player target, IArena arena,
                                                                                   Component prefix,
                                                                                   Component suffix,
                                                                                   NametagVisibility visibility) {
        return call(new NametagUpdateEvent(viewer, target, arena == null ? null : view(arena),
                prefix, suffix, visibility));
    }

    public static Component chatFormat(IArena arena, Player sender, Player reader, Team team,
                                                                boolean teamChat, Component format) {
        ChatFormatEvent event = call(new ChatFormatEvent(
                arena == null ? null : view(arena), sender, reader, view(team), teamChat, format));
        return event.isCancelled() ? null : event.getFormat();
    }

    public static String tablistSort(Player viewer, Player target, IArena arena, String rankKey) {
        return call(new TablistSortEvent(viewer, target, arena == null ? null : view(arena),
                rankKey)).getRankKey();
    }

    public static void bedsDestroyed(IArena arena, List<Team> teams) {
        List<TeamView> views = new ArrayList<>();
        for (Team team : teams) views.add(view(team));
        call(new BedsDestroyedEvent(view(arena), Collections.unmodifiableList(views)));
    }

    public static void teamEliminated(IArena arena, Team team) {
        call(new TeamEliminatedEvent(view(arena), view(team)));
    }

    public static void generatorUpgrade(IArena arena, GeneratorType type, int level) {
        GeneratorKind kind = switch (type) {
            case DIAMOND -> GeneratorKind.DIAMOND;
            case EMERALD -> GeneratorKind.EMERALD;
            case OTHER -> GeneratorKind.CUSTOM;
            default -> GeneratorKind.BASIC;
        };
        call(new GeneratorUpgradeEvent(view(arena), kind, level));
    }

    public static ItemStack[] armorEquip(IArena arena, Player player, ItemStack[] armor) {
        return call(new ArmorEquipEvent(view(arena), player, armor)).getArmor();
    }

    public static void arenaSetup(IArena arena, Player player, ArenaSetupEvent.Stage stage) {
        call(new ArenaSetupEvent(view(arena), player, stage));
    }

    public static void arenaCreated(IArena arena) {
        call(new ArenaCreatedEvent(view(arena)));
    }

    public static void arenaDeleted(IArena arena) {
        call(new ArenaDeletedEvent(view(arena)));
    }

    public static boolean hasStatsListeners() {
        return listening(PlayerStatsChangeEvent.getHandlerList());
    }

    public static void statsChange(UUID player, PlayerStats before, PlayerStats after) {
        if (!hasStatsListeners()) return;
        for (String stat : PlayerStats.COLUMNS) {
            long old = before.get(stat);
            long value = after.get(stat);
            if (old != value) call(new PlayerStatsChangeEvent(player, stat, old, value));
        }
    }

    public static void languageChange(UUID id, String previous, String next) {
        if (Bukkit.getServer() == null) return;
        Player player = Bukkit.getPlayer(id);
        if (player != null) call(new PlayerLanguageChangeEvent(player, previous, next));
    }
}
