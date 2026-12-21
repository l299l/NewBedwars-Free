<div align="center">

![NewBedwars banner: Bedwars plugin for Paper 1.21.4 to 26.x](https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/banner_main.svg)

Bedwars for Paper 1.21.4 to 26.x. Arenas are built and configured in-game, the shop, scoreboards and boss bars are YAML files, and the same plugin runs on a single server or behind a Velocity proxy.

[![Download NewBedwars on Modrinth](https://img.shields.io/badge/Modrinth-Download-1BD96A?style=for-the-badge&logo=modrinth&logoColor=white)](https://modrinth.com/plugin/new-bedwars)
[![NewBedwars source code on GitHub](https://img.shields.io/badge/GitHub-Source-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/l299l/NewBedwars-Free)
[![NewBedwars documentation](https://img.shields.io/badge/Docs-Website-D32F2F?style=for-the-badge&logo=materialformkdocs&logoColor=white)](https://l299l.github.io/NewBedwars-Free/)

[![Build status](https://img.shields.io/github/actions/workflow/status/l299l/NewBedwars-Free/build.yml?branch=master&label=build%20and%20tests&style=flat-square)](https://github.com/l299l/NewBedwars-Free/actions/workflows/build.yml)
[![Latest NewBedwars version on Modrinth](https://img.shields.io/modrinth/v/new-bedwars?label=version&style=flat-square)](https://modrinth.com/plugin/new-bedwars/versions)
![Supports Minecraft 1.21.4 to 26.x](https://img.shields.io/badge/Minecraft-1.21.4%20to%2026.x-62B47A?style=flat-square)
![Requires Java 21 or newer](https://img.shields.io/badge/Java-21%2B-ED8B00?style=flat-square)
[![License: GPLv3](https://img.shields.io/badge/license-GPLv3-blue?style=flat-square)](LICENSE.txt)

</div>

NewBedwars 3.0.0 is the first stable release (see the [roadmap](#roadmap)). Please report problems on the [issue tracker](https://github.com/l299l/NewBedwars-Free/issues).

## Overview

Most free Bedwars plugins are either very basic or need a pile of other plugins and a huge config. NewBedwars tries to stay in between: install the jar, run `/bw arena create`, and a setup checklist walks you through the rest. PlaceholderAPI, WorldEdit and Citizens are supported but never required.

Arena files are saved atomically with rotating backups, every game starts from a pristine copy of the map, and a player data file that cannot be read is moved aside instead of being overwritten.

## Features

- Several arenas at once, each in its own world, with configurable teams, generators, upgrades, traps and custom shop items (golems, silverfish, bridge eggs and more)
- Game modes (Solo, Doubles, Squads, Rush and Duels, or your own) with tuned generators, phases and upgrade prices, set up with `/bw setMode`
- A team selector for the waiting lobby (`/bw team`), with balanced teams and party leader picks
- Custom tab lists per arena or mode, with sorting by team, kills or any value, and leaderboard placeholders (`%newbedwars_top_wins_1_name%`)
- Shop items that run commands, open other menus or give a permission for the game, prices in any item, and custom generators that drop any item
- Rejoin after a disconnect, spectator mode with a player compass, quick void, build protection zones
- Arena groups with map voting at the end of a game, and `/bw arena copy` to run one map in several games
- Parties (`/party`) with clickable invites
- Per-arena chat, team chat with `!message`, tab list isolation, and an optional chat format for the lobby (2.9-beta)
- Chat is shown in the language each player reads, and players with `newbedwars.chat.color` can use colors in chat (2.9-beta)
- YAML boss bars and scoreboards with placeholders, a scoreboard without numbers, per-mode scoreboards, animated texts and boss bar progress modes (2.9-beta)
- MiniMessage, hex colors and gradients in every text you can edit, mixed with `&` codes (2.9-beta)
- Name tags above heads in the team color, and holograms as text displays (2.9-beta)
- `teams.yml` for team names, colors, gradients and armor trims (2.9-beta)
- Block or allow commands in games with `ArenaCommands`, and the `PreventVoidDrops` gamerule (2.9-beta)
- English, Polish, German, Spanish, French and Russian, plus your own languages (copy a file in `language/`), with the language of the player's Minecraft client as an option; missing keys fall back to English
- Arena backup, restore, export, import and map reset commands
- JSON storage by default, or MySQL/MariaDB shared between servers
- Velocity network mode with lobby and game servers
- An addon API with events, arena and mode editing, game control, shop and display registration (tab list, scoreboards, boss bars), and from 2.9-beta Adventure components, name tags, chat formats and tab sorting, and from 3.0 parties, arena groups, player data and more events (API 3)
- Player stats with win streaks and playtime (3.0), and leaderboards
- A web admin panel as an optional addon (from 2.7-beta)

Optional integrations:

| Plugin | Used for |
|---|---|
| PlaceholderAPI | Many `%newbedwars_*%` placeholders for players, stats, arenas and groups, plus leaderboard placeholders (top 1 to 10 by wins, kills, final kills or beds) |
| WorldEdit / FastAsyncWorldEdit | Creating an arena from a `.schem` file |
| Citizens | Lobby join NPCs with a live hologram (without it, `/bw npc create` spawns a simple NPC) |

## Requirements

- Paper 1.21.4 to 26.x, or a Paper fork such as Purpur. Spigot and Folia are not supported ([support policy](https://l299l.github.io/NewBedwars-Free/installation/#support-policy))
- Java 21 or newer
- NewBedwars 2.8-beta is the last version for Paper 1.17 to 1.21.3
- For network mode: Velocity 4.x running on Java 25, and the same NewBedwars version on every server

## Installation

1. Download the jar from the [latest release](https://modrinth.com/plugin/new-bedwars/versions) and put it in `plugins/`.
2. Start the server so the configs are generated.
3. `/bw setlobby` at your lobby spawn.
4. `/bw arena create myArena`, then follow the checklist shown by `/bw info`.
5. `/bw save`, then `/bw arena enable myArena`.
6. Players join with `/bw join myArena`.

To build the arena from a schematic, put the `.schem` in the WorldEdit (or FAWE) `schematics` folder and use `/bw arena create myArena -sche myMap`. The map is pasted at the world origin and you continue with the same checklist.

Commands and permissions are listed in [docs/commands.md](https://l299l.github.io/NewBedwars-Free/commands/).

### Updates

> [!NOTE]
> **Available from 2.7-beta.** Versions up to 2.6-beta do not check for updates, so update to 2.7-beta once by hand; after that NewBedwars tells you about new versions itself.

Upgrading from 2.9-beta or older? See [Upgrading to 3.0](https://l299l.github.io/NewBedwars-Free/upgrading/) before you replace the jar.

NewBedwars looks for new versions on Modrinth (GitHub as a fallback) every 12 hours. When one exists, it writes one line to the console and admins with `newbedwars.update.notify` get one chat line when they join. `/bw update download` downloads it (checksum verified) into `plugins/update/`, and the server installs it on the next restart; `Updates.AutoDownload: true` does that automatically. `Updates.Notify: false` turns off the messages, and `Updates.Check: false` turns off checking completely. The proxy plugin only writes a console line and shows it in `/nbwproxy` (settings under `updates:` in its `config.yml`).

## Network mode

Lobby servers let players pick a game; game servers host the arenas. The proxy plugin routes players and parties to the fullest free arena, sends them back to a lobby after the game, and handles rejoin and spectating from the lobby.

```
Players -> Velocity + NewBedwars-Proxy -> Lobby servers  (Network.Mode: LOBBY)
                                       -> Game servers   (Network.Mode: GAME)

Optional: MySQL/MariaDB for shared stats and server status
```

Put `NewBedwars-Proxy` on Velocity, the normal jar on every backend, set `Network.Mode` in each backend's `config.yml`, and use Velocity modern forwarding. Backend ports must not be reachable from the internet. Full setup, config and security notes are in [docs/network.md](https://l299l.github.io/NewBedwars-Free/network/).

## Web panel

> [!NOTE]
> **Available from 2.7-beta**, as the separate jar `NewBedwars-Panel` ([download from GitHub releases](https://github.com/l299l/NewBedwars-Free/releases/latest)).

Put `NewBedwars-Panel-<version>.jar` next to the NewBedwars jar and restart. The panel runs inside the server at `https://<server>:8150/`. On first start it creates a self-signed certificate; you can also use your own certificate or a reverse proxy.

1. Create the first account in the console: `nbwpanel user create <name> admin`. This prints a one-time password.
2. Log in with it in the browser and choose your own password.

The panel shows every arena live (state, players, phase, teams and beds), online players, TPS and memory. From it you can enable, disable, back up, restore, reset, copy, export, import and delete arenas. It has accounts with roles (`admin`, view-only `staff` and your own), a login lock, an activity log, and English and Polish. On a network, the panel of the lobby server can manage every game server's arenas, shops and stats with one login. Setup, certificates, reverse proxy and roles: [docs/panel.md](https://l299l.github.io/NewBedwars-Free/panel/).

## Documentation

- [Commands and permissions](https://l299l.github.io/NewBedwars-Free/commands/)
- [Placeholders](https://l299l.github.io/NewBedwars-Free/placeholders/)
- [Storage (JSON and MySQL)](https://l299l.github.io/NewBedwars-Free/storage/)
- [Network mode](https://l299l.github.io/NewBedwars-Free/network/)
- [Web panel](https://l299l.github.io/NewBedwars-Free/panel/)
- [Addon API](https://l299l.github.io/NewBedwars-Free/api/)
- [Upgrading to 3.0](https://l299l.github.io/NewBedwars-Free/upgrading/)
- [Changelog](CHANGELOG.md)

## Addon API

[![JitPack build status](https://jitpack.io/v/l299l/NewBedwars-Free.svg)](https://jitpack.io/#l299l/NewBedwars-Free)

Addons can read arenas, teams and players, listen to events, edit arenas that are waiting, and register shop logic, upgrades, armor tiers, commands and phase actions. Only the `com.l299l.newbedwars.api` package is stable. The full guide is [docs/api](https://l299l.github.io/NewBedwars-Free/api/).

---

## Screenshots

<details>
<summary><b>Web panel</b></summary>

<table>
  <tr>
    <td align="center"><img alt="Dashboard: live arenas, players, TPS" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/panel/dashboard.png" width="100%"/><br><sub>Dashboard: live arenas, players, TPS</sub></td>
    <td align="center"><img alt="Arena view with game control" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/panel/arena-game.png" width="100%"/><br><sub>Arena view with game control</sub></td>
  </tr>
  <tr>
    <td align="center"><img alt="Live game log" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/panel/game-log.png" width="100%"/><br><sub>Live game log</sub></td>
    <td align="center"><img alt="Player stats and leaderboards" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/panel/stats.png" width="100%"/><br><sub>Player stats and leaderboards</sub></td>
  </tr>
  <tr>
    <td align="center"><img alt="Shop GUI editor (drag and drop)" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/panel/shop-gui-editor.png" width="100%"/><br><sub>Shop GUI editor (drag and drop)</sub></td>
    <td align="center"><img alt="Shop item editor" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/panel/shop-item-edit.png" width="100%"/><br><sub>Shop item editor</sub></td>
  </tr>
  <tr>
    <td align="center"><img alt="Upgrade and trap prices" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/panel/shop-upgrades.png" width="100%"/><br><sub>Upgrade and trap prices</sub></td>
    <td align="center"><img alt="Accounts and roles" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/panel/accounts-roles.png" width="100%"/><br><sub>Accounts and roles</sub></td>
  </tr>
  <tr>
    <td align="center"><img alt="Network: every server on one panel" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/panel/network-servers.png" width="100%"/><br><sub>Network: every server on one panel</sub></td>
    <td align="center"><img alt="Phone view" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/panel/mobile-dashboard.png" width="100%"/><br><sub>Phone view</sub></td>
  </tr>
</table>

</details>

<details>
<summary><b>Joining & Waiting</b></summary>

<table>
  <tr>
    <td align="center"><img alt="Arena selector GUI" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/Screenshot_20260611_110222.png" width="100%"/><br><sub>Arena selector GUI</sub></td>
    <td align="center"><img alt="Waiting lobby with bossbar & scoreboard" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/Screenshot_20260611_110543.png" width="100%"/><br><sub>Waiting lobby with bossbar & scoreboard</sub></td>
  </tr>
</table>

</details>

<details>
<summary><b>In-Game HUD & Events</b></summary>

<table>
  <tr>
    <td align="center"><img alt="In-game HUD, scoreboard, phase info, NPC labels" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/Screenshot_20260611_114731.png" width="100%"/><br><sub>In-game HUD, scoreboard, phase info, NPC labels</sub></td>
    <td align="center"><img alt="Respawn countdown" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/Screenshot_20260611_121249.png" width="100%"/><br><sub>Respawn countdown</sub></td>
  </tr>
  <tr>
    <td align="center"><img alt="Bed destroyed announcement" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/Screenshot_20260611_120913.png" width="100%"/><br><sub>Bed destroyed announcement</sub></td>
    <td align="center"><img alt="Trap alarm" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/Screenshot_20260611_1205111.png" width="100%"/><br><sub>Trap alarm</sub></td>
  </tr>
  <tr>
    <td align="center"><img alt="End game, spectator view with bossbar" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/Screenshot_20260611_121425.png" width="100%"/><br><sub>End game, spectator view with bossbar</sub></td>
    <td></td>
  </tr>
</table>

</details>

<details>
<summary><b>Shop & Upgrades</b></summary>

<table>
  <tr>
    <td align="center"><img alt="Shop GUI" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/Screenshot_20260611_114843.png" width="100%"/><br><sub>Shop GUI</sub></td>
    <td align="center"><img alt="Bridge Egg, shop tooltip (cost: 4 Gold)" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/Screenshot_20260611_114904.png" width="100%"/><br><sub>Bridge Egg, shop tooltip (cost: 4 Gold)</sub></td>
  </tr>
  <tr>
    <td align="center"><img alt="Team Upgrades shop" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/Screenshot_20260611_114919.png" width="100%"/><br><sub>Team Upgrades shop</sub></td>
    <td></td>
  </tr>
</table>

</details>

<details>
<summary><b>Resource Generators</b></summary>

<table>
  <tr>
    <td align="center"><img alt="Emerald Generator, hologram" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/Screenshot_20260611_115559.png" width="100%"/><br><sub>Emerald Generator, hologram</sub></td>
    <td align="center"><img alt="Diamond Generator, hologram" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/Screenshot_20260611_120327.png" width="100%"/><br><sub>Diamond Generator, hologram</sub></td>
  </tr>
</table>

</details>

<details>
<summary><b>Arena Setup</b></summary>

<table>
  <tr>
    <td align="center"><img alt="Help command output" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/Screenshot_20260611_121511.png" width="100%"/><br><sub>Help command output</sub></td>
    <td align="center"><img alt="Arena setup checklist (NORMAL_SETUP)" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/Screenshot_20260611_121720.png" width="100%"/><br><sub>Arena setup checklist (NORMAL_SETUP)</sub></td>
  </tr>
  <tr>
    <td align="center"><img alt="Team configuration checklist, missing fields highlighted" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/Screenshot_20260611_121727.png" width="100%"/><br><sub>Team configuration checklist, missing fields highlighted</sub></td>
    <td></td>
  </tr>
</table>

</details>

<details>
<summary><b>Map & Environment</b></summary>

<table>
  <tr>
    <td align="center"><img alt="Arena map, aerial overview" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/Screenshot_20260611_122307.png" width="100%"/><br><sub>Arena map, aerial overview</sub></td>
    <td align="center"><img alt="Live gameplay, combat near a bed 1" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/Screenshot_20260611_123438.png" width="100%"/><br><sub>Live gameplay, combat near a bed 1</sub></td>
  </tr>
  <tr>
    <td align="center"><img alt="Live gameplay, bed protection" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/Screenshot_20260611_122037.png" width="100%"/><br><sub>Live gameplay, bed protection</sub></td>
    <td align="center"><img alt="Live gameplay, building bridge" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/Screenshot_20260611_122528.png" width="100%"/><br><sub>Live gameplay, building bridge</sub></td>
  </tr>
  <tr>
    <td align="center"><img alt="Live gameplay, combat near a bed 2" src="https://raw.githubusercontent.com/l299l/NewBedwars-Free/refs/heads/master/assets/screenshots/Screenshot_20260611_123625.png" width="100%"/><br><sub>Live gameplay, combat near a bed 2</sub></td>
    <td></td>
  </tr>
</table>

</details>

---

## Building

```bash
mvn package                              # all modules
mvn -pl newbedwars-plugin -am package    # only the Paper plugin
mvn test
```

The modules are `newbedwars-api`, `newbedwars-common`, `newbedwars-plugin` (Paper, Java 21 bytecode), `newbedwars-proxy` (Velocity, Java 25) and `newbedwars-panel` (web panel addon, Java 21 bytecode). Use JDK 25 or newer to build everything. Artifacts: `newbedwars-plugin/target/NewBedwars-<version>.jar`, `newbedwars-proxy/target/NewBedwars-Proxy-<version>.jar` and `newbedwars-panel/target/NewBedwars-Panel-<version>.jar`.

---

## Roadmap

**3.0.0 is the first stable release.** All planned features are done: parties, PlaceholderAPI, schematics, stats, the addon API, Citizens NPCs, map voting, network mode, automatic arena setup, update notifications, the web panel, and the new text, chat, scoreboard and tab list features.

What comes next:

1. **3.x releases.** Bug fixes, support for new Minecraft releases and further addon API additions.

The full list of planned and finished features is in the [roadmap issue](https://github.com/l299l/NewBedwars-Free/issues/7).

Found a bug? Please [report it](https://github.com/l299l/NewBedwars-Free/issues). Every report helps.

---

## Support

Open an issue on [GitHub](https://github.com/l299l/NewBedwars-Free/issues). Please include your server version, the NewBedwars version, and the relevant part of `logs/latest.log`.

## License

GNU GPL v3. See [LICENSE.txt](LICENSE.txt).

---

NewBedwars by l299l.
