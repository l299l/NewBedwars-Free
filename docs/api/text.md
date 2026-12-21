# Texts

See [Getting started](index.md) for how to get `NewBedwarsAPI api` and the dependency.

NewBedwars renders every text with [Adventure](https://docs.advntr.dev/) components. `api.getText()` returns the `TextService`, which gives addons the same text engine. Registering needs the server thread; parsing and rendering are safe from any thread (your placeholder resolvers then run there, so they must only read).

## Text formats

Every `String` NewBedwars accepts from an addon (scoreboard lines, boss bar texts, placeholder values, the `String` setters of the update events) is parsed like a text of a language file. These formats can be mixed in one text:

- MiniMessage: `<red>`, `<gradient:#ff0000:#0000ff>`, `<hover:show_text:'tip'>`, ...
- `&` colour and format codes: `&a`, `&l`, `&r`
- `&#RRGGBB` hex colours (and `§` codes)

Text a **player typed** must never be parsed, because it could contain tags. Put it into a `Component.text(...)`, or pass it as a value of `message` (below).

## `TextService`

| Method | Does |
|---|---|
| `parse(text)` | text to `Component`, without resolving placeholders |
| `render(viewer, template)` | parses and resolves placeholders: NewBedwars and addon placeholders (`/name/` and `{name}`), `{lang:Key}` language texts and PlaceholderAPI (`%plugin_value%`) when installed. `viewer` may be `null` for a server-wide text; a viewer in an arena also gives the arena and team placeholders |
| `message(viewer, key, values)` | a message in the viewer's language: a text registered with `registerLanguage` or `registerMessages`, else one of the language files; missing translations fall back to English, an unknown key gives an empty component. `values` maps placeholder names to components (`Map.of("player", Component.text(name))` fills `/player/`); values are inserted as they are and never parsed |
| `legacy(component)` | the text with `§` colour codes (`§x§r§r§g§g§b§b` for RGB colours) for APIs that only take strings |
| `plain(component)` | the text without formatting |
| `registerPlaceholder(owner, name, scope, resolver)` | adds a placeholder, see below |
| `unregisterPlaceholder(owner, name)` | removes your placeholder |
| `registerLanguage(owner, code, texts)` | adds texts for `message` and `getMessage` in one language |

```java
TextService text = api.getText();
Component line = text.render(player, "<gradient:gold:yellow>Welcome, /player/</gradient> &7(%vault_eco_balance%)");
player.sendMessage(line);

player.sendMessage(text.message(player, "MyAddon-Joined", Map.of("player", Component.text(other.getName()))));
```

## Placeholders with a scope

`registerPlaceholder(owner, name, scope, resolver)` adds one placeholder that works everywhere NewBedwars renders text: messages, scoreboards, tab lists, boss bars, holograms and chat formats, as `/name/` and `{name}`, and as `%newbedwars_name%` for PlaceholderAPI.

```java
api.getText().registerPlaceholder(this, "rank", PlaceholderScope.PLAYER,
        (viewer, arena, team) -> Component.text(ranks.of(viewer), NamedTextColor.GOLD));
api.getText().registerPlaceholder(this, "event_left", PlaceholderScope.SERVER,
        (viewer, arena, team) -> events.secondsLeft());          // a Number is shown as plain text
api.getText().registerPlaceholder(this, "team_tag", PlaceholderScope.TEAM,
        (viewer, arena, team) -> "<" + team.getColorId().toLowerCase() + ">[" + team.getShortName() + "]");
```

| `PlaceholderScope` | The placeholder needs | Otherwise |
|---|---|---|
| `SERVER` | nothing | |
| `PLAYER` | a player the text is about | renders empty |
| `ARENA` | an arena | renders empty |
| `TEAM` | a team (the player is in one, or the text is about one) | renders empty |

`PlaceholderResolver#resolve(Player viewer, ArenaView arena, TeamView team)` is called every time a text using the placeholder is rendered, normally on the server thread (PlaceholderAPI and `render` can call it from another one), so only read and keep it fast. `viewer` is the player the text is about (the player whose name is listed, whose scoreboard is shown or who sends a chat message); it is `null` in server-wide texts. It returns a `Component` (used as it is), a `String` (parsed like any text), a `Number` or any other object (its `toString()`, as plain text), or `null` for empty. An exception is logged once per name and renders as empty.

A name is 1 to 48 letters, digits, `_` or `.`. `registerPlaceholder` throws `IllegalArgumentException` for other names, for names NewBedwars uses itself (such as `player`, `arena`, `teamColor`) and for names that are already registered. Placeholders are removed when your plugin is disabled or on `unregisterAll(owner)`.

## Messages and languages

`registerLanguage(owner, code, texts)` adds your texts for one language (`en`, `pl`, `de`, `es`, `fr` or `ru`). Unlike `registerMessages`, which replaces everything you registered for that language, it keeps earlier texts and only adds or replaces the given keys. Register `en` at least, because the other languages fall back to it. Addon texts win over NewBedwars texts with the same key, so give your keys a prefix. They are removed when your plugin is disabled.

```java
api.getText().registerLanguage(this, "en", Map.of("MyAddon-Joined", "<green>/player/</green> joined the event"));
api.getText().registerLanguage(this, "pl", Map.of("MyAddon-Joined", "<green>/player/</green> dołączył do wydarzenia"));
```

`api.getMessage(player, key)` still returns the message as a `String` with `§` colour codes.
