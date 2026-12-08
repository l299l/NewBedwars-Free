# Getting started

Everything in the `com.l299l.newbedwars.api` package and its subpackages (`view`, `edit`, `command`, `registry`, `events`, `game`, `maintenance`, `shop`, `mode`, `tablist`, `scoreboard`, `bossbar`, `text`, `display`) is the stable contract for addons. All other packages are internal and can change in any update.

> [!IMPORTANT]
> **New in 2.9-beta (API version 2)**, nothing was removed, 2.9-beta needs Java 21 and Paper 1.21.4 or newer:
>
> - [Texts](text.md): `getText()` (`TextService`) parses and renders texts with Adventure components, resolves messages and registers placeholders with a scope (`SERVER`, `PLAYER`, `ARENA`, `TEAM`) and addon languages. `String` texts you pass are parsed like language files: MiniMessage, `&` codes and `&#RRGGBB` can be mixed.
> - [Display](display.md): `Component` overloads for `AddonBossBar.setText`, `BossBarService.show` and the tab list, scoreboard, boss bar and chat events; `getNametags()` (`NametagService`) and `getBelowNames()` (`BelowNameService`); new events `NametagUpdateEvent`, `ChatFormatEvent` and `TablistSortEvent`.
> - `TeamView`: `getTextColor()`, `getColorId()`, `getDisplayNameComponent()` and `getShortName()`; `getColor()` (`ChatColor`) is deprecated. `TeamEditor.setColorId` and `ArenaEditor.createTeam(name, colorId)` replace the `ChatColor` variants.
> - `ModeInfo.scoreboards()`: the `Scoreboards` of a mode in `modes.yml`.
> - `ArenaChatEvent.getMessageComponent()`.
> - [Armor trims](arenas.md): `TeamView.getArmorTrim()`, `GameControl.setArmorTrim` / `clearArmorTrim` (per team, until the arena resets).
> - [Blocked commands](data-and-events.md): `getArenaCommandMode()`, `getArenaCommands()` and `isCommandBlocked(Player, String)` for the `ArenaCommands` list.

