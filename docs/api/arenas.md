# Arenas

See [Getting started](index.md) for how to get `NewBedwarsAPI api` and the dependency.

## Editing arenas

`api.edit(arena)` returns an `ArenaEditor`. It only works while the arena is `WAITING` (otherwise `IllegalStateException`); invalid input throws `IllegalArgumentException`. Locations must be in the arena world. All editor methods need the server thread. Changes are saved shortly after, or call `save()`.

```java
ArenaEditor editor = api.edit(arena);
editor.setMinPlayers(2);
TeamEditor red = editor.createTeam("Red", "RED");               // a vanilla colour name
red.setSpawn(spawnLoc);
red.setBed(bedLoc);                          // a bed must be placed there
red.setShop(shopLoc, EntityType.VILLAGER);
red.setUpgrades(upgLoc, EntityType.VILLAGER);
red.setGenerator(genLoc);
red.setBaseRegion(baseCorner1, baseCorner2);
red.setBuildProtection(protCorner1, protCorner2);
editor.addGenerator(GeneratorKind.DIAMOND, diamondLoc);
editor.addCustomGenerator("gapple", appleLoc); // an id from ArenaView#getCustomGeneratorIds()
editor.removeGenerator(0);                   // index in ArenaView#getGenerators()
editor.removeTeam("Blue");
editor.setWaitingRegion(lobbyCorner1, lobbyCorner2);
editor.setRespawnTime(5);
editor.setGamerule(Gamerule.ALLOW_SPECTATORS, false);
editor.save();
```

`ArenaEditor`: `setMinPlayers`, `setMaxInTeam`, `setWaitingSpawn`, `setWaitingRegion`, `setWaitingTime` and `setRespawnTime` (seconds, not negative), `setQuickVoidY` (null removes it), `createTeam(name, colorId)`, `getTeam`, `removeTeam`, `addGenerator` (`DIAMOND`/`EMERALD`), `addCustomGenerator(id, location)`, `removeGenerator`, `setShopGui` / `setUpgradeGui` (ids of GUIs in `data/guis/`), `setGamePhases(id)`, `setGeneratorConfig(id)`, `setScoreboard(state, id)` (state `Waiting`, `InGame` or `Ending`; null id = default), `setTablist(layoutId)`, `setResourcePack(url, hash)` (SHA-1 as 40 hex characters; null url removes the pack), `setGamerule`, `save`.
`TeamEditor`: `setColorId(String)` (a vanilla colour name such as `RED` or `LIGHT_PURPLE`, any capitalization), `setDisplayName` (1 to 32 characters without colour codes or line breaks, `null` = show the name again), `setSpawn`, `setBed`/`clearBed`, `setShop`/`clearShop`, `setUpgrades`/`clearUpgrades`, `setGenerator`/`clearGenerator`, `setBaseRegion`, `setBuildProtection`.

### Setup mode

`ArenaSetupEvent` fires after a player entered (`START`) or left (`FINISH`) setup mode. A disconnect keeps the player in setup mode, so no `FINISH` fires then. `ArenaCreatedEvent` and `ArenaDeletedEvent` fire when arenas are added or removed at runtime.

```java
@EventHandler
public void onSetup(ArenaSetupEvent e) {
    if (e.getStage() == ArenaSetupEvent.Stage.START) e.getPlayer().sendMessage("Setting up " + e.getArena().getName());
}
```

### Team colors and display names

> [!NOTE]
> A team color is one of the 16 vanilla colors, given by name (`"RED"`, `"LIGHT_PURPLE"`, ...): `TeamView.getColorId()` and `TeamEditor.setColorId`. What players actually see comes from `teams.yml` (any hex colour, a gradient, a short name): read it with `TeamView.getTextColor()`, `getDisplayNameComponent()` and `getShortName()`.

A team keeps the name it was created with (`getName()`): the arena file, commands and upgrades use it. When your addon gives teams other colors, set a display name too, so players don't see a lime team called "Red". Chat, titles, the scoreboard, NPC names and `%newbedwars_team%` show the display name.

