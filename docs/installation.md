# Installation

## Requirements

- **Server:** Paper 1.21.4 to 26.x, or a Paper fork such as Purpur. Spigot is not supported from 2.9-beta; on Spigot the plugin stops at start with a console message
- **Java:** 21 or newer
- NewBedwars 2.8-beta is the last version for Paper 1.17 to 1.21.3
- No other plugins are required. These are optional:

| Plugin | Used for |
|---|---|
| PlaceholderAPI | Many `%newbedwars_*%` placeholders ([list](placeholders.md)) |
| WorldEdit / FastAsyncWorldEdit | Creating an arena from a `.schem` file |
| Citizens | Lobby join NPCs with a live hologram (without it, `/bw npc create` spawns a simple NPC) |

For network mode you also need Velocity 4.x on Java 25 and the same NewBedwars version on every server. See [Network mode](network.md).

!!! warning "Use a server (or a network backend) only for BedWars"
    Joining an arena clears the player's inventory, armor, XP, health and potion effects, and leaving puts them in survival mode. Nothing is saved or given back. Don't run NewBedwars on a server where players also keep survival or creative items, or put BedWars on its own server behind a proxy.

## First start

1. Download `NewBedwars-<version>.jar` from [Modrinth](https://modrinth.com/plugin/new-bedwars/versions) and put it in `plugins/`.
2. Start the server. NewBedwars creates its files in `plugins/NewBedwars/`.
3. Stand at your lobby spawn and run `/bw setLobby`.
4. Create your first arena: `/bw arena create myArena`. Continue with [Arena setup](arena-setup.md).
5. Players join with `/bw join myArena`, the arena selector or a [join NPC](commands.md#admin-commands).

## Files

Everything lives in `plugins/NewBedwars/`:

| File or folder | Contents |
|---|---|
| `config.yml` | Main settings ([Configuration](configuration.md)) |
| `modes.yml` | Game modes and game phases ([Game modes and phases](game-modes.md)) |
| `language/*.yml` | Messages in every language; edit them or add your own language |
| `scoreboards.yml`, `bossBars.yml` | Scoreboards and boss bars of the waiting lobby, the game and the end of the game ([Configuration](configuration.md#scoreboards-and-boss-bars)) |
| `tablists.yml` | Tab list layouts, name tags and tab list sorting ([Configuration](configuration.md#custom-tab-list)) |
| `teams.yml` | Team names, short tags, colors, gradients and armor trims (2.9-beta, [Configuration](configuration.md#team-names-and-colors)) |
| `animations.yml` | Animated texts for scoreboards and tab lists (2.9-beta, [Configuration](configuration.md#animations)) |
| `generators/*.yml` | Generator speeds and levels, one preset per game mode |
| `data/items.yml` | Shop items ([Shop and upgrades](shop-and-upgrades.md)) |
| `data/upgrades.yml` | Upgrade and trap prices per level |
| `data/guis/*.yml` | Shop and upgrade menus |
| `data/arenas/<name>.json` | Arena settings (written by the setup commands, with automatic backups) |
| `data/maps/<arena>/template/` | Clean copy of every arena map, used to reset it after a game |
| `data/lobby.yml` | The lobby location (`/bw setLobby`) |
| `data/groups.json`, `data/npcs.json` | Arena groups and join NPCs |
| `data/backups/`, `data/exports/` | Arena and config backups, and arena zips from `/bw arena export` |
| `data/playersData.json`, `data/playerStats.json` | Player data and stats (JSON by default, or MySQL, see [Storage](storage.md)) |

`/bw reload` reloads the configuration, messages, scoreboards, boss bars, generators, shop, GUIs and arenas without a server restart.

!!! warning
    `/bw reload` stops every running game and kicks players who are in setup mode. Use it when the arenas are empty.

## Updating

NewBedwars checks Modrinth (GitHub as a fallback) for new versions every 12 hours. When one is out:

- the console gets one line, and admins with `newbedwars.update.notify` get one chat line when they join;
- `/bw update` checks right away, and `/bw update download` downloads the new jar (checksum verified) into `plugins/update/`. The server installs it on the next restart.

`Updates.AutoDownload: true` downloads new versions automatically. `Updates.Channel` chooses between release, beta and alpha versions, and `Updates.Check: false` turns the check off completely. Nothing about your server is sent. See [Updates](configuration.md#updates).

!!! tip
    Versions up to 2.6-beta do not check for updates. Update to 2.7-beta once by hand; after that NewBedwars tells you about new versions itself.

Your configuration, arenas, maps and player data are kept when you update. New settings are added to `config.yml` with their default values, and data that has to move to a new format is moved automatically on the first start (the old files are kept as a backup). Read the [changelog](https://github.com/l299l/NewBedwars-Free/blob/master/CHANGELOG.md) before updating.

## Upgrading from 2.8-beta

2.9-beta is the Display Update. Read this before you update a 2.8-beta server.

- **Requirements.** You need Paper 1.21.4 or newer (up to 26.x) and Java 21. Spigot is not supported any more. 2.8-beta stays the last version for Minecraft 1.17 to 1.21.3, so keep it on older servers.
- **Automatic migration.** On the first start, arenas, player data (languages are converted to language codes), `config.yml` and the display files are converted. Nothing has to be done by hand. Before 2.9-beta changes a configuration file, a copy is saved in `plugins/NewBedwars/data/backups/config/<version>/`. Your own settings, custom boss bars, scoreboards, tab list layouts and your own keys in the language files are kept.
- **Defaults that change on existing servers.** The new display features are on in the default layouts you already have:
    - Scoreboards hide the red numbers. To bring them back, set `HideNumbers: false` in each scoreboard in `scoreboards.yml`.
    - Players in arenas get `[T] Name` name tags in their team color. To turn them off, set `Nametag: {Enabled: false}` in the layouts of your `tablists.yml`.
    - The tab list is sorted by team, then name. To keep the old order, set `Sort: []` in the layouts of your `tablists.yml`.
- **Display files keep their old English texts.** `scoreboards.yml`, `bossBars.yml` and `tablists.yml` keep the lines you have, so a server in another language keeps seeing English lines. New installs use `{lang:Key}`, which shows a text from the language files in each player's language. To translate your lines, replace them with these keys (the text itself lives in `language/*.yml`):

    | File | Shipped default |
    |---|---|
    | `scoreboards.yml` (waiting) | `'{lang:ScoreboardLineMap}'`, `'{lang:ScoreboardLineServer}'`, `'{lang:ScoreboardLinePlayers}'` |
    | `scoreboards.yml` (in game) | `'{lang:ScoreboardLinePhase}'`, `'{lang:ScoreboardLineKills}'`, `'{lang:ScoreboardLineFinalKills}'`, `'{lang:ScoreboardLineBedsBroken}'` |
    | `bossBars.yml` | `"{lang:BossBarWaitingServer}"`, `"{lang:BossBarWaitingPlayers}"` |
    | `tablists.yml` | `"{lang:TablistWaitingPlayers}"`, `"{lang:TablistWaitingFooter}"`, `"{lang:TablistPlayingNext}"`, `"{lang:TablistPlayingStats}"` |

- **Help texts.** The `HelpDesc-*` and `ArenaUsageDesc-*` texts of `/bw help` are now `Cmd-<name>-Description` (with `Cmd-<name>-Example`). If you changed an old help text, it is moved to the new key for you; the old texts also stay in the backup folder.
- **Chat.** Players without `newbedwars.chat.color` still see their messages as typed. With the permission they can use `&` codes, `&#RRGGBB` and the tags in `Chat.AllowedTags`.
- **Placeholders from PlaceholderAPI** are read as MiniMessage now. See the warning at [Text formats](configuration.md#text-formats).
- **Addons.** Addons built for 2.8-beta keep working. See the [addon API](api/index.md#compatibility) when you recompile one.

The [changelog](https://github.com/l299l/NewBedwars-Free/blob/master/CHANGELOG.md) lists everything that is new, and the [FAQ](faq.md) answers the common questions.
