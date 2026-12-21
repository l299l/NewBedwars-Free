# Upgrading to 3.0

3.0.0 is the first stable release. Read this page before you update a server that runs 2.9-beta or older.

## Before you update

1. Stop the server.
2. Copy the whole `plugins/NewBedwars/` folder somewhere safe. With `Storage.Type: MYSQL`, dump the database too. If you use the web panel, copy `plugins/NewBedwars-Panel/`; on a network, `plugins/newbedwars-proxy/` on Velocity.
3. Replace every NewBedwars jar with the 3.0.0 one: the plugin on every server, and `NewBedwars-Proxy` on Velocity and `NewBedwars-Panel` if you use them. Do not mix versions.
4. Start the server and read the console.

## From 2.9-beta

### What changes automatically

- **Your settings are kept.** Values in your configuration files are not replaced by new defaults.
- **Arena files** are written as `"key": value` (before: `"key" : value`) the next time an arena is saved. Old files load as before.
- **Player data (JSON).** `playerStats.json` gains the current and best win streak, time played, and the first and last game. Existing players start at 0. `playersData.json` gets an `addons` section once an addon saves data for a player.
- **Player data (MySQL).** On the first start, new columns are added to `nbw_player_stats` and the table `nbw_addon_data` is created. The database user needs `ALTER` and `CREATE` permission for this. Without them the plugin keeps working, writes a warning (see [Troubleshooting](faq.md#troubleshooting)), and win streaks and playtime, or data saved by addons, are not stored. It tries again on the next start.

### Update channel

New installs only offer release versions (`RELEASE`). Existing servers keep `BETA`, so they are also offered beta versions of later releases. To get releases only, change both files you use:

```yaml
# plugins/NewBedwars/config.yml
Updates:
  Channel: RELEASE
```

```yaml
# plugins/newbedwars-proxy/config.yml (on Velocity)
updates:
  channel: RELEASE
```

## Addons

3.0.0 has [addon API](api/index.md) version 3. It removes the members deprecated in 2.8-beta and 2.9-beta and some older constructors and methods, and changes how placeholders and per-player scoreboard and tab list overrides are registered. Ask the authors of your addons for a build for API 3; addon developers must rebuild against 3.0.0. The [changelog](changelog.md) lists the changes.

An old addon that uses a removed method fails when it reaches it:

- in a callback that NewBedwars calls (for example a placeholder or shop logic), the console gets one warning per addon and callback with the addon's name, ending in `was built for an older NewBedwars API; ask its author for a build for API 3`;
- anywhere else (for example when the addon starts or in its event listeners), you see the server's usual `NoSuchMethodError` or `NoClassDefFoundError` for that addon.

## From 2.8-beta or older

Everything above applies too. 2.9-beta, the Display Update, also changed the following.

- **Requirements.** You need Paper 1.21.4 or newer (up to 26.x) and Java 21. Spigot is not supported any more. 2.8-beta stays the last version for Minecraft 1.17 to 1.21.3, so keep it on older servers.
- **Automatic migration.** On the first start, arenas, player data (languages are converted to language codes), `config.yml` and the display files are converted. Nothing has to be done by hand. Before the plugin changes a configuration file, a copy is saved in `plugins/NewBedwars/data/backups/config/<version>/`. Your own settings, custom boss bars, scoreboards, tab list layouts and your own keys in the language files are kept.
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
- **Addons.** Rebuild them against API 3, see [Addons](#addons).

### 2.6-beta or older

Versions up to 2.6-beta do not check for updates, so download the new jar by hand. Player data and stats are moved from player names to UUIDs on the first start, see [Storage](storage.md#upgrading-from-26-beta-or-older).

The [changelog](changelog.md) lists everything that is new, and the [FAQ](faq.md) answers the common questions.
