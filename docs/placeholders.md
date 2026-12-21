# PlaceholderAPI placeholders

If PlaceholderAPI is installed, all of the placeholders below become available under the prefix `%newbedwars_<placeholder>%`. Placeholders that contain colours (team names, tab list text) return them as colour codes that other plugins can show.

## One name, three forms

Every placeholder has the same name in all three places it can be written: `/name/` and `{name}` in scoreboards, tab lists, boss bars, holograms and language files, and `%newbedwars_name%` for other plugins through PlaceholderAPI. Names ignore upper/lower case and `_`, so `%newbedwars_team_color%`, `%newbedwars_teamColor%` and `{teamColor}` are the same placeholder, and `{currentPhase}` is `%newbedwars_current_phase%`. Addon placeholders work in all three forms as well.

A few things differ on purpose, because PlaceholderAPI results are plain text for other plugins:

- Outside an arena, counters such as `%newbedwars_kills%` and `%newbedwars_players%` return `0`, while `/kills/` and `/players/` are empty (so a `?` scoreboard line with them is hidden).
- `%newbedwars_status%` is the lowercase status id (`waiting`, `starting`, `playing`, `ending`, `restarting`, or `lobby`), while `/status/` is the translated status text from the language files.
- `%newbedwars_phase_time%` and `%newbedwars_game_time%` are raw seconds, while `/phaseTime/` and `/gameTime/` are formatted as set by `TimeFormat`. Use `%newbedwars_phase_time_formatted%` and `%newbedwars_game_time_formatted%` for the formatted text in PlaceholderAPI.
- `phase` means two things. `/phase/` and `{phase}` are the **next** phase, but `%newbedwars_phase%` is the **current** phase. To avoid the confusion use `current_phase` and `next_phase`, which mean the same in all three forms: `/currentPhase/`, `/nextPhase/`, `%newbedwars_current_phase%`, `%newbedwars_next_phase%`.

## In-game (per player)