```java
TeamEditor red = api.edit(arena).getTeam("Red").orElseThrow();
red.setColorId("GREEN");
red.setDisplayName("Lime");
```

## Team information

`TeamView` has `isValid`, `getName`, `getDisplayName`, `getDisplayNameComponent`, `getShortName`, `getColorId`, `getTextColor`, `getArmorTrim`, `getWoolMaterial`, `getBedMaterial`, `getSpawn` and `getBed` (null when not set), `getShopLocation`, `getUpgradesLocation`, `getGenerator` (the island generator), `getBase`, `getBuildProtection`, `getExtra(Plugin)` and:

| Method | Returns |
|---|---|
| `getPlayers()` / `getAlivePlayers()` | team members, also those waiting to respawn / only those playing now |
| `getEliminatedPlayers()` | UUIDs of members who are out (a player who can still rejoin is not listed) |
| `isAlive()`, `isBedDestroyed()` | whether the team has players, whether the bed is gone |
| `getBedBrokenAt()` | when the bed was destroyed (epoch milliseconds), `-1` otherwise |
| `getUpgradeLevel(name)` / `getUpgradeLevels()` | level of one upgrade or trap / all upgrades above 0, traps excluded |
| `getQueuedTraps()` | traps waiting to trigger, one entry per charge |

## Building and protection

Players can only break blocks that were placed during the game. If your addon sets blocks (a bridge, a rescue platform), mark them, otherwise players can't break them and explosions leave them standing. Marks are cleared when the arena resets.

```java
Block block = player.getLocation().subtract(0, 1, 0).getBlock();
if (arena.canBuild(player, block.getLocation())) {
    block.setType(Material.SLIME_BLOCK);
    arena.markPlacedBlock(block.getLocation());
}
```

| `ArenaView` | Does |
|---|---|
| `isPlacedBlock` / `markPlacedBlock` / `unmarkPlacedBlock(location)` | read and change the marks (changing needs the server thread) |
| `canBuild(player, location)` | the rules of the block place listener: `PLAYING`, the player plays, not in a team base and not near a generator |
| `isInTeamBase(location)` | inside any team's build protection area |
| `isNearGenerator(location)` | within 2 blocks of a diamond, emerald or custom generator |

`TeamView.getBase()` and `getBuildProtection()` are `Optional<Region>` (`min()`, `max()`, `contains(location)`); `isInBase` and `isInBuildProtection` check one location.

## Gamerules

`Gamerule` lists the boolean arena rules of `/bw arena gamerule` (`RANDOM_TEAMS`, `ALLOW_PARTIES`, `ALLOW_SPECTATORS`, `ALLOW_TEAM_CHAT`, `TEAM_SELECTION`, `MAP_VOTE`, ...). Read them with `arena.getGamerule(rule)` or `getGamerules()`; change them with `ArenaEditor.setGamerule`. `getKey()` is the name in the arena file and `Gamerule.byKey(name)` finds it. New constants can be added.

## Start countdown

`GameStartingEvent` lets you delay or veto a start:

- `COUNTDOWN`: before the countdown begins. Cancelling keeps the arena `WAITING`; it is asked again at the next join.
- `START`: the countdown ended or an admin forced the start, nothing has changed yet. Cancelling a countdown returns the arena to `WAITING`; cancelling a forced start only refuses it.

`ArenaCountdownEvent` then fires every second; `arena.getCountdown()` is the number of seconds left (`-1` otherwise). Change it with `GameControl.setCountdown`.

```java
@EventHandler
public void onStarting(GameStartingEvent e) {
    if (!e.isForced() && e.getArena().getPlayers().size() < 4) e.setCancelled(true);
}
```

## Generators

`arena.getGenerators()` lists the diamond, emerald and custom generators; `team.getGenerator()` the island generator. `GeneratorView`: `getKind`, `getCustomId`, `getLocation`, `getTeam`, `getLevel` (0 for custom), `getMaxAmounts`, `getSpawnDelay` (seconds) and `getDroppedItems` (since the game started).

`GeneratorDropEvent` fires before every drop. Cancel it or set an empty item and nothing drops; set another item to replace the drop. `getItem()` is a copy.

