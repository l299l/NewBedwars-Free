# Display

See [Getting started](index.md) for how to get `NewBedwarsAPI api` and the dependency.

## Placeholders

> [!IMPORTANT]
> **New in 2.8-beta.**

`api.registerPlaceholder(owner, name, placeholder)` adds one custom placeholder that works everywhere NewBedwars renders text: `{name}` in `tablists.yml`, and `/name/` in `scoreboards.yml`, `bossBars.yml` and the boss bars of addons (`BossBarService#show`).

```java
api.registerPlaceholder(this, "rank", (viewer, arena) -> ranks.of(viewer));
```

`TextPlaceholder#resolve(Player viewer, ArenaView arenaOrNull)` is called on the server thread every time a text using it is rendered, so keep it fast. `viewer` is the player the text is for (in a tab list `PlayerFormat` the player being listed). It is `null` for the boss bars of an arena and the lobby boss bar, because all players of the arena share one bar. The arena is `null` outside arenas. `&` colours in the result are translated afterwards; `null` counts as empty.

Since 2.9-beta this is a `SERVER` placeholder of the [text service](text.md), so it also works in messages, chat and holograms, and as `%newbedwars_name%`. To return a `Component`, or to limit a placeholder to players, arenas or teams, use `api.getText().registerPlaceholder` with a `PlaceholderScope` (see [Texts](text.md#placeholders-with-a-scope)).

A name is 1 to 32 letters, digits or `_`. `registerPlaceholder` throws `IllegalArgumentException` for other names, for names any of the three systems uses itself (compared ignoring case, e.g. `player`, `arena`, `teamColor`, `map`, `status`, `arena_name`) and for names that are already registered. An exception thrown by your placeholder is logged once per name and renders as empty text. Placeholders are removed when your plugin is disabled or on `unregisterAll(owner)`; they also survive `/bw reload`. Scoreboard lines and titles also apply PlaceholderAPI when it is installed.

The tab list has a shortcut, `api.getTablists().registerPlaceholder`, that adds `{name}` for the tab list only:

```java
api.getTablists().registerPlaceholder(this, "rank", (viewer, arena) -> ranks.of(viewer));
```

`TablistPlaceholder` has the same `resolve(Player viewer, ArenaView arenaOrNull)` as `TextPlaceholder`. In the `PlayerFormat` of a tab list the player is the one whose name is being listed, and the arena is `null` in the lobby.

## Components

> [!IMPORTANT]
> **New in 2.9-beta.**

All texts NewBedwars shows are Adventure components. The display APIs below take both: the `String` methods are parsed like language files (MiniMessage, `&` codes and `&#RRGGBB` mixed) and keep working as before; the `Component` overloads keep RGB colours, gradients, hover and click events that a `String` with `§` codes cannot carry. `String` getters return the text with `§` colour codes; the `...Component` getters return the component itself.

| Class | Component API (2.9-beta) |
|---|---|
| `AddonBossBar` | `setText(Component)` |
| `BossBarService` | `show(owner, player, Component, color, style, progress)`: the component is shown as it is, placeholders in it are not resolved |
| `TablistUpdateEvent` | `getHeaderComponent()` / `setHeader(Component)`, `getFooterComponent()` / `setFooter(Component)`, `getPlayerListNameComponent()` / `setPlayerListName(Component)` |
| `ScoreboardUpdateEvent` | `getTitleComponent()` / `setTitle(Component)`, `getLineComponents()` / `setLineComponents(List<Component>)`, `getRightComponents()`, `setRows(lines, rights)` |
| `BossBarUpdateEvent` | `getTextComponent()` / `setText(Component)`, `getViewer()` |
| `ArenaChatEvent` | `getMessageComponent()` |

`setTitle(null)` and similar calls with a bare `null` need a cast now that both overloads exist: `setTitle((String) null)`.

A sidebar line can have a right-aligned part (`{right}` in `scoreboards.yml`). `getLines()` contains it as `left{right}right`; with components, `getLineComponents()` holds the left part of each line and `getRightComponents()` the right part (`null` when a line has none). `setLineComponents` removes the right parts; use `setRows` to keep or change them.

```java
@EventHandler
public void onScoreboard(ScoreboardUpdateEvent e) {
    List<Component> left = e.getLineComponents();
    List<Component> right = e.getRightComponents();
    if (left.size() >= ScoreboardUpdateEvent.MAX_LINES) return;
    left.add(Component.text("Play on " + host, NamedTextColor.GRAY));
    right.add(null);
    e.setRows(left, right);
}
```

## Tab list

> [!IMPORTANT]
> **New in 2.8-beta.**

`api.getTablists()` returns `TablistService`, a view of the custom tab list (`tablists.yml`). Call it on the server thread.

| Method | Returns / does |
|---|---|
| `isEnabled()` | `Tablist.Enabled` from config.yml |
| `getLayouts()` | ids of the layouts in `tablists.yml`, sorted |
| `getDefaultLayout()` | `DefaultTablist` from config.yml |
| `getEffectiveLayout(arena)` | the layout an arena's players get: the arena's own (`ArenaView#getTablist()`), else the default, and `Default` when that layout doesn't exist. `null` gives the default |
| `isLobbyEnabled()` | whether players outside arenas get the `Lobby` tab list |
| `registerPlaceholder(owner, name, placeholder)` | adds `{name}` for the Header, Footer and PlayerFormat lines |
| `setPlayerLayout(player, layoutId)` / `clearPlayerLayout(player)` | a layout for one player |
| `refresh(player)` / `refresh(arena)` | renders now instead of at the next 1 second tick |

Custom placeholders for the tab list: see [Placeholders](#placeholders) above.

### Layouts per player

`setPlayerLayout(player, "Fancy")` makes the player see that layout instead of the arena's or the default one. It applies inside arenas only and is removed when the player leaves the arena, quits, or you call `clearPlayerLayout(player)`; it survives `/bw reload`. An unknown layout id throws `IllegalArgumentException`.

### Arena layout and modes

`ArenaView#getTablist()` is the layout id set on the arena (`/bw setTablist`), `null` = server default. `ArenaEditor#setTablist(layoutId)` changes it while the arena is waiting (`null` = default, an unknown id throws `IllegalArgumentException`); like the other setters it is saved with `save()` and it refreshes the tab list of the arena's players. Game modes carry it as `ModeInfo#tablist` (see [Game modes](shop-and-modes.md#game-modes)).

### Changing what is sent

`TablistUpdateEvent` is fired just before a changed header, footer or list name is sent to a player. It is not fired while the rendered tab list is unchanged, so it never runs every tick. Set the texts you want with `setHeader`, `setFooter` and `setPlayerListName` (`null` header/footer count as empty, a `null` list name shows the vanilla name), or cancel it to send nothing for this change. What your listener decides is only asked again when the rendered tab list changes or after `refresh`, so keep the result a function of the event's values or call `refresh` when your data changes.

```java
@EventHandler
public void onTablist(TablistUpdateEvent e) {
    e.setFooter(e.getFooterComponent().append(Component.newline()).append(Component.text("Play on " + host, NamedTextColor.GRAY)));
}
```

## Scoreboards

> [!IMPORTANT]
> **New in 2.8-beta.**

`api.getScoreboards()` returns `ScoreboardService`, a view of the sidebar scoreboards of `scoreboards.yml`. Call it on the server thread.

| Method | Returns / does |
|---|---|
| `getScoreboards()` | ids in `scoreboards.yml`, sorted |
| `isEnabled(id)` | whether the scoreboard exists and has `Enabled: true` |
| `getCurrentScoreboard(player)` | the id shown to the player now, `null` outside arenas, when hidden or disabled |
| `setPlayerScoreboard(player, id)` / `clearPlayerScoreboard(player)` | a scoreboard for one player instead of the one the arena state picks; an unknown id throws `IllegalArgumentException` |
| `hide(player)` / `show(player)` | removes the NewBedwars sidebar for the player (for addons that draw their own), or brings it back |
| `refresh(player)` | renders now instead of at the next 1 second tick |

The override and `hide` apply inside arenas only and are removed when the player leaves the arena or quits (`hide` also when you call `show`). An override for a scoreboard with `Enabled: false` shows nothing.

`ScoreboardUpdateEvent` is fired just before a changed title or lines are sent to a player. It is not fired while the rendered scoreboard is unchanged, so it never runs every tick. Set what you want with `setTitle` and `setLines` (at most 15 lines, otherwise `IllegalArgumentException`; equal lines are made unique automatically), or cancel it to send nothing for this change. The title in the event is already resolved for the player (colours, `&#RRGGBB` and PlaceholderAPI). A title you change replaces the animated `TitleEffect`. What your listener decides is only asked again when the rendered scoreboard changes or after `refresh`, so keep the result a function of the event's values or call `refresh` when your data changes.

```java
@EventHandler
public void onScoreboard(ScoreboardUpdateEvent e) {
    List<String> lines = e.getLines();
    if (lines.size() < 15) lines.add("&7" + host);
    e.setLines(lines);
}
```

## Boss bars

> [!IMPORTANT]
> **New in 2.8-beta.**

`api.getBossBars()` returns `BossBarService`. Call it on the server thread.

| Method | Returns / does |
|---|---|
| `getBossBars()` | ids in `bossBars.yml`, sorted |
| `isEnabled(id)` | whether the boss bar exists and has `Enabled: true` |
| `show(owner, player, text, color, style, progress)` | shows your own boss bar to one player and returns an `AddonBossBar`; `text` is a `String` or, since 2.9-beta, a `Component` |

```java
AddonBossBar bar = api.getBossBars().show(this, player, "&eEvent in /players/ players", BarColor.YELLOW, BarStyle.SOLID, 1.0);
bar.setProgress(0.5);
bar.remove();
```

The text supports `&` colours, the `/name/` placeholders of `bossBars.yml`, placeholders registered with `registerPlaceholder` and PlaceholderAPI when it is installed; a text with placeholders is resolved again every second. `AddonBossBar` has `getPlayer()`, `setText` (`String`, or `Component` since 2.9-beta; a component is shown as it is and not resolved), `setColor`, `setStyle`, `setProgress` (clamped to 0..1), `isVisible()` and `remove()`. A bar is removed when the player quits, leaves or changes the arena (if it was shown while the player was in one), when your plugin is disabled, on `unregisterAll(owner)` and when NewBedwars is disabled; `isVisible()` is then `false`.

`BossBarUpdateEvent` is fired when a boss bar of `bossBars.yml` switches to a new text (a step of its `Texts` cycle, or an arena starts showing it at a phase change), not for addon boss bars. Change `setText`, `setColor` and `setStyle`, or cancel it to keep the previous display for this step. A text you change is no longer refreshed every second until the next step. All players share one bar unless PlaceholderAPI is installed and a text of the bar contains `%`: then every player gets an own bar. A shared bar fires the event once per step and `getViewer()` is `null`; **since 2.9-beta** the own bars fire it once per step *for each viewer*, with `getViewer()` set to that player and the text already resolved for them, and what you change applies to that viewer only. (Before 2.9-beta it was fired once per step and the text still contained the `%...%` placeholders.)

## Name tags

> [!IMPORTANT]
> **New in 2.9-beta.**

`api.getNametags()` returns the `NametagService`: prefixes and suffixes for the name tag above a player, set by your addon. They win over the `Nametag` settings of `tablists.yml` and apply for every viewer.

```java
NametagService tags = api.getNametags();
tags.setPrefix(this, player, Component.text("[VIP] ", NamedTextColor.GOLD));
tags.setSuffix(this, player, Component.text(" *"));
tags.clear(this, player);
```

| Method | Does |
|---|---|
| `setPrefix(owner, target, Component)` / `setSuffix(owner, target, Component)` | sets the prefix or suffix of `target`; `null` or an empty component removes it (no prefix even when `tablists.yml` defines one) |
| `clear(owner, target)` | removes what `owner` set for `target`; the configured tag shows again |

The settings of an addon are removed when your plugin is disabled (or on `unregisterAll(owner)`), when the target quits and when the target leaves the arena they were in; settings made in the lobby stay until then. When several addons set a prefix for the same player, the one set last wins. Overrides show even when the `Nametag` of the layout is off; they need the tab list system (`Tablist.Enabled`, and the `Lobby` tab list for players outside arenas).

## Below-name text

> [!IMPORTANT]
> **New in 2.9-beta.**

`api.getBelowNames()` returns the `BelowNameService`: it replaces the text shown below a player's name (`BelowName.Format` of `tablists.yml`), for every viewer. The health value stays the score behind it. It only shows while `BelowName.Enabled` is on.

```java
api.getBelowNames().setText(this, player, Component.text("Level 12", NamedTextColor.GREEN));
api.getBelowNames().clear(this, player);
```

Like name tags, the text is removed when the owner is disabled, the target quits or leaves the arena; when several addons set a text, the last one wins.

## Events for the display

> [!IMPORTANT]
> **New in 2.9-beta.**

| Event | Cancellable | Fired | Useful methods |
|---|---|---|---|
| `NametagUpdateEvent` | yes | when the name tag of `target` as `viewer` sees it changes (prefix, suffix, visibility); addon overrides from `NametagService` are already included. Fired once per change for every viewer and target pair, never every refresh. Cancelled = a plain tag (no prefix, suffix or team colour) for this viewer | `getViewer()`, `getTarget()`, `getArena()`, `getPrefix()` / `setPrefix(Component)`, `getSuffix()` / `setSuffix(Component)`, `getVisibility()` / `setVisibility(NametagVisibility)` (`ALWAYS`, `TEAM`, `NEVER`) |
| `ChatFormatEvent` | yes | for every reader of an arena, team or lobby chat message, before it is sent; cancelled = this reader does not get the message | `getArena()` (`Optional`, empty for the lobby chat), `getSender()`, `getReader()` (null for the console), `getTeam()`, `isTeamChat()`, `getFormat()` / `setFormat(Component)` (the finished line) |
| `TablistSortEvent` | no | while sorting the tab list (`Sort` in `tablists.yml`), once per viewer and target, when the default key of that pair changed | `getViewer()`, `getTarget()`, `getArena()`, `getRankKey()` / `setRankKey(String)` |

`TablistSortEvent`: players are listed by their rank key in ascending order (compared as lower-case text, then by name). NewBedwars builds the default key from the sort rules; set your own to move a player, e.g. `"0"` to list them first. The result of your listener is remembered until the default key of that pair changes, so a listener that depends on outside data should use a placeholder in the sort rules instead.

`NametagUpdateEvent` and `ChatFormatEvent` run on the server thread; with many players `NametagUpdateEvent` fires for every pair when something changes, so keep listeners fast.

```java
@EventHandler
public void onChatFormat(ChatFormatEvent e) {
    if (e.getReader() != null && ignores.contains(e.getReader().getUniqueId(), e.getSender().getUniqueId())) {
        e.setCancelled(true);
    }
}
```