| Placeholder | Description |
|---|---|
| `%newbedwars_arena%` | Arena name the player is in, or `""` |
| `%newbedwars_group%` | Group of the arena the player is in, or `""` |
| `%newbedwars_status%` | Game status: `waiting` / `starting` / `playing` / `ending` / `restarting`, or `lobby` |
| `%newbedwars_team%` | Team name (the display name when an addon set one), or `""`. While waiting, with the team selector, the picked team |
| `%newbedwars_team_color%` | Team colour as a colour code (hex colours as a full hex code), or `""`; the same as `%newbedwars_teamColor%` |
| `%newbedwars_picked_team%` | Coloured name of the team the player picked in the waiting lobby, or `""` when not picked or after the game started (use `%newbedwars_team%` during the game) |
| `%newbedwars_kills%` | Kills in the current game |
| `%newbedwars_deaths%` | Deaths in the current game |
| `%newbedwars_final_kills%` | Final kills in the current game |
| `%newbedwars_beds_broken%` | Beds broken in the current game |
| `%newbedwars_players%` | Current player count in the arena |
| `%newbedwars_max_players%` | Max players in the arena |
| `%newbedwars_is_spectator%` | `true` / `false` |
| `%newbedwars_phase%` | Current phase name, or `""` (in scoreboards `/phase/` is the next phase; prefer `%newbedwars_current_phase%`) |
| `%newbedwars_current_phase%` | Current phase name, or `""` (`/currentPhase/`) |
| `%newbedwars_game_time%` | Seconds elapsed since game start, or `0`; after the game ended it stays at the final game length |
| `%newbedwars_game_time_formatted%` | Time since game start (format set by `TimeFormat` in `config.yml`), or `""` |
| `%newbedwars_map%` | Same as `%newbedwars_arena%` |
| `%newbedwars_in_arena%` | `true` when the player is in an arena (as player or spectator) |
| `%newbedwars_team_colored%` | Team name in the team colour, or `""` |
| `%newbedwars_team_short%` | First letter of the team name, or `""` |
| `%newbedwars_team_name%` | Same as `%newbedwars_team%`, or `""` |
| `%newbedwars_team_hex%` | Team colour as `#RRGGBB` (from `teams.yml`), or `""` |
| `%newbedwars_team_global_name%` | The global name of the team's colour from `teams.yml` (`Name`, in the team colour or gradient), or `""` |
| `%newbedwars_team_players%` | Players in the player's team |
| `%newbedwars_team_players_alive%` | Players of the player's team that are still alive (not spectating or eliminated), or `""` without a team |
| `%newbedwars_team_alive%` | `true` while the player's team is not eliminated |
| `%newbedwars_team_bed%` | `alive` / `destroyed` (bed of the player's team), or `""` |
| `%newbedwars_teams_total%`, `%newbedwars_teams_alive%` | Teams in the arena / teams still in the game |
| `%newbedwars_beds_alive%` | Teams that are still in the game with their bed intact, while the game runs; `""` otherwise |
| `%newbedwars_start_in%`, `%newbedwars_start_in_formatted%` | Time until the game starts (seconds, or formatted as set by `TimeFormat`) while the start countdown runs, `""` otherwise |
| `%newbedwars_min_players%` | Players needed to start |
| `%newbedwars_spectators%` | Spectators in the arena |
| `%newbedwars_next_phase%` | Name of the next game phase, or `""` (`/nextPhase/`) |
| `%newbedwars_phase_time%`, `%newbedwars_phase_time_formatted%` | Time until the next phase (seconds, or formatted as set by `TimeFormat`) |

The team placeholders (`team`, `team_name`, `team_color`, `team_hex`, `team_short`, `team_colored`, `team_global_name`) show the team the player picked while the arena is waiting or starting (with the team selector on), and the real team once the game has started - the same as `{teamName}` and the others in scoreboards.

## Tab list text (for TAB and other tab list plugins)

The text the plugin's own tab list (`tablists.yml`) would show the player, with all its placeholders already filled in. It works even when `Tablist.Enabled` is `false`, so you can switch the plugin's tab list off and let TAB show the same text. They are empty when the layout has no such text (for example in the lobby while `Lobby.Enabled` is `false`).

| Placeholder | Description |
|---|---|
| `%newbedwars_tablist_name%` | The `PlayerFormat` of the player's layout (team colour, short team name...) |
| `%newbedwars_tablist_header%`, `%newbedwars_tablist_footer%` | Header and footer, lines joined with a new line |

## Server

Work without a player.

| Placeholder | Description |
|---|---|
| `%newbedwars_server_name%` | `ServerName` from `config.yml` (same as `%newbedwars_servername%` and `/servername/`) |
| `%newbedwars_lobby_players%` | Players not in an arena |
| `%newbedwars_total_players%` | Players in all enabled arenas |
| `%newbedwars_total_arenas%` | Enabled arenas |
| `%newbedwars_arenas_waiting%`, `%newbedwars_arenas_playing%` | Arenas in waiting/starting and in playing/ending |

## Built-in text placeholders

The placeholders that also work in scoreboards, tab lists, boss bars, holograms and language files (as `{name}` or `/name/`, upper/lower case and `_` ignored) are available as `%newbedwars_<name>%` too, for the player who is asked and the arena they are in. Addon placeholders registered through the addon API work the same way. When a name exists in the tables above, the table wins.

| Placeholder | Description |
|---|---|
| `%newbedwars_server%` | Server id in network mode, otherwise `ServerName` |
| `%newbedwars_online%` | Players online |
| `%newbedwars_date%`, `%newbedwars_datetime%` | Current date / date and time |
| `%newbedwars_player%` | Name of the player |
| `%newbedwars_ping%`, `%newbedwars_health%` | Ping in ms / health |
| `%newbedwars_language%` | Language code of the player |
| `%newbedwars_party_leader%`, `%newbedwars_party_size%`, `%newbedwars_party_members%` | Leader name / member count / member names (leader first, separated by commas) of the player's party; empty without a party, so a `?` scoreboard line with them is hidden |
| `%newbedwars_player.stats.kills%`, `%newbedwars_player.stats.final_kills%`, `%newbedwars_player.stats.beds_broken%` | Kills, final kills and beds broken in the current game |
| `%newbedwars_arena_name%` | Same as `%newbedwars_arena%` |
| `%newbedwars_currentPhase%` | Name of the current phase |
| `%newbedwars_nextPhase%` | Name of the next phase |
| `%newbedwars_time%` | Time until the next phase (formatted) |
| `%newbedwars_phaseTime%`, `%newbedwars_gameTime%` | Time until the next phase / since the game started, formatted as set by `TimeFormat` (in PlaceholderAPI `phase_time` and `game_time` are raw seconds) |
| `%newbedwars_maxPlayers%`, `%newbedwars_minPlayers%` | Maximum and minimum players of the arena (same as `max_players` / `min_players`) |
| `%newbedwars_finalKills%`, `%newbedwars_bedsBroken%` | Final kills and beds broken in the current game (same as `final_kills` / `beds_broken`) |
| `%newbedwars_servername%` | Same as `%newbedwars_server_name%` |
| `%newbedwars_teamColor%`, `%newbedwars_teamName%`, `%newbedwars_teamColored%`, `%newbedwars_teamShort%`, `%newbedwars_teamHex%`, `%newbedwars_teamGlobalName%`, `%newbedwars_teamPlayers%` | The team placeholders written in camelCase (same names as `team_color`, `team_name` and so on) |
| `%newbedwars_startIn%`, `%newbedwars_startInFormatted%`, `%newbedwars_bedsAlive%`, `%newbedwars_teamPlayersAlive%` | Same as `start_in`, `start_in_formatted`, `beds_alive`, `team_players_alive` |

In scoreboards, tab lists, boss bars and messages the team ones are written `{teamColor}`, `{teamName}`, `{teamColored}`, `{teamShort}`, `{teamHex}`, `{teamGlobalName}` and `{teamPlayers}`. The colour ones (`{teamColor}`, `{teamColored}`, `{teamGlobalName}`) follow the team's colour or gradient from [`teams.yml`](configuration.md#team-names-and-colors).

## Lifetime stats (per player)

| Placeholder | Description |
|---|---|
| `%newbedwars_stat_wins%` | Total wins |
| `%newbedwars_stat_losses%` | Total losses |
| `%newbedwars_stat_kills%` | Total kills |
| `%newbedwars_stat_deaths%` | Total deaths |
| `%newbedwars_stat_final_kills%` | Total final kills |
| `%newbedwars_stat_beds%` | Total beds broken |
| `%newbedwars_stat_games%` | Total games played |
| `%newbedwars_stat_win_streak%` | Current win streak (a loss or draw resets it) |
| `%newbedwars_stat_best_win_streak%` | Best win streak |
| `%newbedwars_stat_playtime%` | Time played in games, in seconds |
| `%newbedwars_stat_playtime_formatted%` | Time played in games as in `/bw stats`, e.g. `12h 05m` |
| `%newbedwars_stat_kd%` | Kill/death ratio (1 decimal, e.g. `2.3`) |
| `%newbedwars_stat_wl%` | Win/loss ratio (1 decimal) |
| `%newbedwars_stat_fkdr%` | Final kills per death (1 decimal, like `kd`) |

They also work for players who are offline, as long as the plugin has their stats loaded (always with JSON storage; with MySQL only for players currently online, offline players show `""`). Ratios always use a decimal point.

## Leaderboards

The best players of all time, for leaderboard holograms, signs or menus (DecentHolograms, FancyHolograms, ...). They work without a player.

| Placeholder | Description |
|---|---|
| `%newbedwars_top_<stat>_<position>_name%` | Name of the player at that place |
| `%newbedwars_top_<stat>_<position>_value%` | Their value |

`<stat>` is `wins`, `kills`, `final_kills`, `beds`, `best_win_streak` or `playtime` (in seconds), and `<position>` is `1` to `10`. Example: `%newbedwars_top_wins_1_name%` - `%newbedwars_top_wins_1_value%` wins.

An empty place shows `-` as the name (`LeaderboardPlaceholderEmpty` in the language files) and `0` as the value. The lists are refreshed every `Leaderboards.RefreshSeconds` seconds (60 by default, in `config.yml`). With `Storage.Type: MYSQL` they show the whole network.

`best_win_streak` and `playtime` are new in 3.0. Their lists are only built once one of their placeholders is used, so they show empty places until the next refresh. Both are counted from the update to 3.0.0.

## Per arena

| Placeholder | Description |
|---|---|
| `%newbedwars_arena_<name>_status%` | Game status of the named arena |
| `%newbedwars_arena_<name>_players%` | Current player count |
| `%newbedwars_arena_<name>_max_players%` | Max players |
| `%newbedwars_arena_<name>_phase%` | Current phase name |
| `%newbedwars_arena_<name>_min_players%` | Players needed to start |
| `%newbedwars_arena_<name>_spectators%` | Spectators |
| `%newbedwars_arena_<name>_group%` | Group of the arena, or `""` |
| `%newbedwars_arena_<name>_enabled%` | `true` / `false` |

## Per group

Arena groups from `/bw group`. Group names may contain `_`.

| Placeholder | Description |
|---|---|
| `%newbedwars_group_<name>_players%` | Players in all enabled arenas of the group |
| `%newbedwars_group_<name>_playing%` | Players in running games (playing / ending) |
| `%newbedwars_group_<name>_waiting%` | Players waiting in lobbies (waiting / starting) |
| `%newbedwars_group_<name>_max_players%` | Total slots of the group's enabled arenas |
| `%newbedwars_group_<name>_arenas%` | Number of arenas in the group |
| `%newbedwars_group_<name>_arenas_free%` | Waiting arenas that still have room |
| `%newbedwars_group_<name>_arenas_playing%` | Arenas with a running game (playing / ending) |
| `%newbedwars_group_<name>_arenas_waiting%` | Arenas waiting for players (waiting / starting) |
| `%newbedwars_group_<name>_best_arena%` | Arena `/bw join <group>` would pick now (fullest free one), or `""` |

An unknown group returns `""`.

## In shop items

**(2.8-beta)** Placeholders also work the other way round: the shop names and descriptions of shop items, upgrades and traps, and the names and descriptions of menu categories can use any PlaceholderAPI placeholder, and the player who opens the menu sees their own values. The item a player receives when buying keeps its normal text on purpose, so bought blocks still stack. See [Shop items](shop-and-upgrades.md#shop-items-itemsyml).

## In messages

PlaceholderAPI placeholders also work in the language files, including the arena and team chat formats. See [Placeholders and colors in messages](configuration.md#placeholders-and-colors-in-messages).
