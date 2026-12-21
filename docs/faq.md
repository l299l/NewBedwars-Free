# FAQ

## Can I use TAB or another scoreboard or tab list plugin together with NewBedwars?

Yes. Two plugins that both draw the same thing fight over it, so pick one for each part:

- **Tab list.** Set `Tablist.Enabled: false` in `config.yml`. NewBedwars then never touches the tab list header, footer or player names. If you want TAB to show the NewBedwars look, use `%newbedwars_tablist_name%`, `%newbedwars_tablist_header%` and `%newbedwars_tablist_footer%` in TAB (they also work with `Tablist.Enabled: false`). Name tags above heads and tab list sorting are part of the same feature, so they are off too. See [Custom tab list](configuration.md#custom-tab-list).
- **Scoreboard.** Set `Enabled: false` on the scoreboards you don't want in `scoreboards.yml`. Another plugin's scoreboard is not replaced when a player leaves a game; the previous one comes back.
- **Players outside arenas.** NewBedwars only shows its own tab list and scoreboard to lobby players when you set them in the `Lobby` section of `tablists.yml`. Both are off by default.

All `%newbedwars_*%` placeholders work in other plugins, see [Placeholders](placeholders.md).

## Colors or hex colors do not show

- Check the line is one of the texts NewBedwars reads: language files, `scoreboards.yml`, `bossBars.yml`, `tablists.yml`, `animations.yml`, `teams.yml`, shop and menu names. Other plugins' texts follow their own rules.
- `&#RRGGBB`, `&x&R&R&G&G&B&B` and MiniMessage tags like `<#ff8800>` and `<gradient:red:blue>` work. A plain `#RRGGBB` only works with `Text.BareHexColors: true`.
- In YAML, put texts that start with `&`, `<`, `{` or `%` in quotes: `Title: '&#ff8800Bedwars'`.
- Players need the permission `newbedwars.chat.color` to use colors in chat, and only the tags in `Chat.AllowedTags` work for them.

See [Text formats](configuration.md#text-formats).

## MiniMessage or `&` codes?

Both work, also mixed in one line: `&6Bedwars <gradient:red:blue>Arena</gradient> &#ff8800/map/`. You don't have to change old `&` texts. `&r` resets `&` colors; to end a MiniMessage tag, close it (`</gradient>`) or use `<reset>`.

## How do I translate texts or add a language?

- **Add a language.** Copy `language/en.yml` to `language/it.yml`, set `LanguageName` in it and translate the texts. Every file in the folder is a language; players pick one with `/bw lang`. `Language.UseClientLocale: true` gives new players the language of their Minecraft client, and `DefaultLanguage` is the fallback. Texts missing from your file are shown in English.
- **Change a text.** Edit it in the language file, then `/bw reload`. Your changes and your own keys are kept when the plugin updates.
- **Translate `scoreboards.yml`, `bossBars.yml` and `tablists.yml`.** Write `{lang:Key}` in a line, for example `{lang:ScoreboardLineMap}`, and put the text in each language file under that key. The files of new installs already do this; older files keep their own texts, see [Upgrading from 2.8-beta](upgrading.md#from-28-beta-or-older).
- **Team names.** `TeamName-<COLOR>` in the language files is translated per player; `teams.yml` can set your own names and colors.

See [Languages](configuration.md#languages).

## Can I use PlaceholderAPI in texts? Is it safe?

Yes. PlaceholderAPI placeholders work in the language files, scoreboards, boss bars, tab lists and menus, and in messages about a player they show that player's values.

!!! warning "Do not put player-controlled values into texts"
    With `Text.MiniMessageInPlaceholders: true` (the default), the output of a placeholder is read as MiniMessage, so it can use `<gradient>` and similar tags, and also `<click>` and `<hover>`. A placeholder whose value a player chooses (a nickname, a display name, a custom prefix) could then put a clickable command into a text everyone reads. Don't use such placeholders in texts, or set `Text.MiniMessageInPlaceholders: false` in `config.yml`. Then placeholder output only understands `&` codes and hex colors.

Text that players type in chat is never read as MiniMessage, except from players with `newbedwars.chat.color`, and click and hover tags are never allowed there. Player names are shown as they are.

## How do I block commands in games?

Use `ArenaCommands` in `config.yml`:

```yaml
ArenaCommands:
  Mode: BLACKLIST
  Commands: [spawn, home, tpa]
```

`BLACKLIST` blocks the listed commands, `WHITELIST` allows only the listed ones. It applies to players and spectators in arenas; admins (`newbedwars.bw.admin`), players with `newbedwars.commands.bypass` and NewBedwars' own commands are exempt. Aliases are covered, but vanilla aliases such as `/tell` for `/msg` should be listed too. For private messages only, the gamerule `AllowPrivateChat: false` is simpler; see [Blocked commands and private messages](configuration.md#blocked-commands-and-private-messages) for the difference.

## Does it run on Spigot?

No, and it does not run on Folia or behind BungeeCord either. From 2.9-beta NewBedwars needs Paper 1.21.4 to 26.x (or a Paper fork such as Purpur) and Java 21. On Spigot the plugin stops at start with a message in the console. For Minecraft 1.17 to 1.21.3 use 2.8-beta. See the [support policy](installation.md#support-policy).

## Troubleshooting

Look for the message in the server console (`logs/latest.log`).

| Message | Cause and fix |
|---|---|
| `This NewBedwars version needs Paper 1.21.4 or newer (or a Paper fork). Spigot is not supported.` | The server is not Paper. Install Paper or a fork such as Purpur |
| `This NewBedwars version needs Paper 1.21.4 or newer (this server runs ...)` | The server is too old. Update Paper, or use NewBedwars 2.8-beta on 1.17 to 1.21.3 |
| `UnsupportedClassVersionError` while loading a NewBedwars jar (a Java error) | The Java version is too old: the plugin and panel need Java 21, the proxy plugin needs Java 25 |
| `[Network] Can not send ... the channel newbedwars:main is not registered. Is NewBedwars-Proxy installed on Velocity?` | `Network.Mode` is `GAME` or `LOBBY`, but the proxy plugin is missing or did not load. Install it on Velocity, see [Network mode](network.md) |
| `[Network] Network.ServerId is empty, using '...'` | Set `Network.ServerId` to this server's name in `velocity.toml` |
| `[Network] Dropped an unreadable message (other protocol version? ...)` | The servers and the proxy run different versions. Install the same version everywhere |
| `[MySQL] Could not prepare the database (...)` | The database cannot be reached or set up. Check the `MySQL` section of `config.yml` and the user's permissions; the reason follows in the log. Player data and stats may not be saved until this works |
| `[MySQL] Could not add the new stats columns (needs ALTER permission); ...` | Give the database user `ALTER` permission and restart. Until then win streaks and playtime are not saved |
| `[MySQL] Could not create the addon data table; ...` | Give the database user `CREATE` permission and restart. Until then data saved by addons is not stored |
| `[MySQL] Could not add the leaderboard indexes (...)` | Leaderboards work, only slower. The reason is in the message |
| `... was built for an older NewBedwars API; ask its author for a build for API 3` | Update the named addon, see [Upgrading](upgrading.md#addons) |

When you [report a bug](https://github.com/l299l/NewBedwars-Free/issues), include the server version, the NewBedwars version and the relevant part of `logs/latest.log`. Problems with the web panel are listed in [its guide](panel.md#troubleshooting).
