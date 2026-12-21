# Reading data and events

See [Getting started](index.md) for how to get `NewBedwarsAPI api` and the dependency.

## Reading data

`NewBedwarsAPI` hands out views. Reading them is safe from any thread. See [Views can become stale](index.md#views-can-become-stale) and never keep `ArenaView#getWorld()`: the world is replaced after every map reset.

| Method | Returns |
|---|---|
| `getVersion()` / `getApiVersion()` | plugin version / [API version](index.md#api-version) |
| `getArenas()` | all arenas |
| `getArena(String name)` / `getArena(World)` / `getArena(Player)` | `Optional<ArenaView>` (the player variant also finds spectators) |
| `isInGame(Player)` | the player is alive in a running game |
| `getGroups()` / `getGroup(String name)` | [arena groups](arenas.md#groups-and-map-votes) |
| `getSetupArena(Player)` / `getSetupPlayers()` | the arena a player is setting up; everyone in setup mode as `Map<Player, ArenaView>` |
| `getArenaCommandMode()` / `getArenaCommands()` / `isCommandBlocked(Player, String)` | the `ArenaCommands` setting (`OFF`, `BLACKLIST`, `WHITELIST`; lowercase names) and whether a command line (with or without `/`) would be blocked for that player, by the same rules as NewBedwars; `false` outside arenas |
| `getNetworkMode()` | `NONE`, `GAME` or `LOBBY` (`Network.Mode`) |
| `getNetworkArenas()` / `getNetworkArena(server, name)` | on `LOBBY` and `GAME` servers: the arenas of all game servers (`NetworkArenaView`: server, name, group, state, players, `isJoinable()`, `getFreeSlots()`); names ignore case |
| `getServerId()` | this server's name in the proxy, empty when not in network mode |
| `getNetworkRejoin(Player)` | on a `LOBBY` server: the network arena the player can still rejoin |
| `getStats(name)` / `getStats(UUID)` | `PlayerStatsView`, see [Statistics](players.md#statistics-and-leaderboards) |
| `getParty(Player)` / `getParties()` | see [Parties](players.md#parties) |
| `getLanguage(Player)` / `getLanguages()` / `getMessage(Player, key)` | see [Messages and languages](players.md#messages-and-languages) |
| `getText()` / `getNametags()` / `getBelowNames()` / `getChat()` | see [Texts](text.md) and [Display](display.md) |

**`ArenaView`**: `isValid`, `getName`, `getState` (`ArenaState`), `isEnabled`, `getWorld`, `getMinPlayers`, `getMaxInTeam`, `getMaxPlayers`, `getPlayers`, `getSpectators`, `isSpectator(Player)`, `getTeams`, `getTeam(name)`, `getTeam(Player)`, `getGamePlayer(UUID)`, `getGamePlayers`, `getRejoinPlayers`, `getCurrentPhase` / `getNextPhase` (null when none), `getPhaseTimeLeft`, `getPhaseDuration`, `getUpcomingPhases`, `getGameTime`, `getGameStartMillis`, `getCountdown`, `getWaitingSpawn`, `getWaitingRegion`, `getWaitingTime`, `getRespawnTime`, `getGamerule` / `getGamerules`, `getGenerators`, `getCustomGeneratorIds`, `getGeneratorConfig`, `getGamePhases`, `getShopGui`, `getUpgradeGui`, `getTablist`, `getScoreboardIds`, `getQuickVoidY`, `getLoadProblems`, `getSetupPlayers`, `getExtra(Plugin)`, `isStatsRecorded`, and the [build checks](arenas.md#building-and-protection).

**`TeamView`**: see [Teams](arenas.md#team-information).

**`GamePlayerView`**: `getPlayer`, `getName`, `getUuid`, `getTeam` (empty while the arena is waiting), `getKills`, `getFinalKills`, `getDeaths`, `getBedsBroken`, `getState`, `getRespawnSecondsLeft`, `getLastAttacker` (who hit them in the last 10 seconds), `getExtra(Plugin)`.

`getState()` is `ALIVE` (also in the waiting lobby), `RESPAWNING`, `SPECTATOR` (after the game ended), `ELIMINATED` (out of the game; only listed by `getGamePlayers()`) or `REJOIN_WAITING`. `getGamePlayer(uuid)` returns only players still in the game; `getGamePlayers()` also the finished ones. `getExtra` of a game player is data for the current game only: it is never saved, and is gone when the arena resets.

```java
arena.getGamePlayer(player.getUniqueId()).ifPresent(gp -> {
    if (gp.getState() == GamePlayerView.State.ALIVE) gp.getExtra(this).set("coins", gp.getExtra(this).getInt("coins", 0) + 1);
});
```

## Events

Normal Bukkit events: register a `Listener` as usual. All arena events have `getArena()`. **Every event fires on the main thread.** "Yes" under Cancel means the event fires before the change and cancelling stops it.

### Game

| Event | Cancel | When | Useful methods |
|---|---|---|---|
| `GameStartingEvent` | yes | stage `COUNTDOWN`: before the countdown; stage `START`: right before the game starts, see [Start countdown](arenas.md#start-countdown) | `getStage()`, `isForced()` |
| `ArenaCountdownEvent` | no | every second of the countdown, before title, chat and sound | `getSecondsLeft()` (1 or more) |
| `ArenaStateChangeEvent` | no | right after the arena state changed | `getPrevious()`, `getNext()` |
| `TeamsAssignedEvent` | no | at the start: players have teams, teams and generators not started yet | |
| `GameStartEvent` | no | teams and generators started | |
| `GamePhaseChangeEvent` | no | the phase switched (also the first phase, after `GameStartEvent`) | `getPrevious()` (null at the first), `getNext()`, `isForced()` |
| `GeneratorUpgradeEvent` | no | after a phase upgraded diamond or emerald generators | `getKind()`, `getLevel()` |
| `GeneratorDropEvent` | yes | before every drop of a generator, see [Generators](arenas.md#generators) | `getGenerator()`, `getItem()` / `setItem` |
| `BedBreakEvent` | yes | before a bed is removed (player or `destroyBed`) | `getTeam()`, `getBreaker()` (null for admin or API), `getLocation()` |
| `BedsDestroyedEvent` | no | after the bed destruction phase destroyed all beds | `getTeams()` |
| `TrapTriggerEvent` | yes | before one trap goes off; cancelled = the trap stays | `getTeam()`, `getEnemy()`, `getTrap()` |
| `TeamEliminatedEvent` | no | a team has no players left, before the win check | `getTeam()` |
| [`GameEndEvent`](#game-end) | no | after stats were saved, before the announcement | `getReason()`, `getWinner()`, `getWinners()` |
| `ArenaResetEvent` | no | `PRE` when the map reset starts, `POST` when the new world is ready | `getStage()` |

### Players in a game

| Event | Cancel | When | Useful methods |
|---|---|---|---|
| `PlayerJoinArenaEvent` | yes | before a player is admitted or rejoins | `getPlayer()`, `isRejoin()`, `setCancelMessage(Component)` |
| `PlayerSpectateEvent` | only joining to watch | before a player becomes a spectator | `getPlayer()`, [`getReason()`](players.md#join-refusals-and-spectating) |
| `PlayerLeaveArenaEvent` | no | at the start of leaving, before the lobby teleport | `getPlayer()`, `getReason()` (`COMMAND`, `DISCONNECT`, `KICKED`, `OTHER`) |
| `PlayerSendToLobbyEvent` | yes | before every teleport to the lobby; cancel to send the player yourself | `getPlayer()`, `getReason()`, `getTarget()` / `setTarget()` |
| `TeamPickEvent` | yes | before a team pick in the waiting lobby is stored | `getPlayer()`, `getTeam()`, `getPreviousTeam()` (both `Optional`), `getMovedPlayers()` |
| [`PlayerDeathArenaEvent`](#player-death) | yes | before a death is handled | see below |
| [`PlayerKillEvent`](#kills) | no | after resources and kill/death were counted | see below |
| `PlayerRespawnArenaEvent` | no | after the respawn: teleported, kit given | `getPlayer()`, `getTeam()` |
| `ArenaChatEvent` | yes | before an arena or team message is delivered | `getPlayer()`, `getMessage()`, `getMessageComponent()`, `isTeamChat()`, `getTeam()` |
| `ArenaMessageEvent` | yes | once per viewer for every arena broadcast, see [Arena messages](display.md#arena-messages) | `getViewer()`, `getMessageKey()`, `getText()` / `setText` |

### Shop

| Event | Cancel | When | Useful methods |
|---|---|---|---|
| `ShopOpenEvent` | yes | before the shop or upgrade menu opens (NPC or `openShop` / `openUpgrades`) | `getPlayer()`, `getKind()` (`SHOP`, `UPGRADES`), `getTeam()` |
| `ShopCloseEvent` | no | after the menu closed (not when switching category) | `getPlayer()`, `getKind()`, `getTeam()` |
| `ShopPurchaseEvent` | yes | before payment | `getPlayer()`, `getItemName()`, `getKind()` (`ITEM`, `ARMOR`, `TOOL`, `UPGRADE`), `getPriceType()`, `getPrice()` / `setPrice(int)`, `getTeam()` |
| `TeamUpgradeEvent` | yes | after `ShopPurchaseEvent`, before payment and the level change | `getTeam()`, `getUpgrade()`, `getNewLevel()`, `getBuyer()` |
| `ShopItemStackEvent` | no | when a shop item stack is built (icon or given item); not an `ArenaEvent` | `getPlayer()`, `getItemName()`, `getUse()`, `getItem()` / `setItem`, `getArena()`, `getTeam()` |
| `ArmorEquipEvent` | no | before armor is put on | `getPlayer()`, `getArmor()` (a copy), `setArmor(ItemStack[])` |

### Arenas, groups, parties, players, network

| Event | Cancel | When | Useful methods |
|---|---|---|---|
| `ArenaSetupEvent` | no | a player entered (`START`) or left (`FINISH`) setup mode | `getPlayer()`, `getStage()` |
| `ArenaCreatedEvent` | no | after creating, copying or importing an arena (not at startup, reload or restore) | |
| `ArenaDeletedEvent` | no | after an arena was deleted; the view is already invalid | |
| `NewBedwarsReloadEvent` | no | `PRE` before and `POST` after `/bw reload` (not at server start) | `getStage()` |
| `MapVoteEvent` | yes | before a map vote is stored | `getPlayer()`, `getVotedArena()`, `getVotedNetworkArena()`, `setWeight(int)` |
| `MapChosenEvent` | no | the winning map was chosen, before players move | `getGroup()`, `getChosenArena()`, `getChosenNetworkArena()` |
| `PartyChangeEvent` | no | after a party on this server changed | `getParty()`, `getPlayer()`, `getChange()` |
| `PlayerLanguageChangeEvent` | no | after a player changed language | `getOldLanguage()`, `getNewLanguage()` |
| `PlayerStatsChangeEvent` | no | after a saved stat changed | `getPlayerId()`, `getStat()`, `getOldValue()`, `getNewValue()` |
| `NetworkJoinRequestEvent` | yes | on a `LOBBY` server, before a join or rejoin request goes to the proxy | `getPlayer()`, `getKind()`, `getTarget()` |
| `NetworkArenasUpdateEvent` | no | on a `LOBBY` server, the network arena list changed | `getArenas()` |

The display events (`TablistUpdateEvent`, `ScoreboardUpdateEvent`, `BossBarUpdateEvent`, `NametagUpdateEvent`, `ChatFormatEvent`, `TablistSortEvent`) are on the [Display](display.md) page.

`PlayerSendToLobbyEvent` reasons: `LEFT_ARENA`, `LOBBY_COMMAND`, `JOINED_IN_ARENA_WORLD`, `MAP_RESET`, `ARENA_UNLOADED`, `ARENA_DELETED`, `SETUP_ENDED`, `SERVER_SHUTDOWN`, `RELOAD`, `ADDON`.

## Player death

`PlayerDeathArenaEvent` fires when a player in a running game is about to die, before resources are handed over and kills are counted. Order: death event, resources and kill/death counted, `PlayerKillEvent`, spectator, respawn countdown, `PlayerRespawnArenaEvent`.

- `getVictim()`, `getKiller()` (nullable), `getCause()`, `isFinalDeath()`, `getDragonTeam()`, `getDrops()` (copies of the victim's resources).
- `setRespawnDelay(seconds)`: the wait before respawning (values below 1 respawn on the next tick). Ignored on a final death.
- `setKeepResources(true)`: iron, gold, diamonds and emeralds are not given to the killer and come back at respawn. Ignored on a final death.
- Cancel it and the player survives with full health; no kill, death or `PlayerKillEvent`. NewBedwars does **not** move the player, so teleport them yourself (for example after a void death).

```java
@EventHandler
public void onDeath(PlayerDeathArenaEvent e) {
    if (e.getCause() == EntityDamageEvent.DamageCause.VOID && hasSecondChance(e.getVictim())) {
        e.setCancelled(true);
        e.getArena().getTeam(e.getVictim()).map(TeamView::getSpawn)
                .ifPresent(e.getVictim()::teleport);
        return;
    }
    e.setRespawnDelay(3);
}
```

## Kills

`PlayerKillEvent`: `getVictim()`, `getKiller()` (nullable), `isFinalKill()`, `getCause()` (`VOID` for every void death), `getDragonTeam()`, `getVictimLocation()` (below the world after a void death), `getWeapon()` (the killer's main hand item, nullable), `isVoid()` and `getAssisters()`.

Assisters are enemies who damaged the victim in the last 10 seconds, without the killer, most recent first.

```java
@EventHandler
public void onKill(PlayerKillEvent e) {
    e.getAssisters().forEach(p -> p.sendMessage("Assist on " + e.getVictim().getName()));
}
```

## Game end

`GameEndEvent` fires once per game, after the stats were saved and with the arena already `ENDING`.

| `getReason()` | Meaning |
|---|---|
| `WIN` | one team is left |
| `DRAW` | no team left, or ended as a draw |
| `MOST_KILLS` | the `END_GAME:MOST_KILLS` action, one team had the most |
| `FORCE_STOP` | `/bw game stop` or `GameControl.stop` (a draw) |
| `ARENA_DISABLED` | the arena was unloaded or deleted during the game |
| `OTHER` | force-stop, `/bw reload` or server shutdown |

With `ARENA_DISABLED` and `OTHER` there is no winner and no stats are saved. `getWinner()` is null without a winner. `getWinners()` are the UUIDs of the winning team's players who did not leave, the same players who get a win in the stats (empty on a draw).

A handler cannot change saved stats. To skip saving for a game (practice or event modes), turn it off before the end:

```java
@EventHandler
public void onStart(GameStartEvent e) {
    e.getArena().setStatsRecorded(this, false);
}
```

It goes back to `true` when the arena resets or your plugin is disabled. The server thread is required.

## Network actions (LOBBY servers)

```java
NewBedwarsAPI api = NewBedwarsAPI.get();
if (api.getNetworkMode() == NetworkMode.LOBBY) {
    // Same checks and messages as /bw join: permission, only the party admin, ...
    api.requestNetworkJoin(player, "solo");      // group, arena name, or null for any arena
    api.getNetworkRejoin(player).ifPresent(a -> api.requestNetworkRejoin(player));
}
```

Both return `false` when this is not a lobby server, a check failed, a `NetworkJoinRequestEvent` listener cancelled it, or the proxy can not be reached.

## Extra data

Store your own settings inside an arena or team. They are saved in the arena file and never touched by NewBedwars. Each addon has its own namespace (its plugin name).

```java
ExtraData data = arena.getExtra(this);
data.set("difficulty", 3);
int d = data.getInt("difficulty", 1);
```

Getters take a default; setters exist for `String`, `int`, `double`, `boolean`; also `has`, `remove`, `keys`. Changes are written to disk shortly after (no manual save). Reads are safe from any thread, writes need the main thread. For data about players see [Player data](players.md#player-data).
