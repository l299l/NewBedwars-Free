# Getting started

Everything in the `com.l299l.newbedwars.api` package and its subpackages (`view`, `edit`, `command`, `registry`, `events`, `game`, `maintenance`, `shop`, `mode`, `tablist`, `scoreboard`, `bossbar`, `text`, `display`, `chat`, `party`, `group`) is the stable contract for addons. All other packages are internal and can change in any update.

> [!IMPORTANT]
> **NewBedwars 3.0.0 has API version 3.** It needs Java 21 and Paper 1.21.4 or newer. Members deprecated in the beta versions are gone, so addons that use them must be rebuilt; see [Migrating from API 2](#migrating-from-api-2). New in 3.0:
>
> - [Arenas](arenas.md): build protection, gamerules, start countdown, game control, team info, generators and drops, setup events, map votes and groups.
> - [Events](data-and-events.md#events): player death, game end reason and winners, kill details, assists.
> - [Players](players.md): join refusal messages, spectate reasons, parties and party plugins, languages, player data and stats.
> - [Shop](shop-and-modes.md#shops-and-shop-items): open shops, create and give shop items.
> - [Display](display.md): arena messages per player, team chat.
> - [Rules for addons](#rules-for-addons): `unregister*`, the thread rule, view lifetime.

Pages of the addon API documentation:

- [Reading data and events](data-and-events.md): reading data, events and when they fire, extra data
- [Registering your own content](registering.md): phase actions, shop item logic, shop items, armor tiers, upgrades and traps, subcommands
- [Arenas](arenas.md): editing arenas, building, game control, generators, groups, arena maintenance
- [Players](players.md): join, spectate and leave, parties, statistics, player data, messages and languages
- [Texts](text.md): parsing and rendering, messages, languages and placeholders
- [Display](display.md): tab list, scoreboards, boss bars, name tags, below-name text, chat
- [Shop editor and game modes](shop-and-modes.md)
- [Full example](example.md)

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
        <version>v3.0.0</version>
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

## Rules for addons

### Registering and cleaning up

- Every `register*` method takes your plugin as `owner`. A key that is already taken (by NewBedwars, another addon or yourself) throws `IllegalArgumentException` before anything changes. Keys ignore case and surrounding spaces. The one exception is [`registerPartyProvider`](players.md#party-plugins): the last one registered is the active one.
- Everything you register is removed when your plugin is disabled, or when you call `api.unregisterAll(plugin)`. Only your own registrations are removed. So you don't need cleanup code in `onDisable`.
- Each registration has an `unregister*` counterpart, see [Removing registrations](registering.md#removing-registrations).
- Registrations survive `/bw reload`. Don't register again.
- `registerShopItem` writes into `items.yml`, so that item stays.

### When your code throws

When NewBedwars calls your code (phase action, shop logic, command, upgrade effect, trap, placeholder) and it throws a `RuntimeException` or a `LinkageError`, the error is caught and logged **once per addon and callback** with your addon's name, and the game continues: other phase actions still run, a failed shop logic counts as not used (but a bought upgrade or trap charge is still used up). A `NoSuchMethodError` usually means the addon was built for an older API. Don't rely on the catch.

### Threads

**Only methods that change something need the server main thread.** They throw `IllegalStateException` on another thread.

- Reading is safe from any thread: view getters, lookups and `get*` methods never throw because of the thread and return copies. The result can be momentarily stale. A `Player` returned by a view is a live Bukkit object, so off the main thread only use what Bukkit allows (such as `getName`).
- The methods of `GameControl`, `ArenaMaintenance`, `ShopEditor`, `ModeService`, and `setStat`, `resetStats` and `loadPlayerData` can be called from any thread: the work runs on the main thread and the future completes there.
- `getLeaderboard`, `loadStats` and `findPlayers` can be called from any thread. With MySQL the future completes on a database thread, so switch to the main thread before using Bukkit.
- `createShopItem` needs the main thread.
- Events and your callbacks run on the main thread (a placeholder resolver can also run elsewhere, so it must only read). Keep them fast.

### Views can become stale

`ArenaView`, `TeamView` and the other views are live: they read the current data. A new object is made for every call, so compare them with `equals` (arena name, or arena and team name), never with `==`.

- `isValid()` is `false` after the arena was deleted, unloaded or replaced by `/bw reload` (for a team also after it was removed).
- Don't keep views across `NewBedwarsReloadEvent`; after stage `POST` look arenas up again by name.
- A map reset keeps views valid but replaces the world, so never keep `getWorld()`.

```java
@EventHandler
public void onReload(NewBedwarsReloadEvent e) {
    if (e.getStage() == NewBedwarsReloadEvent.Stage.POST) refreshCachedArenas();
}
```

### Other rules

- Only NewBedwars fires its events. The event constructors are internal and not part of the API.
- Do not teleport players to the lobby yourself: use `api.sendToLobby`, so network setups keep working.

## Compatibility

NewBedwars uses `MAJOR.MINOR.PATCH` version numbers, and from **3.0.0** the API follows these rules:

| Release | Example | What can change in the API |
|---|---|---|
| Patch | 3.0.0 → 3.0.1 | Nothing. Bug fixes only |
| Minor | 3.0 → 3.1 | Only additions: new methods, events, enum values, registries, record components (the old record constructor is kept). An addon built for 3.0 keeps working on every 3.x |
| Major | 3.x → 4.0 | Members that were deprecated may be removed |

- **Deprecation first.** Anything that will be removed is marked `@Deprecated(forRemoval = true)`, its javadoc names the replacement, and it stays for at least one minor release. It is removed only in the next major version.
- **Interfaces you implement** (`AddonCommand`, `ShopLogic`, `PhaseActionHandler`, `UpgradeDefinition.Effect`, `UpgradeDefinition.Trap`, `PlaceholderResolver`, `PartyProvider`, and `PartyView` when your party provider returns one) only get new methods with a default implementation. All other interfaces (`ArenaView`, `ShopEditor`, ...) are implemented by NewBedwars and can get new methods in any minor release, so don't implement them yourself.
- **Enums can get new values** in a minor release. Give every `switch` over an API enum a `default` branch.
- **Null rules.** Parameters and return values are non-null unless annotated `@Nullable`. Returned collections are never `null`.
- **Not covered:** everything outside `com.l299l.newbedwars.api`, and behaviour that a bug fix corrects.

### API version

`api.getApiVersion()` returns a number that goes up by one in every release that adds something to the API:

```java
if (api.getApiVersion() >= 3) {
    // 3.0.0 or newer
}
```

| API version | NewBedwars |
|---|---|
| 1 | 2.8-beta |
| 2 | 2.9-beta |
| 3 | 3.0.0 |

`getApiVersion()` itself exists from 2.8-beta. To support older versions, catch `NoSuchMethodError` or compare `api.getVersion()`.

## Migrating from API 2

Removed members:

| Removed | Use instead |
|---|---|
| `TeamView.getColor()` | `getColorId()` (vanilla colour name) or `getTextColor()` (colour players see) |
| `TeamEditor.setColor(ChatColor)` | `setColorId(String)` |
| `ArenaEditor.createTeam(String, ChatColor)` | `createTeam(name, colorId)` |
| `CommandContext.SETUP_BUILDING` | `SETUP_AUTOMATIC` |
| `ShopGui.closeOnTransaction` | nothing (it never had an effect); drop the argument |
| Older `ShopGui`, `ShopItem` and `ModeInfo` constructors | the full record constructor, or `ShopItem.of(...)` |
| `ModeInfo.getScoreboards()` | `ModeInfo.scoreboards()` |
| `NewBedwarsAPI.registerPlaceholder`, `TablistService.registerPlaceholder`, `TextPlaceholder`, `TablistPlaceholder` | [`getText().registerPlaceholder(owner, name, scope, resolver)`](text.md#placeholders-with-a-scope) |
| `ScoreboardService.setPlayerScoreboard`, `clearPlayerScoreboard`, `hide`, `show` without an owner | the same methods with your plugin as first argument |
| `TablistService.setPlayerLayout`, `clearPlayerLayout` without an owner | the same methods with your plugin as first argument |

Behaviour that changed:

- `PlayerSpectateEvent` now fires for every way of becoming a spectator, also death and game end. Check [`getReason()`](players.md#join-refusals-and-spectating).
- `ArenaChatEvent` fires before the message is delivered and can be cancelled.
- `GameEndEvent` also fires when a running game is cut short; check `getReason()`.
- `ArmorEquipEvent.getArmor()` returns a copy. Changing the array does nothing; call `setArmor`.
- A literal `null` for name tag and below-name texts is ambiguous (there are `String` and `Component` overloads). Call `clear` instead.