> [!IMPORTANT]
> **New in 2.8-beta:**
>
> - [API version](#api-version): `NewBedwarsAPI.getApiVersion()`, and the [compatibility rules](#compatibility) for the stable releases.
> - [Shop items](registering.md#shop-items): `ShopItem` has `commands`, `openGui`, `givePermission` and `priceMaterial` for the new `COMMANDS`, `OPEN_GUI` and `GIVE_PERM` actions and `priceType` `OTHER` (the 12-argument constructor still works).
> - `ShopGui.closeOnTransaction` and `CommandContext.SETUP_BUILDING` are marked for removal in 3.0.0.
> - [Players](players.md#players-join-spectate-leave): `join`, `spectate`, `leave` and `sendToLobby` with a `JoinResult`.
> - [Parties](players.md#parties): `getParty(Player)` (`PartyView`) and `PartyChangeEvent`.
> - [Messages and languages](players.md#messages-and-languages): `getLanguage`, `getMessage` and `registerMessages` for translated addon texts.
> - [Statistics](players.md#statistics-and-leaderboards): `getStats(UUID)`, `loadStats(UUID)` and `addStat` to count stats for addon game modes.
> - [Game modes](shop-and-modes.md#game-modes): `getModes()` (`ModeService`) lists the modes and phase lists of `modes.yml` and applies a mode to a waiting arena; `ArenaView.getGeneratorConfig()` and `getGamePhases()`.
> - [Game control](arenas.md#game-control): `destroyBed`, `eliminateTeam` and `setUpgradeLevel`.
> - [Display](display.md): custom placeholders, tab lists (`TablistService`, `TablistUpdateEvent`), scoreboards (`ScoreboardService`, `ScoreboardUpdateEvent`) and boss bars (`BossBarService`, `BossBarUpdateEvent`).
> - [Game modes](shop-and-modes.md#game-modes) can also be created and saved through the API (`saveMode` and related methods).
> - `TeamPickEvent`: fired when a player picks a team in the waiting lobby (cancellable).
> - New [events](data-and-events.md#events): `ArenaStateChangeEvent` (also the countdown start and cancel), `TeamsAssignedEvent`, `PlayerRespawnArenaEvent`, `PlayerSpectateEvent`, `TrapTriggerEvent`, `PartyChangeEvent`. `ShopPurchaseEvent` has `getTeam()` and `setPrice(int)`; `BedBreakEvent.getBreaker()` is null when the bed was destroyed through `destroyBed`.
> - Custom generators: `GeneratorKind.CUSTOM`, `GeneratorView.getCustomId()`, `ArenaView.getCustomGeneratorIds()` and `ArenaEditor.addCustomGenerator(id, location)`. Before, custom generators were reported as `BASIC`.
> - Team display names: `TeamEditor.setDisplayName` / `TeamView.getDisplayName()` change the name players see (e.g. `Lime` for a team `Red` that got a lime color) without renaming the team.
> - `ShopItemStackEvent`: change or replace the item stack of a shop item per player, both the menu icon and the item the player gets.
> - `ArenaView.getMaxPlayers()`, `getTeam(Player)` and `isSpectator(Player)`; `ShopLogic.perform(player, arena, itemName)` tells the logic which shop item was used.

Pages of the addon API documentation:

- [Reading data and events](data-and-events.md): reading data, events, extra data
- [Registering your own content](registering.md): phase actions, shop item logic, shop items, armor tiers, upgrades and traps, subcommands
- [Arenas](arenas.md): editing arenas, arena maintenance, game control
- [Players](players.md): join, spectate and leave, parties, statistics and leaderboards, messages and languages
- [Texts](text.md): parsing and rendering, messages, languages and placeholders with components
- [Display](display.md): placeholders, tab list, scoreboards, boss bars, name tags, below-name text
- [Shop editor and game modes](shop-and-modes.md)
- [Full example](example.md)

## Compatibility

From the first stable release (**3.0.0**) NewBedwars uses `MAJOR.MINOR.PATCH` version numbers, and the API follows these rules:

| Release | Example | What can change in the API |
|---|---|---|
| Patch | 3.0.0 → 3.0.1 | Nothing. Bug fixes only |
| Minor | 3.0 → 3.1 | Only additions: new methods, events, enum values, registries, record components (the old record constructor is kept). An addon built for 3.0 keeps working on every 3.x |
| Major | 3.x → 4.0 | Members that were deprecated may be removed |

- **Deprecation first.** Anything that will be removed is marked `@Deprecated(forRemoval = true)` (your compiler warns about it), its javadoc names the replacement, and it stays for at least one minor release. It is removed only in the next major version.
- **Components.** Since 2.9-beta the display methods also take Adventure `Component`s (part of the Paper API). The `String` methods stay and do the same as before; the text you pass is parsed with the same parser NewBedwars uses for its language files. `String` getters return the text with `§` colour codes.
- **Interfaces you implement** (`AddonCommand`, `ShopLogic`, `PhaseActionHandler`, `UpgradeDefinition.Effect`) only get new methods with a default implementation. All other interfaces (`ArenaView`, `ShopEditor`, ...) are implemented by NewBedwars and can get new methods in any minor release, so don't implement them yourself.
- **Enums can get new values** in a minor release (for example a new `CommandContext` or `StatType`). Give every `switch` over an API enum a `default` branch.
- **Not covered:** everything outside `com.l299l.newbedwars.api`, and behaviour that a bug fix corrects.
- **2.9-beta needs Java 21 and Paper 1.21.4 or newer**; the API module is compiled for Java 21 and uses Paper API types (`Component`, `TextColor`). Addons for 2.8-beta and older keep working on 2.9-beta when they run on Paper 1.21.4 or newer. When you recompile a 2.8 addon against 2.9-beta, a call like `event.setHeader(null)` or `bar.setText(null)` is ambiguous because every `String` setter now has a `Component` overload; write `(String) null` or `Component.empty()`.
- **Deprecated in 2.9-beta** (they keep working and will be removed in 3.0.0): `TeamView.getColor()`, `TeamEditor.setColor(ChatColor)` and `ArenaEditor.createTeam(String, ChatColor)`; use the colour id and `TextColor` variants.
- **Before 3.0.0** (the 2.x-beta versions) the API could still change between releases. Besides the three 2.9-beta deprecations above, two more members will be removed in 3.0.0: `ShopGui.closeOnTransaction` (always `false`) and `CommandContext.SETUP_BUILDING` (use `SETUP_AUTOMATIC`).

### API version

`api.getApiVersion()` returns a number that goes up by one in every release that adds something to the API. Check it to find out whether a feature exists on the server your addon runs on:

```java
if (api.getApiVersion() >= 2) {
    // 2.9-beta or newer: getText(), getNametags(), Component overloads, ...
}
```

| API version | NewBedwars |
|---|---|
| 1 | 2.8-beta |
| 2 | 2.9-beta: Components, `TextService`, name tags, `ChatFormatEvent`, `TablistSortEvent`, team color ids, armor trims, blocked command list |

`getApiVersion()` itself exists from 2.8-beta. To support older versions, catch `NoSuchMethodError` or compare `api.getVersion()`.

## Setup

Add the dependency from [JitPack](https://jitpack.io/#l299l/NewBedwars-Free) with `provided` scope:

```xml
<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>

<dependencies>
    <dependency>
        <groupId>com.github.l299l.NewBedwars-Free</groupId>
        <artifactId>newbedwars-api</artifactId>
        <version>v2.9-beta</version>
        <scope>provided</scope>
    </dependency>
</dependencies>
```

Then depend on the plugin in `plugin.yml`:

```yaml
name: MyAddon
main: com.example.MyAddon
version: 1.0
api-version: "1.21"
depend: [NewBedwars]
```

Get the API in `onEnable` (it throws `IllegalStateException` when NewBedwars is not enabled). It is also registered in Bukkit's `ServicesManager`:

```java
NewBedwarsAPI api = NewBedwarsAPI.get();
// or: Bukkit.getServicesManager().load(NewBedwarsAPI.class)
```

## Rules and good practice

- Call the API from the main thread (`join`, `spectate`, `leave`, `sendToLobby`, `addStat` and `registerShopItem` throw `IllegalStateException` on another thread). Exceptions that may be called from any thread: `getMaintenance()`, `getGameControl()` and `getShop()` (the work runs on the main thread, the futures complete there), and the stats futures `getLeaderboard`, `loadStats` and `findPlayers` (with MySQL they complete on a database thread, so switch to the main thread before using Bukkit).
- Events fire on the main thread; keep handlers fast.
- Do not teleport players to the lobby yourself: NewBedwars does it through `PlayerSendToLobbyEvent`, so network setups keep working.
- Do not hold on to worlds from `ArenaView#getWorld()`; fetch it again after `ArenaResetEvent` stage `POST`.
- Registrations are tied to your plugin; no cleanup code is needed on disable.
