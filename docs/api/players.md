# Players

See [Getting started](index.md) for how to get `NewBedwarsAPI api` and the dependency.

## Players: join, spectate, leave

The same paths as the commands, so parties, rejoining, events and messages work as usual. Call them on the server thread with an arena of this server (`IllegalArgumentException` otherwise; in network mode use [`requestNetworkJoin`](data-and-events.md#network-actions-lobby-servers) on a lobby server).

| Method | Does |
|---|---|
| `join(player, arena)` | like `/bw join <arena>`: a party leader brings the party, a player who left this arena's running game rejoins. The `newbedwars.bw.join` permission is **not** checked, so your addon decides who may join |
| `spectate(player, arena)` | like `/bw spectate <arena>`, without the `newbedwars.bw.spectate` permission |
| `leave(player)` | takes the player out of the arena they play, wait or spectate in and sends them to the lobby (during a game they can rejoin when rejoining is on); `false` when they are in no arena |
| `sendToLobby(player)` | `leave` for a player in an arena, otherwise a teleport to the lobby through `PlayerSendToLobbyEvent` (reason `ADDON`); `false` when there is no lobby or the teleport was cancelled |
| `isInGame(player)` | the player is alive in a `PLAYING` arena (not waiting, spectating or respawning), e.g. for anti-cheat plugins |

`join` and `spectate` return a `JoinResult`, and the player also gets the usual chat message:

| `JoinResult` | Meaning |
|---|---|
| `JOINED`, `REJOINED`, `SPECTATING` | done (`isSuccess()` is `true`) |
| `NOT_PARTY_LEADER`, `PARTY_TOO_BIG`, `PARTIES_NOT_ALLOWED` | party rules |
| `ALREADY_IN_ARENA`, `NOT_ENABLED`, `FULL` | the player or the arena |
| `RUNNING`, `ENDING`, `RESTARTING` | the game state does not allow joining (spectate a `RUNNING` game instead) |
| `NOT_RUNNING`, `SPECTATORS_DISABLED` | spectating only |
| `CANCELLED` | an addon cancelled `PlayerJoinArenaEvent` or `PlayerSpectateEvent` |
| `FAILED` | anything else, e.g. the rejoin place is gone or the player plays in another arena |

```java
api.getArena("Castle").ifPresent(arena -> {
    JoinResult result = api.join(player, arena);
    if (result == JoinResult.RUNNING) api.spectate(player, arena);
});
```

## Join refusals and spectating

When you cancel `PlayerJoinArenaEvent`, set your own message so the player learns why. It replaces the generic "arena is full" or "rejoin failed" text. In a party every refused member gets their own message.

```java
@EventHandler
public void onJoin(PlayerJoinArenaEvent e) {
    if (banned.contains(e.getPlayer().getUniqueId())) {
        e.setCancelled(true);
        e.setCancelMessage(Component.text("You are banned from this arena", NamedTextColor.RED));
    }
}
```

`PlayerSpectateEvent` fires for every way of becoming a spectator. Only `JOIN_AS_SPECTATOR` can be cancelled; `setCancelled` does nothing for the other reasons.

| `getReason()` | When |
|---|---|
| `JOIN_AS_SPECTATOR` | someone who is not playing starts watching (`/bw spectate`, the menu, `api.spectate`) |
| `DEATH` | the player died and waits for the respawn |
| `FINAL_DEATH` | the player died without a bed |
| `ELIMINATED` | the player or team was put out by an admin or the API |
| `GAME_END` | the game ended and the players watch the end |

## Parties

`api.getParty(player)` returns the player's `PartyView` (`getLeader`, `getMembers`, `getOnlineMembers`, `contains`, `size`). It is a live view. In network mode the proxy keeps the parties and this is the copy it sends to the server.

`PartyChangeEvent` fires after a party on this server changed, with `getChange()`: `CREATED` (`getPlayer()` is the leader's UUID), `JOINED`, `LEFT`, `KICKED`, `LEADER_CHANGED` (`getPlayer()` is the new leader) and `DISBANDED` (`getPlayer()` is null, the party is empty). Changes that arrive from the proxy don't fire it.

```java
@EventHandler
public void onParty(PartyChangeEvent e) {
    if (e.getChange() == PartyChangeEvent.Change.JOINED) {
        e.getParty().getOnlineMembers().forEach(p -> p.sendMessage("A new member joined your party"));
    }
}
```

### Changing parties

`api.getParties()` returns `PartyService`, which does what `/party` does (same checks, messages and events, no permission check): `createParty`, `invite`, `accept(target, leader)`, `leave`, `kick`, `disband` and `transferLeader`. Server thread only. Each returns a `PartyResult`: `SUCCESS`, `SELF`, `ALREADY_IN_PARTY`, `NOT_IN_PARTY`, `NOT_LEADER`, `NOT_MEMBER`, `NO_INVITE`, `TOO_MANY_INVITES`, `TARGET_OFFLINE` or `UNAVAILABLE` (network mode).

```java
if (api.getParties().invite(leader, target) == PartyResult.SUCCESS) {
    api.getParties().accept(target, leader);
}
```

### Party plugins

A party plugin can register a `PartyProvider`. Its answer then replaces NewBedwars' own parties for joining arenas, party size, team assignment, team picks and moving together after a map vote. It does not change `/party`, party chat placeholders, `getParty` or `PartyChangeEvent`, and it is ignored in network mode.

```java
api.registerPartyProvider(this, uuid -> {
    MyParty party = myParties.of(uuid);
    if (party == null) return null;
    return new PartyView() {
        @Override
        public UUID getLeader() {
            return party.leader();
        }

        @Override
        public List<UUID> getMembers() {
            return party.members();
        }
    };
});
```

Return `null` for "no party". A party that does not contain the player counts as no party. If the provider throws, the NewBedwars party is used. Several providers form a stack: the last registered one is active. Remove yours with `unregisterPartyProvider(this)`.

## Statistics and leaderboards

| Method | Returns |
|---|---|
| `getStats(name)` / `getStats(UUID)` | `PlayerStatsView` of a player this server has loaded (online or joined since start), zeros otherwise |
| `getLeaderboard(StatType, limit)` | `CompletableFuture<List<LeaderboardEntry>>` (`getName()`, `getStats()`), best first, ties by name; `limit` 1 to 100 |
| `loadStats(name)` / `loadStats(UUID)` | `CompletableFuture<Optional<PlayerStatsView>>`, also for offline players; empty when the player never played |
| `findPlayers(prefix, limit)` | `CompletableFuture<List<String>>` names starting with `prefix` (case-insensitive) |
| `addStat(UUID, name, StatType, amount)` | adds `amount` (1 or more) to one stat and saves it like the stats of a game. Stats can't be lowered with it. Server thread only |

`PlayerStatsView` has `getWins`, `getLosses`, `getKills`, `getDeaths`, `getFinalKills`, `getBedsBroken`, `getGamesPlayed`, `getWinStreak`, `getBestWinStreak`, `getPlaytimeSeconds`, `getFirstPlayed` and `getLastPlayed` (epoch milliseconds, 0 = unknown).

`StatType` ranks: `WINS`, `LOSSES`, `KILLS`, `DEATHS`, `FINAL_KILLS`, `BEDS_BROKEN`, `GAMES_PLAYED` (`stat.of(view)` reads the value). With JSON storage the data comes from memory; with MySQL storage the database is asked on its own thread. Never block the server thread on the future.

```java
api.getLeaderboard(StatType.WINS, 10).thenAccept(top ->
        top.forEach(e -> getLogger().info(e.getName() + ": " + e.getStats().getWins())));

// an addon game mode counts its own wins
api.addStat(winner.getUniqueId(), winner.getName(), StatType.WINS, 1);
```

`addStat` changes only the stat you pass; a win doesn't add a game played, so add `GAMES_PLAYED` yourself when it should count as a game. It does not change the win streak.

To turn off stats for a whole game, use [`ArenaView.setStatsRecorded`](data-and-events.md#game-end).

### Changing stats

`setStat(UUID, stat, value, actor)` and `resetStats(UUID, actor)` set saved values, e.g. for admin tools. `actor` is written to the console log. `stat` is one of `wins`, `losses`, `kills`, `deaths`, `final_kills`, `beds_broken`, `games_played`, `win_streak`, `best_win_streak`, `playtime_seconds`, `first_played`, `last_played`. Both return a `CompletableFuture<MaintenanceResult>`: an unknown stat or a negative or too large value is `INVALID_NAME`, `resetStats` without any stats is `NOT_FOUND`.

```java
api.setStat(uuid, "win_streak", 0, "MyAddon").thenAccept(result -> {
    if (!result.isSuccess()) getLogger().warning(result.message());
});
```

`PlayerStatsChangeEvent` fires after a saved stat changed (game result, `addStat`, `setStat`, `resetStats`), once per stat, with `getPlayerId()`, `getStat()`, `getOldValue()` and `getNewValue()`. With MySQL it also fires for offline players, and only for changes made on this server.

## Player data

Addons can keep their own data per player. It is saved with the player data (JSON or MySQL), namespaced by plugin name, and stays when your addon is disabled.

```java
ExtraData data = api.getPlayerData(this, player);      // the player must be online
data.set("kits", data.getInt("kits", 0) + 1);

api.loadPlayerData(this, uuid).thenAccept(stored ->    // also offline players; completes on the main thread
        getLogger().info("kits: " + stored.getInt("kits", 0)));
```

- `ExtraData` stores `String`, `int`, `double` and `boolean` values. Reads are safe from any thread; `set` and `remove` need the main thread. Changes are saved automatically.
- Limits: a key has 1 to 64 characters and no trailing space, a value is at most 64 KB, and an addon keeps at most 256 keys per player. `set` throws `IllegalArgumentException` beyond that.
- **With MySQL the data arrives shortly after a player joins.** Until then `getPlayerData` returns the defaults and `set` and `remove` throw `IllegalStateException`. Use `loadPlayerData` to wait for it, for example in a join handler.

## Messages and languages

Players choose their language with `/lang`. Addons can use the same language for their own texts:

| Method | Returns / does |
|---|---|
| `getLanguage(player)` | the player's language code |
| `getLanguages()` | codes of the loaded language files (`en`, `pl`, `de`, `es`, `fr`, `ru`) |
| `setLanguage(player, code)` | changes and saves the language like `/bw lang` (no cooldown or message); `false` for an unknown code. Server thread only |
| `getMessage(player, key)` | the message in the player's language: one your addon registered, or a NewBedwars message; missing translations fall back to English, unknown keys give `""`. `&` colours are translated |
| `getMessage(player, key, replacements)` | the same with placeholders replaced, e.g. `Map.of("/player/", name)` |
| `registerMessages(owner, language, messages)` | adds your messages for one language (calling it again replaces that language). Register `en` at least |
| `unregisterMessages(owner, language)` | removes your messages of one language |

```java
api.registerMessages(this, "en", Map.of("MyAddon-Welcome", "&aWelcome, /player/!"));
api.registerMessages(this, "pl", Map.of("MyAddon-Welcome", "&aWitaj, /player/!"));

player.sendMessage(api.getMessage(player, "MyAddon-Welcome", Map.of("/player/", player.getName())));
```

Addon messages win over NewBedwars messages with the same key, so give your keys a prefix. `PlayerLanguageChangeEvent` (`getPlayer()`, `getOldLanguage()`, `getNewLanguage()`) fires after an online player changed their language, not for the first language on join.

`api.getText().message(player, key, values)` returns the same message as a `Component`. See [Texts](text.md#messages-and-languages).