```java
@EventHandler
public void onDrop(GeneratorDropEvent e) {
    if (e.getGenerator().getKind() != GeneratorKind.DIAMOND) return;
    ItemStack item = e.getItem();
    item.setAmount(item.getAmount() * 2);
    e.setItem(item);
}
```

## Groups and map votes

Arena groups are the maps players vote between after a game. `api.getGroups()` / `getGroup(name)` return `ArenaGroupView`: `getName`, `getArenaNames`, `getArenas`, `getDisplayItem`, `getProblems`, `getVotes` and `getVote` (the latest open vote). Groups can be changed on the server thread:

```java
api.createGroup("solo", Material.GRASS_BLOCK);
GroupResult result = api.addArenaToGroup("solo", "Castle");
```

`createGroup`, `deleteGroup`, `addArenaToGroup` and `removeArenaFromGroup` return a `GroupResult`: `SUCCESS`, `INVALID_NAME`, `NAME_IS_ARENA`, `INVALID_ITEM`, `EXISTS`, `NOT_FOUND`, `ARENA_NOT_FOUND`, `ALREADY_IN_GROUP`, `IN_OTHER_GROUP`, `INCOMPATIBLE` (other team count or size), `NOT_IN_GROUP` or `UNAVAILABLE` (groups are managed by the network lobby). On a lobby server `addArenaToGroup` also takes `server:arena`.

`MapVoteView`: `getArenaName`, `getVotes` (votes per arena, or `server/arena`), `isOpen`, `getClosesAt`, `getSecondsLeft`. A vote can count several times:

```java
@EventHandler
public void onVote(MapVoteEvent e) {
    if (e.getPlayer().hasPermission("myaddon.doublevote")) e.setWeight(2);   // 1 to 100
}
```

## Changing shop items per player

`ShopItemStackEvent` lets you change what a shop item shows and gives, per player. It fires for the menu icon (`Use.ICON`) and for the item the player gets (`Use.GIVEN`), so both match. Keep the item meta when you replace the stack: it holds the name, the description and the key NewBedwars uses to recognise its items.

```java
@EventHandler
public void onShopItem(ShopItemStackEvent e) {
    if (!e.getItemName().equals("Wood")) return;
    if (e.getTeam().map(t -> t.getColorId().equals("RED")).orElse(false)) {
        ItemStack planks = new ItemStack(Material.MANGROVE_PLANKS, e.getItem().getAmount());
        planks.setItemMeta(e.getItem().getItemMeta());
        e.setItem(planks);
    }
}
```

Wool, glass, terracotta and the other team-colored blocks are already in the team color.

## Arena maintenance

`api.getMaintenance()` returns `ArenaMaintenance`, the arena actions of `/bw arena` for addons such as a web panel. The same checks as the commands apply (e.g. nothing is changed while players are in the arena).

| Method | Does |
|---|---|
| `enable(arena)` / `disable(arena)` | like `/bw arena enable/disable` (disable sends waiting players out) |
| `backup(arena)` | saves the arena file and map; `detail()` is the backup id |
| `listBackups(arena)` | `List<ArenaBackup>` (`id`, `hasArenaFile`, `hasMap`), newest first |
| `restore(arena, backupId)` | restores file and map; `backupId` null = newest |
| `export(arena)` | zip with arena file + map in `getExportFolder()`; `detail()` is its path |
| `importArena(fileName)` | loads a zip from `getExportFolder()`; the new arena is disabled |
| `copy(arena, newName)` | copy with settings and map, joins the same group |
| `resetMap(arena)` | puts the map back to its saved state (completes when the reset started) |
| `delete(arena)` | deletes the arena file, world and saved map (backups are kept) |
| `getExportFolder()` | `plugins/NewBedwars/data/exports` |

Every action returns a `CompletableFuture<MaintenanceResult>`. The methods can be called from any thread: the work runs on the server thread (file copying in the background) and the future completes on the server thread. A refused action is a normal result, not an exception:

