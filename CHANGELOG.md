# Changelog

All notable changes to NewBedwars are documented here.

## [3.0.0] - 25.12.2026

The first stable release. See the [upgrade guide](https://l299l.github.io/NewBedwars-Free/upgrading/) before replacing the jar.

### Added
- **Below-name title** - `BelowName.Title` in `tablists.yml` adds a separate second part after the health, for example `20 ❤`
- **Win streaks and playtime** - Player stats now also track the current and best win streak, time played in games, and the first and last game; win streaks and playtime are shown in `/bw stats`, the profile and the `stat_win_streak`, `stat_best_win_streak`, `stat_playtime` and `stat_playtime_formatted` placeholders. Existing players start at 0. With MySQL the new columns are added on the first start; if the database user may not change tables, a warning is shown and everything else keeps working
- **Top lists for best win streak and playtime** - Two new leaderboards for placeholders
- **NaturalRegeneration gamerule** - Arenas can turn natural health regeneration off for the whole game (default on). Every game now starts with the arena's setting, so a map saved while a phase had turned regeneration off no longer starts without it

### Fixed
- **Custom generators kept** - `CustomGenerators` in `generators/defaultGenerators.yml` is no longer removed on server start and `/bw reload` (in 2.9 it was lost)
- **Arena command list and aliases** - `/tell`, `/w`, `/minecraft:tell` and other vanilla aliases are blocked or allowed together with the command they stand for (`msg`, `teammsg`, `experience`, `teleport`)
- **Network status without CREATE permission** - Works when the table already exists and no longer fills the console with warnings every few seconds
- **Parties after `/bw reload`** - Parties and pending invites are kept
- **Arena saved message** - Now names the arena; a language file with the unchanged old text gets the new one, your own text is kept
- **Game rules on future Paper versions** - Arena and lobby world rules (keep inventory, no daylight or weather cycle, no mob spawning and so on) no longer depend on rule names that Paper 26.x is removing
- **Errors from more than one display** - When two different scoreboards, boss bars or tab list layouts fail, each one is now reported once in the console with its name; before, only the first was shown
- **Arena that fails to load** - No longer leaves a stray waiting boss bar running until `/bw reload`
- **Blank `BelowName.Title`** - An empty or invalid title is treated as not set
- **Imported arenas** - An arena zip whose team display name is longer than 32 characters or contains `<`, `>`, `&` or `§` is refused with an error naming the team
- **Party placeholders** - `party_leader` and `party_members` show player names exactly as they are, never as formatting
- **Panel: network secret** - `/nbwpanel network secret` run from the console no longer prints the secret into the server log; it is written to `network-secret.txt` in the panel folder instead
- **Panel: one-time passwords** - One-time passwords of new or reset panel accounts expire after 24 hours; reset the account again after that. Accounts that were already waiting for their first login get their 24 hours from the first start after the update
- **Panel: login load** - The panel checks at most two passwords at a time and answers further attempts with "busy", and parallel wrong guesses can no longer slip past the login lock
- **Proxy: MySQL driver** - The bundled MySQL driver was updated to a version without known security issues

### Changed
- **Exploded team blocks drop** - Placed wool, glass, terracotta, concrete and other colored shop blocks destroyed by TNT or a fireball now drop as the shop item; before, they disappeared
- **Stable release channel** - New installs check for stable updates (`Updates.Channel: RELEASE`); existing servers keep their setting, set it to `RELEASE` to stop getting beta notices. The same applies to the proxy's `updates.channel`
- **License files** - Every jar now contains the license and a list of the bundled libraries with their licenses
- **Party invites** - `/party invite` with a shortened form of your own name is refused like inviting yourself
- **Smaller plugin jar** - The plugin no longer bundles two libraries it only used to format arena files, so the jar is about 2.8 MB smaller. Arena files saved from now on are written as `"key": value` instead of `"key" : value`; old files load as before

### Addon API
- **API version 3** - `getApiVersion()` returns 3. Addons built for 2.9-beta or older that use removed methods must be rebuilt against 3.0.0
- **Removed** - The members deprecated in 2.8-beta and 2.9-beta (`TeamView.getColor`, `TeamEditor.setColor`, `ArenaEditor.createTeam(String, ChatColor)`, `CommandContext.SETUP_BUILDING`, `ShopGui.closeOnTransaction`), the older `ShopGui`, `ShopItem` and `ModeInfo` constructors and `ModeInfo.getScoreboards()`
- **One way to register placeholders** - `getText().registerPlaceholder(owner, name, scope, resolver)`; `NewBedwarsAPI.registerPlaceholder`, `TablistService.registerPlaceholder`, `TextPlaceholder` and `TablistPlaceholder` are gone
- **Per-player overrides belong to an addon** - `ScoreboardService.setPlayerScoreboard`, `clearPlayerScoreboard`, `hide`, `show` and `TablistService.setPlayerLayout`, `clearPlayerLayout` take the addon as first argument; an addon can only clear its own override, and its overrides are removed when it is disabled
- **Null rules** - The whole API is annotated with `@NotNull`/`@Nullable`; `NametagService` and `BelowNameService` also take `String` texts. Event constructors are internal and not part of the API
- **Building and protection** - Addons can mark blocks as player-placed so players can break them (`ArenaView.markPlacedBlock`), and check build protection (`canBuild`, `isInTeamBase`, `TeamView.getBase`/`getBuildProtection`)
- **`PlayerDeathArenaEvent`** - Fires before a death in an arena is handled; cancel it to let the player survive, or change the respawn delay and whether the player keeps their resources
- **`GameEndEvent`** - New `getReason()` and `getWinners()`; `ArenaView.setStatsRecorded` turns off stats for a game
- **Rules for addons** - Every `register*` method has a matching `unregister*`; a broken addon callback is logged once with the addon's name instead of stopping the game logic; methods that change state must be called on the main thread; `ArenaView`/`TeamView.isValid()` and the new `NewBedwarsReloadEvent` tell when held views are stale
- **Game control** - End a game with a chosen winner, move a player to another team, eliminate or respawn a player, set the phase time and the start countdown, cancel a rejoin slot; gamerules as an enum
- **New events** - Game starting and countdown, arena messages per player (change or hide them), generator drops, shop open and close, arena setup start and finish, arena created and deleted, language change, stats change; arena chat can be cancelled; spectate events carry a reason; a cancelled join can show the addon's own message
- **More data** - Full arena, team, player, generator and map-vote information, including player state in a game, kill weapon, void kills and assists
- **Shop items** - Open the shop or upgrades for a player, recognise, create and give shop items; item logic gets the clicked block
- **Parties, groups, language** - Party actions and party plugins as the party source (single server), create and edit arena groups, weighted map votes, set a player's language
- **Player data and stats** - Addons can save their own data per player (MySQL or JSON) and read win streaks and playtime; admins can set or reset stats through the API

## [2.9-beta] - 08.12.2026 "Display Update"

Requires Paper 1.21.4 or newer and Java 21. 2.8-beta is the last version for Minecraft 1.17 to 1.21.3.

### Added
- **MiniMessage everywhere** - Every text you can edit (language files, scoreboards, boss bars, tab lists, shop and menu names, hologram and NPC names) accepts MiniMessage tags such as `<gradient:red:blue>`, `<rainbow>`, `<hover:...>` and `<click:...>`, mixed with `&` codes, `&#RRGGBB` and `&x` colors in one line. PlaceholderAPI results can use them too, and a placeholder that returns only a color (`&x&R&R&G&G&B&B`, `§x...`, `&#RRGGBB` or `&c`) colors the text after it. `Text.BareHexColors` also accepts a plain `#RRGGBB`, `Text.MiniMessageInPlaceholders: false` turns tags in placeholder results off. See [docs/configuration.md](docs/configuration.md#text-formats) ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **Message channels** - A text in the language files can start with `[actionbar]`, `[title]` (with `[subtitle]`) or `[none]` to show it above the hotbar, as a title or not at all. See [docs/configuration.md](docs/configuration.md#message-channels)
- **Your own languages** - Every file in the `language` folder is a language: copy `en.yml` to `it.yml`, set `LanguageName` and translate. `/bw lang` lists them. `Language.UseClientLocale: true` gives new players the language of their Minecraft client (a regional file such as `pt_br.yml` before `pt.yml`). See [docs/configuration.md](docs/configuration.md#languages)
- **Chat in every reader's language** - Arena and team chat is shown with the chat format of the language each player reads, not the sender's. New `SpectatorChatFormat` for spectators and eliminated players (empty = `ArenaChatFormat`), and an optional `LobbyChatFormat` for chat outside arenas: off by default, `LobbyChat.Enabled: true` turns it on. Chat formats can use hover and click. See [docs/configuration.md](docs/configuration.md#chat) ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **Colors in chat messages** - Players with `newbedwars.chat.color` can use `&`, `&#RRGGBB` and the MiniMessage tags you allow in `Chat.AllowedTags` (colors, gradients, rainbow and decorations by default; never click or hover). Without the permission, messages are shown as typed ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **Clickable messages** - Party invites have clickable `[Accept]` and `[Deny]` buttons, the rejoin notice a `[Rejoin]` button, the update notice a download link, and `/bw help` and the setup help commands are clickable too. The texts and hovers are in the language files
- **Scoreboard without numbers** - `HideNumbers` (on by default) hides the red numbers on the right of the sidebar; `HideNumbers: false` brings them back. `{right}` in a line puts the text after it on the right edge, and a line starting with `?` is left out while its placeholders are empty or unknown. The scoreboard title accepts PlaceholderAPI placeholders and `&#RRGGBB` colors, per player; use `TitleEffect: NONE` to keep your own title colors, since `RAINBOW` recolors it. See [docs/configuration.md](docs/configuration.md#scoreboard-placeholders) ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **Scoreboards per mode** - `Scoreboards` in `modes.yml` picks the waiting, in-game and ending scoreboards of a mode. The tab list `Lobby` section can show a scoreboard to players outside arenas (`Scoreboard`)
- **Animations** - `animations.yml` defines animated texts; `{anim:Name}` shows the current frame in scoreboard titles and lines and in tab list headers, footers and names. Tab list headers and footers can also list their own frames. See [docs/configuration.md](docs/configuration.md#animations)
- **Name tags** - Players get a prefix and suffix above their head and in the tab list (the shipped layout shows `[R] Name` in the team color), with `ALWAYS`, `TEAM` or `NEVER` visibility. Set per state in `tablists.yml` (`Nametag`); spectators' tags are hidden. Lobby players can get them with `Lobby.Nametags`. See [docs/configuration.md](docs/configuration.md#custom-tab-list) ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **Tab list sorting** - `Sort` in `tablists.yml` orders the tab list: your own team first, by team, living players, kills, final kills, name or any PlaceholderAPI value. New installs sort by team, then name
- **Health under names and in the tab list** - `BelowName` shows the health under a player's name (off by default), `TabHealth: HEARTS` or `INTEGER` shows it next to names in the tab list
- **Team names and colors** - The new `teams.yml` sets the name, short tag, color (also `#RRGGBB`) and an optional gradient for each team. Entries are per wool color, the color you use in `/bw createTeam`, and empty values keep the standard look. The color is used for the scoreboard, tab list, name tags, chat, boss bars, NPC names and menus; blocks, wool and armor keep their normal colors. Team names in the language files (`TeamName-<COLOR>`) are translated per player. See [docs/configuration.md](docs/configuration.md#team-names-and-colors) ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **Boss bar progress** - `Progress` in `bossBars.yml`: `FIXED` (with `Value`), `PHASE` (time left of the game phase), `COUNTDOWN` (start countdown) or `WAITING` (players compared to the minimum)
- **New placeholders** - `ping`, `health`, `team_hex`, `team_global_name`, `language`, `party_leader`, `party_size`, `party_members` (empty without a party), `next_phase`, `current_phase`, `start_in`, `start_in_formatted`, `beds_alive`, `team_players_alive`, `stat_fkdr` and `group_<name>_arenas_playing` / `group_<name>_arenas_waiting`, in scoreboards, tab lists, messages and as `%newbedwars_<name>%`. Every built-in placeholder now works everywhere, also in PlaceholderAPI. See [docs/placeholders.md](docs/placeholders.md)
- **Everything translated** - Command descriptions and examples (`/bw help`, setup help), the setup decorations, the arena info menu, currencies and other texts that were English only now come from the language files. The German, Spanish, French and Russian files were translated with AI and may contain mistakes; corrections are welcome
- **PlaceholderAPI in the language files** - Chat messages, announcements and menu texts can use any PlaceholderAPI placeholder, so rank prefixes now work in arena and team chat (for example `%luckperms_prefix%` in `ArenaChatFormat`). In messages about a player (chat, joining, leaving, deaths, parties and so on) placeholders show that player's values; `%viewer:...%` picks the player reading, and death messages also accept `%killer:...%` and `%victim:...%`. See [docs/configuration.md](docs/configuration.md#placeholders-and-colors-in-messages) ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **Picked team color in the tab list and chat** - With the team selector on, the waiting tab list and chat show the color and name of the team a player picked; `%newbedwars_tablist_name%` shows it too, and so do the team placeholders (`team`, `team_name`, `team_color`, `team_hex`, `team_short`, `team_colored`, `team_global_name`) while the arena is waiting, like in scoreboards ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **`WaitingChatFormat`** - Its own arena chat format while the arena is waiting or counting down. Empty by default, which keeps using `ArenaChatFormat` ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **Scoreboard team symbols and time format** - The bed and team symbols of the scoreboard team lines and their layout can be changed in the language files (`ScoreboardBedAlive`, `ScoreboardBedGone`, `ScoreboardTeamOut`, `ScoreboardTeamFormat`, `ScoreboardYouFormat`). `TimeFormat: CLOCK` in `config.yml` shows times as `05:00` instead of `5m 0s` on scoreboards, tab lists and in placeholders ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **PlaceholderAPI in shop NPC names** - `ShopNpcName` and `UpgradesNpcName` accept server-wide PlaceholderAPI placeholders and update every second. Everyone sees the same name, so placeholders that describe a player don't work there ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **Language keys in scoreboards, boss bars and tab lists** - `{lang:Key}` in `scoreboards.yml`, `bossBars.yml` and `tablists.yml` shows a text from the language files in each player's language, so these displays can be translated. The default texts of new installs use it ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **Armor trims per team** - `Trim` in `teams.yml` (`Pattern` and `Material`, for example `silence` and `gold`) puts an armor trim on all armor a team gets in the game, bought armor included. Empty by default. See [docs/configuration.md](docs/configuration.md#team-names-and-colors) ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **No item drops into the void** - The gamerule `PreventVoidDrops` (off by default) stops players from dropping items while there is no block below them ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **Blocked commands in games** - `ArenaCommands` in `config.yml` blocks a list of commands (`BLACKLIST`) or allows only the listed ones (`WHITELIST`) for players and spectators in arenas; aliases and `plugin:command` forms are covered, NewBedwars commands always work. Admins and `newbedwars.commands.bypass` are exempt. Off by default. See [docs/configuration.md](docs/configuration.md) ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))

### Fixed
- **Two boss bars when joining an arena** - The lobby boss bar stayed on top of the arena boss bar for up to a second after joining an arena
- **`/bw` without an answer** - An unknown subcommand, one you lack permission for, or one that can't be used where you are (for example `/bw reload` inside an arena, which only works outside arenas) did nothing; `/bw` now says why (new texts `UnknownSubcommand`, `CommandOnlyOutsideArena`, `CommandOnlyInArena`, `CommandOnlyInSetup`, `CommandNotAvailableHere`)
- **Your own texts in language files** - Texts you add yourself to the bundled language files, German, Spanish, French and Russian included (for example for `{lang:MyKey}`), were deleted on start and `/bw reload`; they are now kept. Changed `/bw help` descriptions carry over to the new description texts ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **Language and quick buy reset on join** - A player whose server had no record of them (wiped player data, or a new game server in network mode) got a new profile, losing their language and quick buy layout; existing settings are now kept
- **Players without saved settings** - They now see the server's `DefaultLanguage` instead of English
- **Waiting boss bar after deleting an arena** - Deleting or restoring an arena that was waiting for players left its boss bar running until `/bw reload`
- **Broken PlaceholderAPI expansions** - An expansion that throws an error is now reported once in the console instead of silently showing the raw `%placeholder%`
- **K/D and W/L decimal point** - The `stat_kd`, `stat_wl` ratios always use a decimal point (`2.3`), also on servers with a non-English system language
- **`%newbedwars_teamColor%`** - Returned nothing; it now returns the team color like `%newbedwars_team_color%`
- **Game time after the game** - The game time showed `0` as soon as the game ended; it now keeps the final game length until the arena restarts
- **Cancelled start** - The old start countdown stayed visible while the arena waited for more players after a cancelled start
- **Stats for offline players** - `%newbedwars_stat_*%` placeholders now also work for offline players (for example in leaderboard plugins), as long as their stats are loaded
- **Your settings in display files kept** - Options you added to a built-in boss bar, scoreboard, tab list layout, animation or team were removed again on start and `/bw reload`; they are now kept
- **`/teams/` outside arenas** - The scoreboard line `/teams/` caused an error for players outside arenas (for example with the lobby scoreboard); it is now left out there ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **Player names in messages** - A player's name is no longer read for color codes, so a name can't recolor the rest of a message
- **Other plugins' scoreboards** - Leaving a game no longer replaces the scoreboard another plugin gave the player; the previous one comes back ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **Language files and `/bw reload`** - Scoreboard statuses (such as "Waiting..."), team selector texts and other newer texts were shown in English in German, Spanish, French and Russian; they are now translated, and texts still missing from your language file are added to it on start so you can translate them. Edited texts and new language files now apply to every message after `/bw reload`; before, command messages kept the old texts until a restart. `/bw lang` without a language lists all installed languages with their names ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **Join NPC hologram status** - `/status/` on join NPC holograms was always English; it now uses the server's default language
- **PlaceholderAPI in boss bars** - PlaceholderAPI placeholders in `bossBars.yml` were not filled in; they are now shown with each player's values ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **Version detection on Minecraft 26.x** - Server versions like `26.3.build.237-stable` were not recognised, so the update check could not compare Minecraft versions
- **`/team/` in arena chat** - `/team/` in `ArenaChatFormat` stayed as text; it now shows the sender's team, or nothing without a team ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))

### Removed
- **Support for Minecraft 1.17 to 1.21.3** - NewBedwars 2.9-beta needs Paper 1.21.4 or newer and Java 21. Use 2.8-beta on older servers. Arena files and player data made with 1.17 to 1.21.3 still load
- **Spigot** - NewBedwars now needs Paper (or a Paper fork such as Purpur). On Spigot it stops at start with a clear console message

### Changed
- **Holograms** - Generator and join NPC holograms support full color, MiniMessage and PlaceholderAPI (server-wide values, refreshed every second)
- **Items and menus** - Names and lore of shop items, upgrades, menu categories and all other menus and items accept the new formats; they are no longer italic by default and menu titles can be colored, also the `GuiName` of shop and upgrade menus ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **Scoreboard, name tag and tab list defaults** - Scoreboard numbers are hidden, players in arenas get `[T] Name` name tags in their team colour, and the tab list is sorted by team, also on existing servers. To go back: `HideNumbers: false` per scoreboard in `scoreboards.yml`, and `Nametag: {Enabled: false}` or `Sort: []` in your `tablists.yml` layouts
- **Scoreboard lines** - Lines can be any length (they are no longer cut off at 40 characters) and keep their colors, `&#RRGGBB` included ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **Countdown title** - The color of the start countdown title is in the language files (`GameStartingCountdownTitle`)

### Addon API
- **API version 2** - `getApiVersion()` returns 2. The API needs Java 21 and Paper 1.21.4 or newer; addons made for 2.8-beta keep working on a 2.9-beta server. See [docs/api](docs/api/index.md)
- **Adventure components** - The display methods also take `Component`s: `AddonBossBar.setText`, `BossBarService.show` and the tab list, scoreboard, boss bar and chat events. The `String` methods stay and are read like the language files. A recompiled addon that passes a plain `null` to these setters needs a cast (`(String) null`) or `Component.empty()`
- **Texts and placeholders** - `getText()` (`TextService`) parses and renders texts, gives messages in a player's language, registers placeholders with a scope (`SERVER`, `PLAYER`, `ARENA`, `TEAM`) and adds addon languages
- **Name tags, health and chat** - `getNametags()` (`NametagService`) and `getBelowNames()` (`BelowNameService`); new events `NametagUpdateEvent`, `ChatFormatEvent` and `TablistSortEvent`; `ArenaChatEvent.getMessageComponent()`
- **Teams** - `TeamView.getTextColor()`, `getColorId()`, `getDisplayNameComponent()`, `getShortName()` and `getArmorTrim()`; `TeamEditor.setColorId` and `ArenaEditor.createTeam(name, colorId)`. The `ChatColor` variants (`TeamView.getColor`, `TeamEditor.setColor`, `ArenaEditor.createTeam(String, ChatColor)`) are deprecated and will be removed in 3.0.0
- **Game and config** - `GameControl.setArmorTrim` / `clearArmorTrim` change a team's armor trim until the arena resets; `getArenaCommandMode()`, `getArenaCommands()` and `isCommandBlocked(Player, String)` read the `ArenaCommands` list; `ModeInfo.scoreboards()` gives a mode's `Scoreboards`

### Panel
- **Requirements** - The panel for 2.9-beta needs NewBedwars 2.9-beta, Paper 1.21.4 or newer and Java 21. Use the 2.8-beta panel with NewBedwars 2.8-beta

## [2.8-beta] - 25.11.2026

### Added
- **Five built-in game modes** - Solo (8x1), Doubles (8x2), Squads (4x4), Rush (about 15 minutes) and Duels (1v1, about 12 minutes), each with its own generator speeds, game phases and upgrade prices. New installs use Squads; existing arenas keep what they have. `/bw setMode <Mode>` copies a mode's generators, phases, upgrade menu and team size into an arena (and warns when the team count differs). Modes live in the new `modes.yml`, where you can add your own. See [docs/game-modes.md](docs/game-modes.md)
- **`/bw setGamePhases <id>`** - Chooses an arena's game phase list in advanced setup
- **Team selector** - Gamerule `TeamSelection` (off by default): players in the waiting lobby get a selector item (`TeamSelector.Item` in `config.yml`) and `/bw team [team|random]`; players who don't pick are placed at the start, and the game waits while fewer than two teams have players. `TeamSelectionBalanced` (default `true`) only allows the least picked teams, `TeamSelectionPartyLeader` (default `true`) lets the party leader pick for the party. Players whose pick can't be kept get a message, and open menus update when someone leaves. Permission `newbedwars.teamselect`, placeholder `%newbedwars_picked_team%`. See [docs/arena-setup.md](docs/arena-setup.md#team-selection) ([#5](https://github.com/l299l/NewBedwars-Free/issues/5))
- **`AllowSpectatingOtherTeams` gamerule** - Default `true`; `false` lets players waiting to respawn watch only their own team with the spectator compass. Eliminated players and `/bw spectate` spectators can still watch everyone
- **Custom tab list** - Configurable header, footer and player name format for waiting, playing and spectating in the new `tablists.yml` (team-coloured names by default). Pick a layout per arena with `/bw setTablist <layout>`, per mode with `Tablist` in `modes.yml`, or for all with `DefaultTablist`. The lobby tab list is off by default (`Lobby.Enabled`), `Tablist.Enabled: false` turns the feature off. Your own layouts are kept when the config updates. See [docs/configuration.md](docs/configuration.md)
- **Lobby boss bar** - `MainLobby` in `bossBars.yml` (off by default) for players in the lobby; `/players/` counts lobby plus arena players, `/max_players/` all enabled arenas. Replaces the old `Lobby` entry, which was never shown
- **`LobbyJoinMessages` option** - Top-level in `config.yml` (default `true`): `false` turns off the "<player> joined/left the game" message that players outside arenas see, on every server type (the vanilla message is always hidden). The texts `PlayerJoinedServer` and `PlayerLeftServer` accept `{player}` as well as `/player/` and PlaceholderAPI placeholders (for example a rank prefix) for the joining or leaving player ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **Start countdown options** - `StartCountdown` in `config.yml` sets the title, chat message and sound of the countdown before a game separately: `Enabled: false` turns one off, `LastSeconds: 3` shows it only in the last 3 seconds (0 = every second, as before) ([#6](https://github.com/l299l/NewBedwars-Free/issues/6))
- **More PlaceholderAPI placeholders** - Team (`team_colored`, `team_short`, `team_players`, `team_alive`, `team_bed`), arena (`min_players`, `spectators`, `teams_total`, `teams_alive`, `next_phase`, `phase_time`, formatted times, `in_arena`), the plugin's tab list text for TAB (`tablist_name`, `tablist_header`, `tablist_footer`, also with `Tablist.Enabled: false`), server totals (`lobby_players`, `total_players`, `arenas_waiting`...) and more per-arena ones. PlaceholderAPI placeholders now also work in scoreboard lines. See [docs/placeholders.md](docs/placeholders.md)
- **Placeholder styles** - In scoreboards, boss bars, tab lists, join NPC holograms and messages every placeholder works as `/name/` or `{name}`; case and underscores in the name don't matter (`{max_players}` = `/maxplayers/`). Custom boss bars and scoreboards you add are no longer removed by the config update
- **Shop items that run commands, open menus or give permissions** - New `onBuyEvent` actions in `items.yml` and the panel's shop editor: `COMMANDS` (as console, or as the buyer with `player:`; `{player}`, `{team}`, `{arena}` are replaced), `OPEN_GUI` (`gui`) and `GIVE_PERM` (`givePermission`, lasts until the player leaves, is eliminated or the game ends, kept across `/bw rejoin`). See [docs/shop-and-upgrades.md](docs/shop-and-upgrades.md#commands-menus-and-permissions)
- **Shop item prices per menu** - An `ItemPrices:` section in a shop menu file changes price, currency and amount per menu (for example cheaper items in solo arenas); editable in the panel
- **Pay with any item** - `priceType: OTHER` with `priceMaterial: <item>` (for example nether stars)
- **Custom generators** - A `CustomGenerators` section in generator files defines generators that drop any item; place them with `/bw setGenerator OTHER <id>`. Before, `OTHER` did nothing
- **PlaceholderAPI in the shop** - Names and descriptions of shop items, upgrades, traps and categories accept PlaceholderAPI placeholders, per player. The received item keeps its normal text so blocks still stack ([#5](https://github.com/l299l/NewBedwars-Free/issues/5)). See [docs/shop-and-upgrades.md](docs/shop-and-upgrades.md#shop-items-itemsyml)
- **Leaderboard placeholders** - `%newbedwars_top_<stat>_<position>_name%` and `_value%` (wins, kills, final_kills, beds; places 1-10), refreshed every `Leaderboards.RefreshSeconds` (60), network-wide with MySQL. See [docs/placeholders.md](docs/placeholders.md#leaderboards)
- **Manual backups are kept** - `/bw arena backup` files end in `-manual` and are never auto-deleted; `/bw arena restore <name>` without an id restores the newest one with its map. See [docs/arena-setup.md](docs/arena-setup.md#backups-and-moving-arenas)
- **Web panel** - Permission `shop.commands` is needed for shop items with `COMMANDS` or `GIVE_PERM` (they run as console). A **Modes** tab lists modes with settings and phase timelines; **Shop > Arenas** shows each arena's mode, generator config, phases and team format, and `modes.apply` applies a mode to a waiting arena (`modes.view` needed to see it). `modes.edit` creates, edits and deletes modes, phase lists and generator configs (built-in modes can't be deleted, nor anything still in use). The dashboard aligns team columns and has a **Group arenas** selector by team format. The roles editor groups permissions with toggles, counters, select/clear all and a "sensitive" mark. See [docs/panel.md](docs/panel.md#game-modes)

### Fixed
- **Shop purchases** - The shop says why a purchase failed (not enough resources, no permission, already owned, upgrade maxed, not buyable here; messages `ShopNoPermission`, `ShopAlreadyOwned`, `ShopUpgradeMaxed`, `ShopUnavailable`). Spectators, players outside the game and purchases outside a running game are refused. A mistyped price (`price: 1O`) no longer makes an item free, the editor rejects -1, and a bad `UpgradePrices` entry is reported. Iron or other resources in the off-hand can now pay (they were counted wrongly or not taken)
- **Upgrade menu** - Buying an upgrade or trap now updates the menu you are in (the prices and levels change) instead of jumping back to the first upgrade page
- **Shop menus** - Switching between shop categories no longer moves the mouse cursor back to the middle of the screen ([#5](https://github.com/l299l/NewBedwars-Free/issues/5))
- **Arena setup** - A player who falls into the void or dies while setting up is returned to the setup spawn in creative with their items, until they leave setup. `/bw arena setup <name> -l` only adds players who may set up arenas, and its tab completion lists only arenas that can still be set up
- **Death messages from the lobby** - A player dying outside an arena no longer shows the vanilla death message to players in arenas; only players outside arenas (and the console) get it. The `showDeathMessages` gamerule is respected, and while nobody plays in an arena the message stays untouched for other plugins (e.g. Discord bridges)
- **Chat** - A player waiting to respawn no longer sees every arena message twice ([#6](https://github.com/l299l/NewBedwars-Free/issues/6)). Under lag, arena chat no longer reaches the whole server (and shows twice in the arena), and lobby chat no longer reaches players in games
- **End-game boss bar after leaving** - When the last opponent left with `/lobby` or disconnected and the game ended because of it, the player who left kept the "game ending" boss bar in the lobby; they no longer get it
- **Spectators** - The spectator compass no longer triggers the WorldEdit navigation wand ("No block in sight"). Respawned or rejoined players no longer see spectators, arrows, fireballs and pearls pass through them, and they can't hit iron golems and silverfish or open the team shop and upgrades
- **Settings that had no effect** - `ShowNextSpawnTime: false` hides the spawn countdown, and `AllowPrivateChat: false` blocks private messages (`/msg`, `/tell`, `/w`, `/r`, EssentialsX variants) to and from players and spectators of a running game (admins with `newbedwars.bw.admin` excepted)
- **Permissions** - `newbedwars.bw.rejoin`, `.spectate`, `.lang`, `.help` are now checked and `.join`, `.lobby` always are (all default to `true`). The arena and group sub-permissions (`newbedwars.bw.arena.create`, `.delete`, `.enable`, `.setup`, `.backup`, `.restore`, `newbedwars.bw.group.<sub>` and others) work on their own, also on permission plugins that don't expand children, and `/bw help` and tab completion show only what a player may use
- **Tab completion** - `/bw team` suggests teams only when you can pick one, and `/bw arena enable` / `disable` only suggest arenas that can be switched
- **Kill credit** - TNT kills go to whoever placed it; `AllowTeamDamage: true` no longer disables kill credit or lets spectators hit players; hits cancelled by other plugins don't count; your own projectile no longer makes you your killer; loot that doesn't fit is dropped instead of lost
- **Rejoin and wins** - `/bw rejoin` during the respawn countdown counted a player twice so the team could never be eliminated; it now only works for players who really left. A rejoined winner no longer gets a loss, and final-killed members of the winning team get the win (players who quit still get a loss)
- **Players stuck in a game** - A player who leaves the arena world by another plugin or command (for example `/spawn`) now leaves the game properly, also during the end countdown (no more wiped inventory in their next game); a spectator who joined another arena is no longer pulled out when the first one resets. Players who reach a running or waiting arena by `/tpa`, `/home` or a portal without joining are sent to the lobby (`NotInThisArena`) and can't build there; admins and players in setup are exempt
- **`GAME_END:MOST_KILLS`** - Kills of eliminated or disconnected members count, eliminated teams can't win, a tie is a draw. An unknown `GAME_END` value ends the game as a draw with a console warning instead of skipping the end screen and stats
- **Smaller game fixes** - Bedrock next to a bed isn't a bed; an eliminated team's generator stops; lobby potion effects are cleared on join; no "X left the arena" spam at game end; a party leader gets an error when no member could join; when the party leader leaves, an online member becomes leader; fireballs push their owner like TNT and push teammates without damage when `AllowTeamDamage` is off; alarm trap title, shop, upgrades, golem and dragon name tags and some `/bw help` lines are translated; `/bw game nextPhase` in the last phase says so; an invalid `BasicSword` no longer breaks the game start
- **Scoreboard** - Status and "YOU" labels are translated (`Scoreboard*` keys), unchanged lines no longer flicker, and the sidebar is limited to 15 lines (blank lines dropped first) so with 8 teams the bottom lines aren't cut off. On 1.17-1.20.2 lines over 40 characters are shortened instead of erroring
- **Arenas with their own generator config** - An arena using another config via `/bw setGeneratorLeveling` now uses that config's levels and spawn rates (forge upgrades no longer stopped early or errored), and changes apply at once when no game is running
- **Arenas from older servers and disabled arenas** - Shop NPCs saved as `MUSHROOM_COW` or `SNOWMAN` (1.17-1.20.4) work on 1.20.5+ and unknown NPC types become villagers with a warning. An arena disabled at start because of a problem keeps its saved state and is enabled again once fixed; `/bw arena disable` still disables permanently
- **`/bw reload`** - Stats in `playerStats.json` no longer double, void checks no longer pile up (lag, double rescues), idle boss bars stop after a reload or shutdown, and a reload is refused while a map is resetting or an arena is being enabled, restored, copied, imported or deleted
- **Broken files are never silently replaced** - An invalid language, scoreboard, boss bar, generator, config or `groups.json` file is moved aside as `<name>.corrupt-<time>` with a console error; a damaged `playerStats.json` too, and a damaged `items.yml` / `upgrades.yml` isn't saved over (the panel's shop editor refuses changes until fixed). A wrong `config.yml` value (`RejoinTime: five`) uses the default and names the setting, a broken `GamePhases` entry is skipped, a boss bar without `Texts` doesn't error, and `CustomGenerators` is no longer removed on every start
- **Config backups** - `config.yml`, language files, `bossBars.yml`, `scoreboards.yml` and `defaultGenerators.yml` are copied to `data/backups/config/<version>/` once per plugin version before updating; a failed backup no longer stops the file itself from being saved
- **Maps, templates and backups** - The legacy rollback (`Rollback.UseLegacySystem: true` or no template) really resets the map. Templates and backup/export zips are only replaced or named once complete, so interrupted updates are undone and failed backups never restored. A restore applies the map before the arena file; an arena whose map can't be restored is loaded disabled with the reason
- **Arena maintenance** - Enabling, deleting and copying do their file work in the background. While a map is saved it can't be built on, blown up or changed by pistons or fluids, and saving, backup, export, enable and restore can't overlap. Deleting is refused while enabling or resetting, `/bw arena create` while that name is being deleted, a double-click copy no longer deletes files, a copy or import cut off by a crash is restored on the next start, and a deleted arena leaves its group
- **Server shutdown** - Stopping waits up to 30 seconds for a running map reset, enable, copy, import, restore or delete (unfinished maps are restored on next start). An error in one arena no longer skips saving lobby and player data, nothing errors after the plugin is disabled, and players in setup get a translated kick message (`ShutdownKick`)
- **MySQL** - Saves run one at a time (plugin and proxy), the UUID table move is all-or-nothing, and failed stat saves are retried but never twice. Stats that can't be saved go to `data/pending-stats.jsonl` and are saved once the database is back, shutdown gives pending saves 15 seconds without freezing, lost saves are logged, leaderboards are read once per game end and the stats table is indexed
- **Network and panel** - Without `LocalLobby`, a player whose move to the lobby failed is retried instead of staying invisible on the game server. In the web panel, switching pages no longer starts extra refresh loops. The proxy `config.yml` accepts values written as text (`"true"`, `"10"`) and names unreadable ones
- **Game phase comment** - The `config.yml` comment now says phase actions run when the phase starts and `Duration` is how long it lasts

### Security
- **Imported arenas** - The resource pack link is removed; an `arena.json` over 8 MB or with team names other than letters, digits, `_`, `.`, `-` is refused. The docs now say importing arenas is as trusted as the console (command blocks, datapacks) and config backups keep old secrets
- **Addon admin commands** - Addon admin and setup commands are limited to admins (`newbedwars.bw.admin`), players in setup, or holders of the permission the addon names; before, any single admin permission (for example `newbedwars.bw.update`) was enough
- **Shop commands with unusual player names** - On offline-mode servers a console command with `{player}` is skipped (with a warning) when the name isn't a normal Minecraft name, so it can't act as a target selector
- **Web panel** - `/nbwpanel user create`, `reset`, `delete` and `network forget` need op in game and can't be used from command blocks. A damaged `peers.json` is moved aside, readable pins are kept, and the gateway never trusts a new node certificate by itself (also after restart) until `/nbwpanel network forget <node>` (lock in `peers.json.locked`). Locked-login requests are logged once per lock, the activity log rotates at 5 MB, user names can't fake console lines, deeply nested request bodies are refused, and slow connections (over 10 seconds for a request, 30 for a stalled upload) are closed while the panel handles more requests at once

### Changed
- **Game phases and modes have their own file** - `GamePhases` and `Modes` moved from `config.yml` to `modes.yml` ([docs](https://l299l.github.io/NewBedwars-Free/game-modes/)). Existing servers are migrated on first start (the old `config.yml` is backed up), missing built-in modes are added back, your own modes and comments are kept
- **`DefaultGenerators` and the `Default` phase list are deprecated** - They still work and existing arenas keep using them; new arenas use the built-in modes (Squads by default)

### Removed
- **`DefaultMaxTeams`** - Never had an effect; an arena has as many teams as are created in setup
- **`RequireJoinPermission` and `RequireLobbyPermission`** - The join and lobby permissions are always checked now; deny them with a permissions plugin
- **`CloseOnTransaction`** - Never had an effect; shops stay open after a purchase as before. Old menu files still load

### Addon API
- **Tab list, scoreboard and boss bar** - Read and set an arena's tab list layout (`ArenaView.getTablist`, `ArenaEditor.setTablist`), give single players another layout or scoreboard, hide or refresh the scoreboard, show own boss bars (removed when the player leaves), and change or cancel output via `TablistUpdateEvent`, `ScoreboardUpdateEvent`, `BossBarUpdateEvent`. `registerPlaceholder` placeholders work in `tablists.yml`, `scoreboards.yml` and `bossBars.yml`. See [docs/api](docs/api/index.md)
- **Modes and shop** - `getModes()` returns a `ModeService` to list, create, edit and delete modes, phase lists and generator configs and to apply a mode to a waiting arena (`applyMode`); `ArenaView` has `getGeneratorConfig()` and `getGamePhases()`. `ShopGui.itemPrices()` and `ItemPrice` read and change `ItemPrices`; `ShopItem` has `commands`, `openGui`, `givePermission` and `priceMaterial` (old constructors still work)
- **API version and compatibility** - `getApiVersion()` goes up with every release that adds to the API (1 = 2.8-beta). From 3.0.0 on, minor releases only add and removals need a deprecation first (`docs/api/`). `ShopGui.closeOnTransaction` and `CommandContext.SETUP_BUILDING` (use `SETUP_AUTOMATIC`) are `@Deprecated(forRemoval = true)` for 3.0.0
- **Players, parties and messages** - `join`, `spectate`, `leave` and `sendToLobby` work like the commands and return a `JoinResult`; `getParty(Player)`, `PartyChangeEvent`; `getLanguage`, `getMessage` and `registerMessages` for texts in each player's language
- **Stats and game control** - `getStats(UUID)`, `loadStats(UUID)`, `addStat` (saved like a normal game, also to MySQL and leaderboards); `destroyBed`, `eliminateTeam`, `setUpgradeLevel`; `ArenaView.getMaxPlayers()`, `getTeam(Player)`, `isSpectator(Player)`
- **Events** - `ArenaStateChangeEvent` (including countdown start and cancel), `TeamsAssignedEvent`, `PlayerRespawnArenaEvent`, `PlayerSpectateEvent`, `TrapTriggerEvent` (last two cancellable), `ShopItemStackEvent` (change the item a shop shows and gives per player); `ShopPurchaseEvent.setPrice` and the buyer's team
- **Addon commands and teams** - `AddonCommand.permission()` names the permission a command needs (without one: admin commands for admins, setup commands for players in setup). `TeamEditor.setDisplayName` changes the name players see without renaming the team. Addons see custom generators as `CUSTOM` with their id and can place them (`ArenaEditor.addCustomGenerator`)
- **Documentation** - Corrected wrong or contradicting descriptions, documented threads, null values, errors and the meaning of each reason and purchase type, and replaced "Available from" notes with version tags IDEs show

## [2.7-beta] - 16.11.2026

### Added
- **`/bw game broadcast <message>`** - Admins in a game can send a highlighted message (with `&` colours) to every player and spectator of their arena
- **Smarter Ender Dragons** - Dragons from the Dragon Buff upgrade now patrol over the middle of the map, hunt enemy players (first those near a bed), dive at them and climb back up, aim their fireballs ahead of moving targets, and never fly off the map. Dragons break every block they fly through except beds and the blocks listed in `DragonIndestructibleBlocks` (the map is restored after the game). A player killed by a dragon gets a "killed by the <team> dragon" message; nobody gets a kill for it. A dragon never hurts its own team and disappears as soon as its team is out. Speed, turn rate, patrol height and radius, margin, target and attack range and fireball interval/speed can be changed in the new `Dragon` section of `config.yml`
- **Update notifications** - NewBedwars looks for new versions on Modrinth (GitHub as a fallback) every 12 hours and writes one console line when one is out; admins (`newbedwars.update.notify`) get one chat line with a download link when they join. `/bw update` checks now, `/bw update download` downloads the new jar (checksum verified) into `plugins/update/` so the server installs it on the next restart. Optional `Updates.AutoDownload: true` does that automatically; `Updates.Notify` and `Updates.Check` turn the messages or the whole check off, `Updates.Channel` picks RELEASE, BETA or ALPHA versions. The proxy plugin reports new proxy versions in its console and in `/nbwproxy` (`updates:` in its config)
- **Web panel (new addon `NewBedwars-Panel`)** - A separate jar that adds a browser admin panel on port 8150 (HTTPS with a self-signed certificate by default). Shows every arena live (state, players, phase, game time, teams and beds), online players, TPS and memory, and lets you enable, disable, back up, restore, reset, copy, export (download) and delete arenas and import uploaded arena zips. Player stats and leaderboards, game control (start, stop, skip phase, broadcast) and a live game log per arena (chat, team chat, kills, beds, phases, and commands used inside the arena such as `/bw game` or `/gamemode`; player commands like `/lobby`, `/party` or `/msg` are left out, see `GameLog.IgnoredCommands`). A shop editor: edit shop items (material, amount, price, what buying does, item logic, enchantments, flags, permission) and their name and descriptions in every language with a live colour preview; build shop and upgrade GUIs on a visual slot grid with drag and drop, categories and header/footer rows; pick the shop and upgrade GUI of each waiting arena. Changes apply at once and items and GUIs still in use can not be deleted; the previous version of every changed file is kept in `data/backups/shop/`. Accounts are created from the console with `/nbwpanel user create <name> <role>` (one-time password, changed at the first login); `/nbwpanel status` shows the address and certificate. Built-in roles `admin` and `staff` (view only) plus your own roles with chosen permissions, a lock after 5 wrong passwords, and an activity log of every action. English and Polish. **Network mode**: run one panel on the lobby server (`Network.Role: GATEWAY`) and a panel on every game server (`Network.Role: NODE`), connected with a shared `Network.Secret` (`/nbwpanel network secret`) and a `Network.Peers` list. The gateway shows every server (status, players, TPS, arenas; servers that do not answer are marked offline) and all their arenas in one list, and opens any arena, game log, shop editor, stats and arena import/export of another server through the same login. The built-in `staff` role can look at every server of the network. The shop editor's Items and GUIs tabs have buttons that copy the items or GUIs of the selected server to all other servers when pressed. Game servers only answer their gateway (their own logins can be allowed with `Network.NodeLogin`), every action is recorded in the game server's activity log as `user@gateway`, and the gateway remembers each game server's certificate on first contact (`/nbwpanel network forget <server>` after a certificate change). Panels without `Network.Role` behave as before. Setup: [docs/panel.md](docs/panel.md)
- **Upgrade prices per level with their own currency** - Upgrade and trap prices are now in `data/upgrades.yml`: every level has its own price and currency (iron, gold, diamond or emerald), and the number of levels in the list is the number of levels a team can buy (up to what the upgrade supports). An upgrade GUI file can override the prices for the arenas that use it (`UpgradePrices:` section), for example cheaper upgrades in solo arenas. The prices from `config.yml` are moved there automatically on the first start. The web panel has a new **Upgrades** tab to edit them, price overrides in the GUI editor and a button to copy the prices to the other servers of a network

- **Automatic arena setup** - The "Automatic" setup mode now works. Build the arena, run `/bw startAutomaticSetup [radius]` and the plugin scans the map for beds (one team per bed color), diamond/emerald blocks (arena generators), iron/gold blocks next to a bed (team generator) and marker signs (`[spawn]`, `[shop]`, `[upgrades]`, `[gen]` with an optional team color), guesses the base and block-protection areas, and then walks you through what is still missing with clickable chat buttons. Settings are under `AutomaticSetup` in `config.yml`

- **`/bw info [gui]`** - The setup status command was renamed from `/bw arena` to `/bw info` (it only exists while you are in setup mode)

- **Complete German, Spanish, French and Russian translations** - About 380 messages that were still shown in English in these languages (setup, death causes, map voting, network mode, stats and more) are now translated

- **Tidier `config.yml`** - The settings are grouped in a clearer order (general, arena defaults, gameplay, chat, phases, dragons, maps, setup, NPCs, storage, updates, network) with one short comment each. Nothing was renamed: your existing `config.yml` is put into the new order on the next start and keeps all its values

### Fixed
- **Setup admins no longer fall** - Admins teleported into an arena by `/bw arena create` or `/bw arena setup` start flying, so they don't drop into the void when there are no blocks below
- **Upgrade icons bought as shop items** - An upgrade icon placed in a GUI as a normal item (`ci:`) no longer sells the upgrade for free or for one flat price; it costs the same as the upgrade slot
- **Upgrade prices changed in the web panel had no effect** - Upgrade icons no longer have a price of their own; the price shown and charged always comes from the upgrade prices
- **Shop files are no longer rewritten** - `items.yml` and the GUI files in `data/guis/` are only written when something is changed (shop editor, new upgrade icons), not on every `/bw reload`, so hand edits are kept. Saving a GUI no longer loses category descriptions, the `Fill`/`Empty` settings or names that start with `&`, and keeps the GUI in its own file
- **One broken shop entry no longer breaks the whole shop** - An item with an unknown material, enchantment or flag (for example from a newer Minecraft version) is skipped with a console warning and kept in `items.yml` unchanged; a GUI file that can not be read no longer stops the other GUIs from loading, and a missing item in a GUI only empties that slot
- **Potion items lost their logic** - Items with `itemLogic: POTION` kept it only until the next save
- **Duplicate shop items after `/bw reload`** - Reloading no longer keeps the old item list next to the new one
- **Item names in other languages** - Shop items without a translation now show the English name instead of the internal item name
- **Addon commands in a game** - Addon `/bw` subcommands used by players inside a game now get the player's arena instead of none
- **Dragons breaking protected blocks** - Blocks listed in `DragonIndestructibleBlocks` (e.g. obsidian) are no longer destroyed when an Ender Dragon flies through them
- **Death reasons in the web panel** - The game log showed "custom" for players who fell below the quick-void height, and "explosion" or "hit" for Ender Dragon kills. It now shows void and dragon, also when another player knocked the victim into the void (the kill is still credited to that player)
- **Death messages in the player's language** - Deaths without a killer (fall, fire, lava, explosions, ...) showed the cause in English; the cause now comes from the language files (`DeathCause-*` keys)
- **Stats kept after a name change** - Player stats, language and quick-buy settings are now stored by UUID instead of player name, so a player who changes their Minecraft name keeps everything and a new player who takes an old name no longer inherits its stats. Existing data is moved automatically on the first start (old JSON file kept as `playerStats.json.before-uuid`; MySQL data is copied to the new tables `nbw_player_data` and `nbw_player_stats`, the old tables stay as a backup). Programs that read `nbw_stats` directly must switch to `nbw_player_stats`
- **Arena import and restore no longer freeze the server** - Unpacking and copying the map of `/bw arena import` and `/bw arena restore` (and the same actions in the web panel) now happens in the background
- **Arenas with incomplete files** - An arena file with missing fields (no teams, generators, gamerules, times or world name) now loads with defaults instead of not loading at all; broken generator entries are skipped and the arena is loaded disabled with a reason
- **Setup markers** - Moving or removing a team's spawn, bed, shop, upgrades or generator no longer deletes the floating setup labels of other points next to it
- **Potions in the shop** - Potion items could turn into water bottles on some server versions
- **Shop and upgrade NPCs pushed away** - Villagers that were pushed by players are put back on their spot within a second
- **Web panel hardening** - Arena imports are refused when the zip has more than 200 000 files, and two uploads with the same file name at the same time can no longer overwrite each other
- **Players stuck after a death** - A death the game did not catch (for example a player falling out of the world without the quick-void check firing, or a death caused by another plugin) could leave the player as a spectator who never respawned. Deaths in a game are now always handled by NewBedwars, players below the quick-void line are caught even when they do not move, and a player whose respawn countdown stopped gets a new one
- **`/bw game forcestop` tab completion** - Admins now get `forcestop` suggested while a game is ending

### Removed
- **`UpgradePrices` in `config.yml`** - Moved to `data/upgrades.yml` (done automatically on the first start)
- **Team accessories location** - `/bw setTeamAccessories` and its entry in the arena info were removed (it never did anything). Existing arenas load as before

### Addon API
- **Shop items from addons** - `registerShopItem(owner, item[, texts])` adds an `items.yml` entry (material, price, item logic) when it does not exist yet, so server owners no longer add addon items by hand
- **Dragon kills** - `PlayerKillEvent.getDragonTeam()` tells which team's dragon killed the player, and `getCause()` is `VOID` for every void death (also the quick-void height and knock-offs)
- **Setup and arena details** - `getSetupArena(player)` / `getSetupPlayers()` (who is in setup mode and for which arena), `ArenaView.getSetupPlayers()` / `getQuickVoidY()` and `TeamView.getBed()`
- **Upgrade prices** - `getShop().getUpgradePrices()` / `saveUpgradePrices(upgrade, tiers)` read and change the prices per level, `ShopGui.upgradePrices()` the price overrides of a GUI. Prices given to `registerUpgrade` are written to `data/upgrades.yml` on the first registration and can be changed there afterwards
- **Statistics, leaderboards and game control** - `getLeaderboard`, `loadStats` (offline players too, from MySQL when used) and `findPlayers`; `getGameControl()` starts, stops, skips phases and broadcasts like `/bw game`; `ArenaView` shows the next phase and the time left in the current one
- **Shop editor** - `getShop()` reads and changes shop items, their texts per language and shop GUIs, and the shop GUIs of arenas (`ArenaView.getShopGui()` / `getUpgradeGui()`, `ArenaEditor.setShopGui()` / `setUpgradeGui()`)
- **New events** - `GamePhaseChangeEvent`, `ArenaChatEvent`, `BedsDestroyedEvent`, `TeamEliminatedEvent` and `GeneratorUpgradeEvent`
- **Subcommands in several places** - `registerCommand(owner, command, LOBBY, GAME, CONSOLE, ...)` registers one `/bw` subcommand in several contexts at once, instead of one name per context. New `CONSOLE` context: the command also works in the server console (`AddonCommand.performConsole` / `tabCompleteConsole`), and `bw` alone in the console lists those commands. Two commands may now share a name when they are used in different places (lobby, game, setup, console)
- **Arena maintenance** - Addons can enable, disable, back up, restore, export, import, copy, reset and delete arenas like the `/bw arena` commands (`NewBedwarsAPI.getMaintenance()`), and see why an arena was loaded disabled (`ArenaView.getLoadProblems()`). See `docs/api/arenas.md`


## [2.6-beta] - 02.11.2026

### Added
- <span style="color: yellow;">**Network mode (Velocity)** - Run lobby servers and game servers behind a Velocity proxy with the new `NewBedwars-Proxy` plugin. Lobby servers (`Network.Mode: LOBBY`) list the arenas of all game servers in `/bw join`, join NPCs and group placeholders, and send players and parties to the fullest free arena. Game servers (`Network.Mode: GAME`) put arriving players straight into their arena and send them back to a lobby after the game. Parties are handled by the proxy and survive server switches. Optional MySQL status table so empty game servers are still known, and `Network.RestartAfterGames` to restart game servers after a number of games. New permission `newbedwars.network.bypass`. See `docs/network.md`. Single servers (`Network.Mode: NONE`, the default) work as before </span>
- **MySQL storage** - `Storage.Type: MYSQL` keeps player data (language, quick buy) and stats in a MySQL/MariaDB database (`MySQL` section in `config.yml`). Use it on every server of a network and stats, leaderboards and languages are shared everywhere; games on different servers never overwrite each other's results. On the first start with an empty database, the existing JSON data is imported
- **Group placeholders** - `%newbedwars_group%` (group of the player's arena) and `%newbedwars_group_<name>_players|playing|waiting|max_players|arenas|arenas_free|best_arena%` for scoreboards, holograms and menus
- **Map voting** - Put arenas with the same team size into groups (`/bw group`). Players can join a group with `/bw join <group>` or a join NPC. When a game in a grouped arena ends, everyone still there gets a vote item and votes for the next map among the group's other free arenas; when the after-game time is up, everyone joins the map with the most votes (ties are random, parties stay together). Turn it off for single arenas with the `MapVote` gamerule. New permission `newbedwars.bw.group`. The default `AfterGameWatchTime` is now 30 seconds
- **MakeToolsPermanent gamerule** - New arena gamerule (default `true`, also under `DefaultGamerules` in `config.yml`). With `false`, pickaxe, axe and shears are lost on death and must be bought again. Tools were rebalanced: the stone and gold pickaxes are gone from the default shop and the iron pickaxe costs 7 gold
- **Copy arenas** - `/bw arena copy <arena> <newName>` copies an arena with its settings and map, so one map can run several games at once. The copy joins the same group
- **Lobby join NPCs** - Click an NPC in the lobby to join the fullest free arena of a group, join a specific arena or open the arena selector, with a live hologram above it showing players and free arenas. Make the NPC with Citizens and attach it with `/bw npc set`, or without Citizens spawn a simple one with `/bw npc create`. Parties follow the same rules as `/bw join`. New permission `newbedwars.bw.npc`, hologram lines under `JoinNpc` in `config.yml`
- **More translated texts** - The setup info (`/bw arena` in setup mode and its menu), the arena selector, spectate selector, profile, fast-buy editor and upgrade menus, the party help and invite buttons, the `/bw game` messages and the reload kick message now use the language files (English and Polish included; other languages fall back to English)

### Fixed
- **Stats for eliminated and timed-out players** - Players who were eliminated, or whose rejoin time ran out, now get their kills, deaths, losses and games played saved when the game ends
- **Players who already left no longer get pulled back** - Players waiting to rejoin a game that ends are no longer sent to the lobby a second time or have their inventory cleared; spectating another arena also gives up their rejoin slot
- **Player data is no longer overwritten after a failed load** - If the player data file (or database) cannot be read, the broken file is moved aside and saves are paused for that player instead of replacing the real data. Failures are logged
- **Chat and colour codes** - Arena chat respects mutes from other plugins, and players can only use `&` colour codes in arena and team chat with the new permission `newbedwars.chat.color`
- **Party invites** - Accepting an invite while already in a party is refused, an invite to a party that no longer exists fails cleanly, and one party can have at most 10 pending invites
- **Language changes** - `/bw lang` has a short cooldown, and player data is saved in the background without rewriting the file when nothing changed
- **Schematic names** - `/bw arena create ... -sche` only accepts plain schematic names (letters, digits, `_`, `-`, `.`)
- **Deleting an arena** - If some files cannot be deleted, the admin is told and the problem is logged instead of reporting success
- **Arena import limits** - `/bw arena import` refuses archives that would unpack to more than 2 GB or that contain files outside the arena folder
- **Safe loading of item and GUI files** - `items.yml` and the GUI files in `data/guis/` can no longer run code through special YAML tags; a file that contains them fails to load with a logged error
- **Imported arenas** - Importing an arena no longer leaves half-imported files behind when it fails, and imported maps no longer cause duplicate-world errors on Paper
- **Texts in your language** - The game start countdown, respawn, bed destroyed, draw, game ended and arena reset titles, plus several setup messages, now use the language files. Win fireworks use the winning team's color
- **Leave item missing after a game ends** - A player who was waiting to respawn when the game ended now also gets the leave item (bed)
- **Leaving while respawning** - Leaving the game (lobby command, leave item, disconnect) while waiting to respawn no longer keeps the respawn countdown running and throws an error
- **One game to rejoin** - Joining another arena while you could still rejoin a game now gives up that game (you get a message) instead of keeping both, so nobody ends up with several games to rejoin. The arena selector now uses the same checks as `/bw join`
- **Broken arena maps after saving** - Saving or enabling an arena right after changes could copy half-written world data into its map copy ("Unexpected end of ZLIB input stream" after the next reset). Incomplete files are now copied again until they are complete
- **Spectators falling into the void** - Spectators (during the end of a game) and players in the waiting lobby are sent back to the waiting spawn when they fall below the Quick Void level or the bottom of the world, instead of dying and breaking their state. Spectators can no longer take damage
- **Team area setup commands** - `/bw setTeamBasePos1/2` and `/bw setTeamBuildProtAreaPos1/2` now accept `<x> <y> <z>` like the other position commands (tab completion already suggested them). The help of `/bw setWaitingPos1/2` and `/bw setWaitingSpawn` shows the right command name
- **Arena info** - `/bw arena` in setup mode (chat view) now also lists the `MapVote` gamerule, like the GUI. Its "ready" hint now names the right command (`/bw arena enable <arena>`)
- **Special characters in default files** - Bundled language, boss bar, scoreboard and generator files are read as UTF-8, so accents and symbols are no longer garbled on servers with another default charset

### Removed
- **`NETWORK` join NPC action** - `GROUP`, `ARENA` and `SELECTOR` NPCs now work on network lobby servers too. NPCs that still use `NETWORK` keep working as `GROUP` NPCs

---

## [2.5-beta] - 30.10.2026

### Added
- **Addon extensions** - Addons can now register their own shop items, upgrades/traps, armor tiers, phase actions and `/bw` subcommands, store their own data in arenas and teams, and edit arenas (teams, spawns, beds, generators) while they are waiting
- **Team-colored blocks in the shop** - Any shop item made of a white block (wool, terracotta, stained glass, glass pane, concrete, concrete powder, carpet) now takes the buyer's team color, not just wool. Broken team blocks return to the player as the shop item
- **Addon API and events** - Other plugins can now hook into NewBedwars: read arenas, teams and players through `NewBedwarsAPI`, and listen to events for game start/end, joining and leaving, bed breaks, kills, shop purchases, team upgrades, armor, map resets and sending players to the lobby
- **Automatic team assignment** - Teams are now assigned when the game starts instead of when joining, balanced evenly, and party members are kept together when possible
- **`SplitPartiesToStart` gamerule** - Controls what happens when everyone in the arena would end up in one team (e.g. a single big party): `true` (default) splits the party over other teams so the game can start, `false` keeps waiting until players fill at least two teams
- **New map reset system** - Every arena now keeps a pristine copy of its map. After each game the map is replaced by that copy, so crashes, restarts or accidental saves can no longer damage a map. If the server stops during a game, the map is restored on the next start. Use `/bw save` (or enable the arena) after building to update the copy. The old system can be brought back with `Rollback.UseLegacySystem: true` in `config.yml`
- **Arena backups** - New commands `/bw arena backup|backups|restore|export|import|resetmap`. Arena files are also backed up automatically on every save (`Backups.Keep` in `config.yml`)
- **Safer arena saving** - Arena files are written safely (a crash while saving can no longer corrupt them), names with special characters are saved correctly, and arenas with missing spawns or beds now load disabled with the problems shown in `/bw arena list` instead of failing half-loaded
- **Improved `/bw setupHelp`** - Now paginated and clickable like `/bw help`, shows only the commands of your current setup mode, and `/bw setupHelp <command>` shows its description, syntax and example

### Fixed
- **Team colors in arena messages** - Player names in join/leave, kill, bed destruction and arena chat messages, and the winning team name, are now shown in their team color
- **Spectators at the end of a game** - Spectators now see the winner message and title, and the arena restart countdown
- **Team bed command** - `/bw setTeamBed` with a wrong number of arguments or a bad coordinate now shows the usage instead of an error
- **Boss bars** - Boss bar animations no longer pile up and keep running after a game, titles with `/players/` or `/phase/` now stay up to date, the waiting-lobby boss bar comes back after a game, and a short or incomplete bar config no longer breaks loading
- **Player count in the lobby** - The boss bar, scoreboard, arena list and placeholders now show the real number of players while the arena is still waiting
- **Scoreboards** - Scoreboards are no longer updated off the main thread and no longer fail on 1.17 because of long names
- **Messages with special characters** - Arena, team or player names containing `$` or `\` no longer break messages
- **Generators config** - Saving settings can no longer overwrite `defaultGenerators.yml` with a custom generator file
- **Parties** - Disbanding a party now cancels its open invites, and kicking or promoting someone who is not in the party does nothing
- **Fast-buy customizer** - More than 8 categories no longer overwrite the Reset and Save buttons
- **Game phases with several arenas** - Running the same game phases in more than one arena no longer resets or speeds up the other arenas' countdowns, and a failing phase action no longer skips the rest of the phase
- **Shop tools and armor** - Buying a tool replaces your old one of that kind where you put it instead of overwriting other items in your hotbar or duplicating your sword; buying a pickaxe no longer removes your sword's Sharpness; items that do not fit your inventory drop at your feet; armor that no tier knows is refused before you pay
- **Arena names** - `/bw arena create` now only accepts letters, numbers, `_` and `-`, and refuses a name that is already a world on the server; deleting an arena no longer deletes a world that could not be unloaded
- **Player stats** - Stats are now saved safely in the background, so a crash or two games ending together can no longer corrupt `playerStats.json`
- **Forge upgrade** - The first Forge level now upgrades the team generator (it did nothing), and each level speeds up the generator by one tier
- **Team generator speed** - The spawn delay of team generators now follows the generator level instead of staying at the level 1 delay
- **Diamond and emerald generators** - Items now drop exactly after the configured delay (they came one second late) and the hologram counts down correctly
- **Generator amounts** - `MaxAmount` now means a random amount from 1 to the configured maximum, a `MaxAmount` of 0 drops nothing, and a too short `SpawnDelay` list or a missing resource section in a generator config no longer breaks the game.
- **Rebalanced generators** - The default generator config was rebuilt around real resource income: team generators give about 1 iron/s and 0.14 gold/s at the start and grow with every Forge level up to about 3 iron/s and 0.43 gold/s (emeralds from Forge 3, diamonds from Forge 5), the diamond generator now spawns every 30 / 24 / 12 seconds and the emerald generator every 56 / 40 / 28 seconds. The team generator now has 9 levels so all 8 Forge purchases count. Existing servers keep their current `generators/defaultGenerators.yml`; delete it and restart to get the new values
- **Shop and upgrade NPCs** - A zombie NPC no longer sometimes spawns as a baby zombie
- **Items in shop/upgrade GUI** - Players can no longer move items into the shop, upgrade and other menus by shift-clicking them from their inventory
- **Game ending instantly with a party** - A party joining alone no longer starts a game that immediately ends with "your team wins"
- **Iron golem / silverfish kills** - When a player is killed by a golem or silverfish, their resources now drop on the ground instead of going to the owner (the owner still gets the kill)
- **Rejoin timer** - The rejoin countdown is now cancelled when the player rejoins, the game ends, or their team is eliminated, so players can't come back to a lost team or be removed from a later game
- **Party admin quitting** - When the party admin disconnects, the admin role now passes to another online member; a party with nobody online is disbanded, and pending invites from quitting players are removed
- **Game ending when everyone leaves** - If all remaining players leave (or every team is eliminated at once), the game now ends as a draw and the arena resets instead of staying stuck
- **Arena capacity** - An arena can no longer be joined by one player more than its maximum
- **Party join countdown** - Joining as a party now starts the countdown correctly when the minimum player count is reached
- **Leaving during countdown** - Leaving while the game is starting no longer cancels the countdown if enough players remain

### Removed
- **Lava bucket** - Removed from the default shop (Misc category). Servers that already have a shop file keep it until the item is removed from `data/guis/exampleShop.yml`

---

## [2.4-beta] - 22.10.2026

### Added
- **Configurable iron golem lifetime** - Iron golems now despawn after a configurable time period (default: 120 seconds, configurable via `IronGolemLifetime` in `config.yml`)
- **Iron golem spawn limit per team** - Teams can now only have one active iron golem at a time by default (configurable via `AllowMultipleGolems` gamerule, default: false)
- **Spectate selection GUI for `/bw spectate`** - Typing `/bw spectate` without an arena name now opens a GUI showing all enabled arenas, including those that cannot be spectated (grayed out)
- **Arena info GUI** - `/bw arena gui` shows a visual multi-page GUI with arena settings, team details, and generator counts while in setup mode
- **Advanced setup mode** - New setup mode that provides access to gamerules, resource packs, custom GUIs, and generator leveling configuration
- **`/bw setupMode` command** - Reopens the setup mode selection GUI at any time during setup to switch between normal and advanced modes
- **Team accessories location** - `/bw teamAccessories <team> [<x> <y> <z>]` sets a team-specific accessories location (available in advanced setup) (For now does nothing)
- **Improved `/bw help`** - The command list now shows only what you can use in your current situation (lobby, in a game, spectating, admin), is paginated (`/bw help <page>`), translated, and clickable with hover details
- **Better `/bw arena`** - Typing `/bw arena` (or a wrong subcommand) now shows a list of all arena commands with descriptions, and `/bw arena list` also shows each arena's state (setup mode or game status) and player count
- **Game ender chest** - Ender chests in an arena now open a private per-game chest for each player; players' real ender chest contents are no longer wiped when a game starts
- **Armor lock** - Players can no longer take off, swap or shift-click armor during a game, so purchased armor can't be lost or exploited

### Fixed
- **Wrong world generator on 26.1+** - Fixed void world generator on the newest mc versions
- **Leave message during gameplay** - Leaving an arena during active gameplay now shows a different message than leaving from the waiting lobby
- **Silverfish friendly-fire** - Silverfish no longer attack or take damage from their owner or teammates
- **Silverfish block breaking** - Silverfish can no longer break blocks in arenas
- **Silverfish price rebalanced** - Changed from 3 gold to 1 emerald (was too overpowered at original price)
- **Iron golem friendly-fire** - Team members can no longer damage their own team's iron golem
- **Iron golems persisting after game end** - Iron golems now properly despawn when the game ends
- **Portable tower item consumption bug** - Portable tower item is no longer consumed when placement is blocked in a protected area
- **Respawn after game ends** - Players with pending respawn timers no longer respawn after the game has ended
- **Resource pack reload on death** - Resource pack no longer reloads every time a player dies and becomes a spectator (massive UX improvement)
- **Resource pack reload on respawn** - Resource pack is not resent when players respawn from spectator mode
- **Resource pack tracking cleared on leave** - Resource pack tracking is properly cleaned up when players leave an arena
- **Resource pack tracking cleared on restart** - Resource pack tracking is properly reset when arenas restart
- **`/bw arena create` command error** while trying to create with -sche with no installed WordEdit
- **Setup gui** - now it's no longer possible to close it without choosing setup mode
- **Arena disablement error** - Fixed issue with disabling arena while game in waiting and reloading status
- **Plugin error while stopping server** - Fixed issue when stopping server while some arenas was still active
- **Min players** check on join is now correctly processed
- **Rejoin support in arena selection GUI** - Players can rejoin an arena they left mid-game by clicking it in the `/bw join` GUI
- **Player count display** - Bossbar, scoreboard, and GUI player counts no longer include players who left but still have rejoin time remaining

### Removed
- **Special gamerules** - was never actually wired up, so it did nothing

---

## [2.3-beta] - 2026-09-24

### Added
- **`/bw game start` command** - Allows to start countdown timer to start game (No need to use `/bw game forcestart`)
- **26.3 support**

### Fixed
- **Some team colors didn't work when creating team**
- **Ender chest** - The ender chest is now cleared at the start of every game
- **Disabled crafting in arenas**
- **Diamond/Emerald generator** - Interacting with the generator hologram no longer puts the item in the player's inventory
- **Join command tab completion** - The join command tab completion no longer suggests disabled arenas to join

---

## [2.2-beta] — 2026-07-09

### Added
- **Void deaths drop resources** — dying to the void without a player attacker now drops your iron/gold/diamond/emerald at your last standing position instead of losing them
- **Hunger disabled in arenas**
- **Locator Bar disabled in arenas** — the new XP-bar player tracker (26.x+) is turned off on arena worlds
- **`/bw setGeneratorLeveling <configId>`** — pick which `generators/*.yml` config an arena uses, from setup mode

### Fixed
- **Portable Tower direction** — the ladder/entrance now face back towards the player instead of a hardcoded direction
- **Fast-buy reset** — added a "Reset All" button to the Fast-Buy Customizer GUI, and fixed it (and plain Save) falling back to the YAML defaults correctly
- **Fast-buy default grid misaligned** — `exampleShop.yml`'s default fast-buy items are now under the correct category columns
- **Missing translations** — portable tower, fast-buy, and leaderboard/stats/profile messages are now localized
- **Missing permissions** — added `newbedwars.bw.stats`, `.profile`, and `.leaderboard`
- **Lobby location reverting on restart** — was being read before worlds finished loading at `STARTUP`; now loaded lazily

### Changed
- **Renamed `exampleGui.yml`/`exampleGui2.yml`** to `exampleShop.yml`/`exampleUpgrade.yml`
- **Redesigned the default upgrade GUI** — bordered layout, quick-access Home/Traps buttons in the header, and a Home button in the footer so there's a way back out of the Traps page

### Removed
- **`/bw setupGuis` command** — never did anything useful
- **`OtherGenerators` config section** — was never actually wired up, so it did nothing

---

## [2.1-beta] — 2026-06-25

### Added
- **Arena statistics & leaderboards** — wins, losses, kills, deaths, final kills, beds broken, and games played are now persisted to `data/playerStats.json` (or the `Players` MySQL table) and updated at the end of every game; `/bw leaderboard [wins|kills|beds|fk]` shows the top 10 in chat
- **Player profile GUI** — `/bw stats [player]`/`/bw profile [player]` opens a profile GUI showing all lifetime stats; K/D and W/L ratios are displayed alongside raw counts
- **Fast-buy slot customization** — players can rearrange the home-page fast-buy slots in the shop via the "Customize Fast-Buy" button in their profile GUI; preferences are saved per-player and persist across sessions
- **Iron Golem custom item** — spawns a iron golem that  attacks enemies
- **Silverfish custom item** — releases a swarm of 5 silverfish from the buyer's feet that automatically despawn after 30 seconds
- **Portable Tower custom item** —  instantly constructs a team-colored wool tower with a ladder
- **Expanded PlaceholderAPI support** — new placeholders: `%newbedwars_deaths%`, `%newbedwars_team_color%`, `%newbedwars_game_time%`; full lifetime stats via `%newbedwars_stat_wins%`, `stat_losses`, `stat_kills`, `stat_deaths`, `stat_final_kills`, `stat_beds`, `stat_games`, `stat_kd`, `stat_wl`

### Fixed
- **`cancelStart()` NPE** — `countdownTimer` is now null-checked before cancellation
- **`GamePhases` out-of-bounds** — `getCurrentPhase()` and `start()` now guard against `currentPhase >= phases.size()`
- **Respawn upgrade not applied** — `respawnPlayer()` now null-checks `getTeamUpgrades()` before calling `applyPlayerUpgrades()`
- **Win check silently discarded** — the empty `if (checkWin()) {}` block in `killPlayer()` was replaced with a direct `checkWin()` call so game endings trigger correctly
- **`getGameTime()` always returned 0** — game-start timestamp is now recorded in `start()` and elapsed seconds are computed correctly
- **Respawn task leaked on arena shutdown** — the `BukkitRunnable` for player respawn is now stored in `GamePlayer` and cancelled in both `stop()` and `forceShutdown()`
- **`arena_<name>_max_players` placeholder broken** — the per-arena placeholder parser now matches known multi-word suffixes (longest first) instead of using `lastIndexOf('_')`, which was splitting `max_players` incorrectly

### Changed
- **Shop prices rebalanced** 
- **Team-generator rebalanced**

### TODO
- **Fix portable tower direction**
- **Add fast-buy slot reset**
- **Add language support for newest features**
- **Add missing permissions**
---

## [2.0-beta] — 2026-06-22

### Added
- **WorldEdit / FAWE schematic support** — arenas can now be created from a `.schem` / `.schematic` file saved in the WorldEdit or FAWE schematics folder; use `/bw arena create <name> -sche <schematic>` (WorldEdit or FastAsyncWorldEdit soft dependency)
- **PlaceholderAPI support** — `NewBedwarsExpansion` registers 14 placeholders under `%newbedwars_*%`; PlaceholderAPI is a soft dependency so the plugin loads normally without it
  - Per-player: `%newbedwars_arena%`, `%newbedwars_status%`, `%newbedwars_team%`, `%newbedwars_kills%`, `%newbedwars_final_kills%`, `%newbedwars_beds_broken%`, `%newbedwars_players%`, `%newbedwars_max_players%`, `%newbedwars_is_spectator%`, `%newbedwars_phase%`
  - Per-arena: `%newbedwars_arena_<name>_status%`, `%newbedwars_arena_<name>_players%`, `%newbedwars_arena_<name>_max_players%`, `%newbedwars_arena_<name>_phase%`
- **Per-arena resource pack forcing** — `/bw setResourcePack <url|clear> [sha1hash]` sets a resource pack that is sent to every player who joins the arena; SHA-1 hash optional; use `clear` to remove
- **`/bw gamerule <name> <true|false>`** — set any per-arena gamerule from within setup mode without editing files; tab-completes both gamerule names and boolean values
- **More languages** — German (`de`), Spanish (`es`), French (`fr`), and Russian (`ru`) language files added; missing keys automatically fall back to English so partial translations still work fully

### Fixed
- **Sharpness not applied on sword purchase** — buying a sword from the shop now immediately applies the team's current Sharpness upgrade level; previously the enchant was only present after death/respawn
- **Potion effects broken on Paper 1.20.1** — right-clicking a custom potion now reliably applies the effect on all supported server versions; a two-layer approach (cancel in `PlayerInteractEvent` + fallback `PlayerItemConsumeEvent`) with next-tick scheduling ensures exactly one effect application regardless of how a specific Paper build handles the drinking animation
- **Blast-proof glass not protecting blocks below** — explosion handler now also removes from the explosion list any placed block that has blast-proof glass directly above it (one Y-level up)
- **Player can drop sword with Q key** — `PlayerDropItemEvent` now cancels sword drops during an active game while still allowing players to move items into chests
- **Schematic error shows literal `/name/`** — the `SchematicNotFound` message now substitutes the actual schematic name into the `/name/` placeholder before sending
- **`Objective.isRegistered()` compile error in `NScoreboard`** — `isRegistered()` does not exist in the Paper 1.17 API; replaced with plain `obj != null` checks
- **Arenas not cleaned up on server disable or reload** — `onDisable()` now calls `forceShutdown()` on every arena (cancels all tasks, teleports players to lobby, clears scoreboards and boss bars, removes ender dragons — skips world rollback which is unsafe during JVM shutdown); `reloadAll()` calls `stop()` (full rollback) on arenas with active players before clearing the arena maps, so worlds are cleanly reset and reloaded correctly
- **Schematic lookup only searched plugin folder** — schematic resolution now checks the WorldEdit / FAWE schematics directory as a fallback when the file is not found in the plugin's own folder
- **26.2 support**
---

## [1.0.3-beta] — 2026-06-15

### Fixed
- **Potion items not working on 1.21+** — `PlayerItemConsumeEvent` now applies the configured potion effect and removes the item manually; previously the event was cancelled with no effect applied, leaving the potion permanently in inventory on newer server versions
- **Armor can be bought multiple times** — purchasing a `GIVE_ARMOR` item is now blocked when the player's current armor tier is equal to or higher than the item being bought (prevents wasting currency on redundant purchases)
- **Sharpness and Haste lost on death** — upgrade effects are now re-applied on respawn after potion effects are cleared; previously only armor protection was restored
- **QuickVoid not killing armored players** — void kill damage changed from `health + 1` to `maxHealth × 1000`; armor can absorb up to 80 % of damage, so `health + 1` left heavily-armored players alive
- **Broken placed wool drops vanilla item** — breaking a placed wool block now suppresses the default drop and gives back one unit of the custom team-colored `Wool` shop item instead of a plain named block (e.g. `Red Wool`)
- **Wool block break returned 16 items** — the wool refund was accidentally using the shop stack size (16); now correctly gives back 1 wool per broken block
- **GUI category icons showed item cost and description** — category buttons in the shop GUI now show only the category name and an optional configurable description; the underlying item's price/amount lore is no longer inherited

### Added
- **`Description` field for shop GUI categories** — each category in a GUI YAML file can now define an optional `Description:` key that is shown as the lore on the category button (example values added to `exampleGui.yml` and `exampleGui2.yml`)

---

## [1.0.2-beta] — 2026-06-13

### Added
- **Party system** — group up with friends via `/party` (`/p` alias)
  - `/party invite <player>` sends a clickable `[Accept]` / `[Deny]` chat component (Adventure API, compatible with all supported server versions)
  - Invites expire automatically after 60 seconds
  - Party admin is the only member who can initiate a `/bw join`; all online members enter together
  - `/party leave`, `/party kick`, `/party admin` (transfer), `/party list`
- **`AllowParties` gamerule** — per-arena toggle to permit or block party joins (configurable via `/bw setupGuis`)
- **Party-aware arena selector GUI** — joining through the GUI now enforces party admin/member roles and checks party size against `maxInTeam`

### Fixed
- `ConfigUpdater` NPE on first startup when `CustomItemsNames` section was absent from language files on disk
- `DataManager.save()` NPE in `onDisable()` when startup had failed mid-way (dataManager was null)
- Party members could bypass the party-admin join restriction by clicking an arena in the selector GUI

### Internal
- Lobby location persistence extracted from `NewBedwars.java` into `LobbyData` utility class (`config/data/LobbyData.java`)
- `PartyManager` refactored to use constructor injection (`Plugin`, `Messages`) — no longer depends on `NewBedwars.plugin` static reference
- Added JUnit 5 + Mockito test suite: 54 tests across `PartyTest`, `PartyManagerTest`, `LangMessagesTest`, `LobbyDataTest`, `JoinCommandTest`, `PartyCommandTest`

---

## [1.0.1-beta] — 2026-06-11

### Fixed
- Various crash and stability fixes from the initial beta release

---

## [1.0.0-beta] — 2026-06-10

### Added
- Initial beta release
- Multi-arena support with per-world isolation
- Team system (configurable count, colors, player limits)
- YAML-driven shop and upgrade GUIs
- Configurable game phases with timed actions (generator upgrades, bed destruction, ender dragon, forge disable)
- Resource generators — Iron, Gold, Diamond, Emerald with phase-based leveling
- Boss bar and per-player scoreboard HUD with placeholder support
- Spectator mode with compass teleport
- Arena chat isolation and team chat (`!message`)
- Tab list isolation between arenas and lobby
- Rejoin system with configurable time window
- Traps and heal pool team upgrades
- Bridge Egg, Fireball, and custom Potion shop items
- TNT particle indicator
- Full in-game setup system (no file editing required)
- JSON arena persistence (survives restarts)
- Per-arena gamerules (random teams, team damage, permanent swords, spectators, AllowParties, and more)
- Multi-language support — English and Polish, fully translatable YAML
- MySQL and JSON player data storage backends