```java
api.getMaintenance().backup("castle").thenAccept(result -> {
    if (result.isSuccess()) getLogger().info("Backup " + result.detail());
    else getLogger().warning(result.code() + ": " + result.message());
});
```

`MaintenanceResult`: `code()` (`OK`, `NOT_FOUND`, `BUSY`, `ALREADY_DONE`, `NOT_READY`, `INVALID_NAME`, `NAME_TAKEN`, `UNAVAILABLE` on a `LOBBY` server, `FAILED`, `PARTIAL` = deleted but some files remain), `isSuccess()`, `arena()`, `message()` (the command's message in the server's default language, without colors) and `detail()` (backup id, export file, copy source or error text; may be null). `listBackups` completes exceptionally with `NoSuchElementException` for an unknown arena.

## Game control

`api.getGameControl()` returns `GameControl`, the actions of `/bw game` without a player in the arena. `actor` is the name players see in the messages (e.g. `"Panel: Alex"`).

| Method | Does | Refused (`NOT_READY`) when |
|---|---|---|
| `start(arena, actor)` | starts the countdown | the arena is not waiting |
| `forceStart(arena, actor)` | starts the game now | the arena is not waiting or starting |
| `setCountdown(arena, seconds, actor)` | sets the seconds left of the countdown (1 to 3600) | not counting down |
| `stop(arena, actor)` | ends the game as a draw (stats saved) | no game runs |
| `endGame(arena, winnerTeam, actor)` | ends the game with a winner (`null` = draw), the normal way | no game runs |
| `forceStop(arena, actor)` | stops and resets the arena at once | never |
| `nextPhase(arena, actor)` | skips to the next game phase | no game runs |
| `setPhaseTime(arena, seconds, actor)` | sets the seconds left of the phase (1 to 86400); `ALREADY_DONE` in the last phase | no game runs |
| `broadcast(arena, actor, message)` | sends `message` (`&` colours, 1 to 256 characters, `INVALID_NAME` otherwise) to all players and spectators | |
| `destroyBed(arena, team, actor)` | destroys the team's bed as if an enemy broke it (`BedBreakEvent` with a null breaker, can be cancelled: `FAILED`); `ALREADY_DONE` when the bed is gone | no game runs |
| `eliminateTeam(arena, team, actor)` | destroys the bed, makes the team's players spectators and runs the win check; `ALREADY_DONE` when the team is out | no game runs |
| `eliminatePlayer(arena, uuid, actor)` | puts one player out, like a death without a bed; `ALREADY_DONE` when already out | no game runs |
| `respawnPlayer(arena, uuid, actor)` | respawns a player who waits for the respawn | the player is not waiting |
| `setTeam(arena, uuid, team, actor)` | moves a player to another team that is still in the game (team size not checked); `ALREADY_DONE` when already there | not `PLAYING`, or the player is out or disconnected |
| `forfeitRejoin(arena, uuid, actor)` | ends the rejoin chance of a player who left; `NOT_FOUND` without one | |
| `setArmorTrim(arena, team, trim, actor)` | gives the team an armor trim (`org.bukkit.inventory.meta.trim.ArmorTrim`) instead of the one of `teams.yml`, until `clearArmorTrim` or the arena resets; a `null` trim is `INVALID_NAME` | no game runs |
| `clearArmorTrim(arena, team, actor)` | back to the `teams.yml` trim | no game runs |
| `setUpgradeLevel(arena, team, upgrade, level, actor)` | sets a team upgrade or the number of a trap for free; raising applies each level like a purchase, only traps can be lowered (`INVALID_NAME` otherwise, `NOT_FOUND` for an unknown upgrade). `TeamUpgradeEvent` is not fired | no game runs |

`arena`, `team` and `actor` are strings, players are UUIDs. Team names are matched without case; an unknown team, arena or player is `NOT_FOUND`. All return `CompletableFuture<MaintenanceResult>` like [arena maintenance](#arena-maintenance), can be called from any thread and run on the server thread.

```java
api.getGameControl().endGame(arena.getName(), "Red", "MyAddon")
        .thenAccept(result -> getLogger().info(result.message()));
```
