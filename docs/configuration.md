# Configuration

All main settings are in `plugins/NewBedwars/config.yml`. Every setting also has a short comment in the file itself. After a change, restart the server or run `/bw reload` (this stops running games).

When you update NewBedwars, new settings are added to your `config.yml` with their default values; your own values are kept.

Other files are explained elsewhere: game modes and phases (`modes.yml`) in [Game modes and phases](game-modes.md), shop items, menus, upgrade prices and generators in [Shop and upgrades](shop-and-upgrades.md), storage in [Storage](storage.md), network mode in [Network mode](network.md).

## General

| Setting | Default | Meaning |
|---|---|---|
| `ServerName` | `"&6&lExample&f&lServer.com"` | Shown on scoreboards and boss bars (placeholders `/servername/` and `/server_name/`) |
| `DefaultLanguage` | `en` | Language for new players and the console: the code of a language file in the `language` folder (`en`, `pl`, `de`, `es`, `fr`, `ru` or your own, see [Languages](#languages)) |
| `TimeFormat` | `DEFAULT` | How times are shown on scoreboards, tab lists and in placeholders: `DEFAULT` = `5m 0s` / `45s`, `CLOCK` = `05:00` / `00:45` |

## Languages

Every file in `plugins/NewBedwars/language/` is a language. `en`, `pl`, `de`, `es`, `fr` and `ru` ship with the plugin; the German, Spanish, French and Russian texts are AI translations and may contain mistakes, so correct them in the files if you notice any. To add a language, copy `en.yml` to a new name (for example `it.yml`), set `LanguageName` in it (the name shown in `/bw lang`) and translate the texts. The file name is the language code. Texts missing from your file are taken from English.

Players change their own language with `/bw lang`. With `Language.UseClientLocale: true` (default `false`) a player who has not picked a language yet gets the language of their Minecraft client (`de_de` gives `de`) when a file for it exists, otherwise `DefaultLanguage`.

When a new version adds texts, they are added to your language files on start: translated if NewBedwars ships a translation, otherwise in English so you can translate them. Texts you changed are kept.

`scoreboards.yml`, `bossBars.yml` and `tablists.yml` are not language files, but their texts can show a language text with `{lang:Key}` (or `/lang:Key/`): `{lang:ScoreboardLineMap}` shows `ScoreboardLineMap` in the language of the player looking at it (boss bars with a language text are shown per player). The defaults of new installs use this. Servers that already have these files keep their own texts.

## Text formats

Every text you can edit (language files, `scoreboards.yml`, `bossBars.yml`, `tablists.yml`, `animations.yml`, `teams.yml`, shop and menu names and lore, hologram texts, NPC names) accepts the same formats, and you can mix them in one line:

| Format | Example |
|---|---|
| `&` colour codes | `&6&lBedWars` |
| Hex colours | `&#FFAA00`, `&x&F&F&A&A&0&0` or `{#FFAA00}` |
| MiniMessage tags | `<gold><bold>BedWars</bold></gold>`, `<gradient:#FF5555:#5555FF>text</gradient>`, `<rainbow>`, `<hover:show_text:'Hi'>`, `<click:run_command:'/bw lobby'>` |

The [MiniMessage documentation](https://docs.advntr.dev/minimessage/format.html) lists all tags. Colours reset formatting the way they do in the game: `&c` after `&l` ends the bold text.

| Setting | Default | Meaning |
|---|---|---|
| `Text.BareHexColors` | `false` | `true` = a plain `#RRGGBB` is a colour too. Off by default so texts like `#1` stay text |
| `Text.MiniMessageInPlaceholders` | `true` | `false` = PlaceholderAPI results only understand `&` codes and hex colours, not MiniMessage tags |

!!! warning "PlaceholderAPI results are read as MiniMessage"
    With `Text.MiniMessageInPlaceholders: true`, the output of a placeholder is read as MiniMessage, including `<click>` and `<hover>`. Don't put placeholders whose value players control (nicknames, display names set by players) into texts, or set the option to `false`.

Text that a player writes (chat messages, names of renamed items and so on) is never read as a format, except chat messages of players with `newbedwars.chat.color` (see [Chat](#chat)). Player names are shown as they are, so a name can't recolour a message.

### Message channels

A message in the language files can start with a channel tag to show it somewhere else than the chat:

| Start of the text | Shown as |
|---|---|
| (nothing) | Chat message |
| `[actionbar]` | Action bar above the hotbar |
| `[title]` | Title; add `[subtitle]` to also set the line under it, e.g. `[title]&6Go![subtitle]&7Destroy the beds` |
| `[none]` | Nothing; turns the message off |

```yaml
PlayerJoinedServer: "[actionbar]&a+ /player/"
BedDestroyed: "[none]"
```

## Placeholders and colors in messages

All [text formats](#text-formats) work in the language files (`plugins/NewBedwars/language/`) and in PlaceholderAPI results (MiniMessage tags in results can be turned off with `Text.MiniMessageInPlaceholders`).

The names above shop and upgrade NPCs (`ShopNpcName`, `UpgradesNpcName`) are shared by everyone: they use `DefaultLanguage`, and only server-wide PlaceholderAPI placeholders work in them, updated every second.

With PlaceholderAPI installed, chat messages, announcements and menu texts in the language files can use its placeholders. Which player a placeholder such as `%luckperms_prefix%` describes depends on the message:

| Message | Player |
|---|---|
| Arena and team chat | The sender |
| A player joining or leaving the server or an arena | That player |
| Death messages | The victim |
| Other messages about one player (breaking a bed, map votes, parties, admin actions, stats, trap alarm and so on) | That player |
| Everything else, including menus | The player reading it |
| Console messages and texts above NPCs and mobs | Nobody; the placeholder stays as text |

If the player a message is about is not online, or an admin action comes from the console or the web panel, their placeholders are left empty.

To choose the player yourself, put a target in front of the placeholder name. This only works in the language files:

| Target | Player | Works in |
|---|---|---|
| `%viewer:luckperms_prefix%` | The player reading the message | Any message shown to a player |
| `%victim:luckperms_prefix%` | The player who died | Death messages (`PlayerDeath`, `PlayerDeathByVoid`, `PlayerDeathByDragon`) |
| `%killer:luckperms_prefix%` | The killer; empty when no player killed the victim | Death messages |

Elsewhere `%victim:...%` and `%killer:...%` stay as text.

Rank prefixes in chat and death messages:

```yaml
ArenaChatFormat: "&7[&fARENA&7] %luckperms_prefix%/player/ &8» &f/message/"
TeamChatFormat: "&7[&fTEAM&7] %luckperms_prefix%/player/ &8» &f/message/"
PlayerDeath: "%victim:luckperms_prefix%&a/player/ &fhas been killed by %killer:luckperms_prefix%&a/killer/&f!"
```

`/team/` in `ArenaChatFormat` is the sender's coloured team name, empty without a team (in the waiting lobby or as a spectator). `WaitingChatFormat` is used instead of `ArenaChatFormat` while the arena is waiting or counting down; it is empty by default, which means `ArenaChatFormat` is used. It takes the same placeholders.

Placeholders are filled in before names and chat messages are inserted, so a player who types a placeholder in chat only sends that text. Each reader sees chat formatted with the formats of their own language (a player with German selected sees the German `ArenaChatFormat`). Lobby chat is not formatted by NewBedwars unless you turn on `LobbyChat.Enabled` (see [Chat](#chat)); otherwise your chat plugin controls it.

## Arena defaults

Used for **new** arenas. Every arena can change them in setup mode.

| Setting | Default | Meaning |
|---|---|---|
| `DefaultMinPlayers` | `4` | Players needed to start the countdown |
| `DefaultMaxInTeam` | `4` | Players per team |
| `DefaultWaitingTime` | `20` | Seconds of countdown in the waiting lobby |
| `DefaultRespawnTime` | `5` | Seconds a dead player waits before respawning |
| `DefaultTeamShopGui` | `exampleShop` | Shop menu (`GuiId` of a file in `data/guis/`) |
| `DefaultTeamUpgradeGui` | `exampleUpgrade` | Upgrade menu |
| `DefaultGeneratorConfig` | `Squads` | Generator preset (`ConfigurationId` of a file in `generators/`), see [game modes](game-modes.md) |
| `DefaultGamePhase` | `Squads` | ID of a phase list from `GamePhases` in `modes.yml`, see [game phases](game-modes.md#game-phases) |

New installs default to Squads. Existing servers keep their own values (`DefaultGenerators` and `Default` were the defaults before 2.8-beta and are deprecated, but still work), and arenas keep the generator preset and phase list saved in them.

## Default gamerules

`DefaultGamerules` applies to all arenas unless an arena overrides a rule with `/bw gamerule <name> <true|false>` (advanced setup mode).

| Gamerule | Default | Meaning |
|---|---|---|
| `RandomTeams` | `true` | Players are shuffled into teams; `false` fills the teams in join order |
| `AllowParties` | `true` | Parties can join together and are kept in one team |
| `AllowSpectators` | `true` | Players can spectate running games |
| `AllowTeamChat` | `true` | Team chat (messages starting with `!`) |
| `AllowGlobalChat` | `true` | Chat with everyone in the arena |
| `AllowPrivateChat` | `true` | `false` blocks private messages (`/msg`, `/tell`, `/w`, `/r` and the EssentialsX variants) from and to players and spectators of a running game. Admins with `newbedwars.bw.admin` can still send them |
| `AllowTeamDamage` | `false` | Team members can hurt each other |
| `MakeSwordsPermanent` | `false` | Bought swords are kept after death |
| `MakeToolsPermanent` | `true` | Pickaxe, axe and shears are kept after death; `false` = lost on respawn |
| `AllowMultipleGolems` | `false` | A team can have more than one iron golem at a time |
| `SplitPartiesToStart` | `true` | When all players would end up in one team (one big party), split the party so the game can start; `false` keeps waiting for more players |
| `MapVote` | `true` | In a grouped arena, players vote for the next map at the end of the game ([Map voting](#map-voting)) |
| `TeamSelection` | `false` | Players in the waiting lobby get an item and `/bw team` to pick their team; players who don't pick are placed automatically at the start ([Team selector](#team-selector)) |
| `TeamSelectionBalanced` | `true` | A team can only be picked while it is one of the least picked teams (keeps teams even); `false` = any team with a free slot |
| `AllowSpectatingOtherTeams` | `true` | `true` = players waiting to respawn (their bed is still alive) can watch every team with the spectator compass; `false` = only their own team. Eliminated players and `/bw spectate` spectators can always watch everyone |
| `PreventVoidDrops` **(2.9-beta)** | `false` | `true` = items dropped by players in a running game are cancelled (silently) while there is no solid block below them down to the void level |
| `NaturalRegeneration` | `true` | `false` = players don't regain health on their own during a game. With `true`, a [game phase](game-modes.md) can still turn it off later in the game |
| `TeamChatByDefault` | `false` | `true` = normal chat goes to your team only and `!message` to everyone in the arena (the opposite of the default). Players without a team (waiting lobby, spectators) always chat with everyone |
| `TeamSelectionPartyLeader` | `true` | With `AllowParties`: only the party leader picks and the whole party joins that team; `false` = every member picks on their own |

## Gameplay

| Setting | Default | Meaning |
|---|---|---|
| `BasicSword` | `WoodenSword` | Starting sword (an item ID from `data/items.yml`) |
| `FullArmor` | `false` | Give every player a full set of team-coloured armor at the start |
| `RejoinTimeLimitEnabled` | `true` | Players who disconnect can come back with `/bw rejoin` |
| `RejoinTime` | `5` | Minutes a player has to rejoin |
| `BedLeaveConfirmEnabled` | `true` | Leaving with the bed item asks for a confirmation: click once to start a countdown, again to cancel |
| `BedLeaveConfirmDelay` | `3` | Seconds of that countdown |
| `StartCountdown.Title`, `.Chat`, `.Sound` | `Enabled: true`, `LastSeconds: 0` | The big title, the chat message and the sound during the countdown before the game starts. `Enabled: false` turns one off; `LastSeconds: 3` shows it only during the last 3 seconds (`0` = every second) |
| `AfterGameWatchTime` | `30` | Seconds players can look around after the game before the arena resets |
| `TntParticlesEnabled` | `true` | Red particles above players carrying TNT |
| `IronGolemLifetime` | `120` | Seconds a bought iron golem stays alive |

## Chat and tab list

| Setting | Default | Meaning |
|---|---|---|
| `ArenaChatEnabled` | `true` | `false` = players in arenas can't chat at all. The gamerules `AllowTeamChat` and `AllowGlobalChat` also apply. Start a message with `!` to send it to your team only |
| `ArenaCommands` **(2.9-beta)** | `Mode: OFF`, `Commands: []` | Command restriction for players in arenas (waiting, starting, playing, ending; players and spectators, not in setup mode). `Mode`: `OFF`, `BLACKLIST` (listed commands blocked) or `WHITELIST` (everything not listed blocked). `Commands` are names without `/`, e.g. `[spawn, home, tpa]`; aliases and `plugin:command` forms of a listed command match too. NewBedwars' own commands, `newbedwars.bw.admin` and `newbedwars.commands.bypass` are never blocked. `plugin:command` is resolved with its full label, so `otherplugin:party` is not treated as a NewBedwars command. Commands registered by NewBedwars addons under `/bw` are always allowed; commands of other plugins (e.g. `/nbwpanel`) are blocked in `WHITELIST` mode unless listed. Not covered: `/execute run ...` and commands run by other plugins' own listeners or the console. Vanilla aliases are separate commands: listing `msg` does not block `/tell` or `/w`, so list each of them (`[msg, tell, w]`). Message: `CommandBlockedInArena` |
| `LobbyJoinMessages` | `true` | `false` = no "<player> joined/left the game" message for players outside arenas (the vanilla one is always hidden). The texts are `PlayerJoinedServer` / `PlayerLeftServer` in the language files; `/player/`, `{player}` and PlaceholderAPI placeholders work in them |
| `TablistIsolationEnabled` | `true` | Every arena has its own tab list: players in an arena only see that arena's players, and lobby players don't see arena players |

### Blocked commands and private messages

`ArenaCommands` and the gamerule `AllowPrivateChat` are two separate checks. A command is blocked when either of them blocks it, and the player gets one message.

| | `AllowPrivateChat: false` (gamerule) | `ArenaCommands` (`config.yml`) |
|---|---|---|
| Set for | each arena (`DefaultGamerules` for new arenas) | all arenas |
| Commands | private messages only: `/msg`, `/tell`, `/w`, `/whisper`, `/m`, `/t`, `/pm`, `/r`, `/reply` and the EssentialsX variants (built in, nothing to list) | the commands you list (`BLACKLIST`) or all but those (`WHITELIST`) |
| When | while the game is running | while the arena is waiting, counting down, running or ending |
| Who | both ways: players and spectators of the game can't send private messages, and nobody can send one to them | players and spectators in the arena typing the command |
| Exempt | `newbedwars.bw.admin` | `newbedwars.bw.admin`, `newbedwars.commands.bypass`, NewBedwars' own commands |
| Message | `PrivateChatDisabled` | `CommandBlockedInArena` |

To stop private messages during games, use `AllowPrivateChat: false`: it also covers messages from the lobby and needs no alias list. Use `ArenaCommands` for other commands such as `/spawn`, `/home` or `/tpa`.

### Chat

The look of chat is set by texts in the language files (a hover or click can be added with MiniMessage, e.g. `<hover:show_text:'<gray>Ping: %player_ping%'>/player/</hover>`):

| Text | Used for |
|---|---|
| `ArenaChatFormat` | Chat with everyone in the arena |
| `TeamChatFormat` | Team chat |
| `WaitingChatFormat` | Instead of `ArenaChatFormat` while the arena is waiting or counting down; empty = `ArenaChatFormat` |
| `SpectatorChatFormat` | Chat of spectators and eliminated players during a running game; empty = `ArenaChatFormat` |
| `LobbyChatFormat` | Chat outside arenas, only when `LobbyChat.Enabled` is `true` |

| Setting | Default | Meaning |
|---|---|---|
| `LobbyChat.Enabled` | `false` | `false` = chat outside arenas is left to your chat plugin, as before. `true` = NewBedwars formats it with `LobbyChatFormat` |
| `Chat.AllowedTags` | `color`, `gradient`, `rainbow`, `decorations`, `reset` | MiniMessage tags players with `newbedwars.chat.color` may write in chat. More names: `transition`, `bold`, `italic`, `underlined`, `strikethrough`, `obfuscated`. Click, hover and similar tags are never allowed for players |

Players with `newbedwars.chat.color` can use `&` colour codes, `&#RRGGBB` and the tags of `Chat.AllowedTags` in arena, team and lobby chat. Without the permission a message is plain text and nothing is stripped from it.

### Custom tab list

The tab list (header, footer and how player names look) is customised per arena with the layouts in `tablists.yml`.

| Setting | Default | Meaning |
|---|---|---|
| `Tablist.Enabled` | `true` | `false` = the plugin never touches the tab list header, footer or player names (vanilla look). Independent of `TablistIsolationEnabled` |
| `DefaultTablist` | `Default` | Layout used by arenas that have none of their own |

`tablists.yml` has a `Lobby` section for players outside arenas (**off** by default, `Enabled: false`, like the `MainLobby` boss bar) and a `Layouts` section. A layout has up to three parts: `Waiting` (lobby and countdown), `Playing` and `Spectator` (the spectator's own entry). Each part can set `Header` and `Footer` (lists of lines) and `PlayerFormat`; keys that are missing fall back to the other parts (`Spectator` to `Playing`, `Playing` and `Waiting` to each other). The shipped `Default` layout shows team-coloured names: `{teamColor}{player}` while waiting and `{teamColor}[{teamShort}] {player}` during the game. With the [team selector](#team-selector) on, `{teamColor}`, `{teamName}` and `{teamShort}` show the picked team while the arena is waiting or counting down (empty without a pick); the `%newbedwars_team_...%` placeholders keep showing only the team a player is in.

Any [text format](#text-formats) works. Placeholders: `{player}`, `{teamColor}`, `{teamName}`, `{teamShort}`, `{arena}`, `{players}`, `{maxPlayers}`, `{minPlayers}`, `{phase}`, `{phaseTime}`, `{gameTime}`, `{kills}`, `{finalKills}`, `{bedsBroken}`, `{server}`, `{online}`, `{ping}`, `{health}` and `{teamPlayers}`. PlaceholderAPI placeholders (`%...%`) work too when PlaceholderAPI is installed.

**Animated header and footer.** Use `{anim:Name}` (see [Animations](#animations)) in a line, or give `Header` or `Footer` a list of frames and the ticks between them:

```yaml
Header:
  Interval: 20
  Frames:
    - ["&6BedWars"]
    - ["&eBedWars"]
```

**Name tags.** Each part of a layout (`Waiting`, `Playing`, `Spectator`) can have a `Nametag` section, which gives players a prefix and suffix above their head and in the tab list and colours their name in the team colour:

| Key | Meaning |
|---|---|
| `Enabled` | `true` = use the nametag |
| `Prefix`, `Suffix` | Text before and after the name. The default prefix is `{teamColor}[{teamShort}] ` during the game and while waiting |
| `Visibility` | `ALWAYS`, `TEAM` (only teammates see the tag) or `NEVER`. Spectators' tags are always hidden |

The colour of the name itself can only be one of the 16 named colours (a limit of the game); the prefix and suffix can use any colour.

**Sorting.** `Sort` is a list of rules; the first rule decides, the next ones break ties, and a leading `-` reverses a rule: `own_team` (your own team first), `team`, `alive`, `kills`, `final_kills`, `name`, or any `%placeholder%` (numbers are sorted as numbers). The default is `[team, name]`. For example `[-alive, -final_kills, name]` puts living players first and the best finishers on top.

**Health.** `BelowName` (top level of `tablists.yml`, `Enabled: false` by default) shows a text under every player's name, `Format` defaults to `<red>{health}❤`. `Title` (empty by default) is an optional second part after it; the game puts a space between the two, so `Format: "<red>{health}"` with `Title: "<red>❤"` shows `20 ❤`. The title is the same under every name, so use `{health}` only in `Format`. `TabHealth` is `NONE` (default), `HEARTS` or `INTEGER` and shows the health next to the names in the tab list.

**Lobby.** Besides `Header`, `Footer` and `PlayerFormat`, the `Lobby` section has `Nametags` (`false` by default; nametags with `Nametag.Prefix`, `Nametag.Suffix` and `Nametag.Visibility` for lobby players), `Sort` (tab list order for lobby players) and `Scoreboard` (the id of a scoreboard from `scoreboards.yml` shown to players outside arenas; empty = none). In the lobby scoreboard the arena placeholders are empty and the `/teams/` line is left out. Lobby name tags cost more with every player in the lobby, so turn them on only for lobbies of up to about 30 to 40 players.

An arena uses, in this order: the layout set with `/bw setTablist <layout>`, the `Tablist` key of the mode applied with `/bw setMode`, then `DefaultTablist`. An unknown layout name falls back to `Default` with a console warning. The tab list refreshes every second and when players join or leave.

## Scoreboards and boss bars

`bossBars.yml` has one boss bar per situation. Each one cycles through its `Texts`, `Colors`, `Styles` and `Effects` every `Time` seconds and can be turned off with `Enabled: false`.

| Boss bar | Shown to | Default |
|---|---|---|
| `WaitingBeforeStart` | Players in the waiting lobby of an arena | On |
| `GameInProgress` | Players and spectators of a running game | On |
| `GameEnding` | Everyone in the arena when the game ends | On |
| `MainLobby` | Players in the server lobby (not in an arena). `/players/` and `/max_players/` count all enabled arenas | **Off** (`Enabled: false`) |

With PlaceholderAPI installed, boss bar texts can use its placeholders (`%...%`), filled in for each player. Texts accept every [text format](#text-formats).

`Progress` decides how full a boss bar is:

| `Progress` | The bar shows |
|---|---|
| `FIXED` (default) | The value of `Value` (0.0 to 1.0, default 1.0) |
| `PHASE` | Time left of the current game phase |
| `COUNTDOWN` | The countdown before the start (full outside the countdown) |
| `WAITING` | Players compared to the minimum players needed |

`PHASE`, `COUNTDOWN` and `WAITING` need an arena; the lobby boss bar stays at `Value`.

### Scoreboard placeholders

`scoreboards.yml` has three scoreboards: `WaitingScoreboard` (waiting lobby and countdown), `InGameScoreboard` and `EndingScoreboard`. Each has `Enabled`, `Title`, `TitleEffect` (`NONE`, `RAINBOW`, `GOING_CHANGING`, `PULSING` or `RAINBOW_PULSING`), `HideNumbers` and a list of `Lines`. Placeholders are written between slashes (`/players/`); the curly form (`{players}`) works too, in scoreboards, boss bars, tab lists, join NPC holograms and messages, and capitals and underscores in the name don't matter (`{max_players}` = `/maxplayers/`):

| Placeholder | Meaning |
|---|---|
| `/datetime/`, `/date/` | Current date and time, or only the date |
| `/map/` | Arena name |
| `/players/`, `/maxplayers/`, `/minplayers/` | Player count, maximum and minimum of the arena |
| `/status/` | Arena status |
| `/servername/` | Server name from `config.yml` |
| `/server/` | Network mode: this server's id in the proxy (`Network.ServerId`); a line with it is left out on a single server |
| `/phase/`, `/phaseTime/` | Next game phase (also `/nextPhase/`) and the time until it. `/currentPhase/` is the phase running now |
| `/gameTime/` | Time since the game started |
| `/player/` | Name of the player looking at the scoreboard |
| `/teams/` | Repeats the line once per team, together with `/bed/` (bed status icon) and `/yourteam/` (marks the viewer's own team) |
| `/player.stats.kills/`, `/player.stats.final_kills/`, `/player.stats.beds_broken/` | The player's kills, final kills and beds broken in this game |

The sidebar shows at most 15 lines; with many teams, blank lines are dropped first. Placeholders of addons (`registerPlaceholder`) work here too; PlaceholderAPI placeholders (`%...%`) and `&#RRGGBB` colours work in the lines and in the title. `TitleEffect: RAINBOW` (the default) recolours the title, so use `TitleEffect: NONE` to keep your own title colours.

| Scoreboard option | Default | Meaning |
|---|---|---|
| `HideNumbers` | `true` | Hides the red score numbers on the right of the sidebar. `false` shows them like before 2.9-beta |

Special line features:

- `{right}` splits a line: the text before it stays on the left and the text after it is shown on the right edge, where the number would be. Example: `'&7Kills{right}&e/player.stats.kills/'`.
- A line starting with `?` is left out while one of its placeholders is empty. Example: `'?&7Party: /party_leader/'`. A PlaceholderAPI placeholder that PlaceholderAPI doesn't know counts as empty too, so the line doesn't show the raw `%...%` text.
- `{anim:Name}` shows the current frame of an animation from `animations.yml` (see [Animations](#animations)), in the title and in lines.

Lines can be any length. Which scoreboards an arena shows can be set per mode with `Scoreboards` (`Waiting`, `InGame`, `Ending`) in `modes.yml`, see [Game modes](game-modes.md).

The team lines (`/teams/`) are built from these texts in the language files, so you can change the symbols and layout:

| Key | Default | Meaning |
|---|---|---|
| `ScoreboardTeamFormat` | `/color//initial/ &f/name/` | The start of a team line: team colour, first letter and name |
| `ScoreboardBedAlive` | `&a✔` | The team's bed still stands |
| `ScoreboardBedGone` | `&e/count/` | The bed is gone; `/count/` = players left |
| `ScoreboardTeamOut` | `&c✗` | The team is out |
| `ScoreboardYouFormat` | `&7/you/` | Marks your own team; `/you/` is the `ScoreboardYou` text |

### Boss bar placeholders

Boss bar texts can use `/server_name/`, `/arena_name/`, `/players/`, `/max_players/` and `/phase/`; all the placeholders in [the placeholder list](placeholders.md#built-in-text-placeholders) work too. In `MainLobby` (no arena) the arena name and phase are empty and the player counts cover all enabled arenas.

## Animations

`animations.yml` defines animated texts. Write `{anim:Name}` in a scoreboard title or line, or a tab list header, footer or player format and it is replaced by the current frame. All players see the same frame.

```yaml
Animations:
  Shine:
    Interval: 4
    Frames:
      - "<gold><bold>BedWars"
      - "<yellow><bold>BedWars"
      - "<white><bold>BedWars"
```

| Key | Meaning |
|---|---|
| `Interval` | Server ticks between two frames (20 ticks = 1 second) |
| `Frames` | The frames in order. They can use any [text format](#text-formats) and placeholders |

Scoreboards and tab lists refresh as often as their fastest animation (at least every 2 ticks). Two animations ship as examples: `Shine` and `Wave`.

## Team names and colors

`teams.yml` has one entry per wool colour: `WHITE`, `LIGHT_GRAY`, `GRAY`, `BLACK`, `RED`, `ORANGE`, `YELLOW`, `LIME`, `GREEN`, `CYAN`, `LIGHT_BLUE`, `BLUE`, `PURPLE`, `PINK`. These are the colours you type in `/bw createTeam <name> <COLOR>`, so a team made with `BLUE` uses the `BLUE:` entry. The entry is used everywhere the team is shown: scoreboard, tab list, name tags, chat, boss bars, NPC names and menus. Blocks, wool, armour and beds keep the normal dye colour.

An empty value means the standard look of the team: its normal text colour and the name from the language files (`TeamName-<COLOR>`). The shipped file leaves everything empty. Teams with the same wool share one entry, so `RED:` also styles a dark red team and `BLUE:` also a dark blue team (each keeps its own standard colour where a value is empty). Other keys (such as `DARK_BLUE` or `GOLD`) are skipped with a warning in the console.

| Key | Meaning |
|---|---|
| `Name` | The global name of the colour, shown by `{teamGlobalName}` / `%newbedwars_team_global_name%`. `{lang:TeamName-<COLOR>}` is translated for every player; empty = the name from the language files |
| `Short` | The short tag (`{teamShort}`); empty = the first letter of the team's name |
| `Color` | The text colour: a name such as `red` or `dark_blue`, or `#RRGGBB`; empty = the standard colour |
| `Gradient` | Optional gradient for the team's name, e.g. `"<gradient:#1E3A8A:#3B82F6>"`; empty = a solid `Color` |
| `NameColor` | One of the 16 named colours, used where the game allows only those (glowing outline, the name above the head); empty = the standard colour |
| `Trim` **(2.9-beta)** | Optional armour trim for the team's armour during games (not in the waiting lobby). `Pattern` (`silence`, `coast`, `eye`, ... or `namespace:key`) and `Material` (`gold`, `diamond`, `amethyst`, ...) must both be set; both empty = no trim. One empty or an unknown value = no trim and a console warning. Applies to every piece the team gets: start, respawn, rejoin and bought armour |

```yaml
Teams:
  BLUE:
    Name: "Ocean"
    Color: "#1E3A8A"
    Gradient: "<gradient:#1E3A8A:#3B82F6>"
    NameColor: blue
    Trim:
      Pattern: coast
      Material: gold
```

The name a team shows in the game is still its display name (`/bw setTeamDisplayName`) or the name given in `/bw createTeam`; `Name` is used by `{teamGlobalName}`. Team placeholders: [placeholders](placeholders.md).

## Permissions

There are no permission settings in `config.yml`. Every player permission (join, lobby, rejoin, spectate, language, help, stats, profile, leaderboard, party) defaults to `true`, so without a permissions plugin everyone can use these commands. To take one away from some players or groups, deny it with a permissions plugin (LuckPerms or similar). Ops always bypass these checks.

> **Removed in 2.8-beta:** `RequireJoinPermission` and `RequireLobbyPermission`. The join and lobby permissions are now always checked, like all other player permissions. Old `config.yml` files may still contain both keys; they are ignored.

All permissions: [Commands and permissions](commands.md#permissions).

## Game modes and phases

Game modes (Solo, Doubles, Squads, Rush, Duels and your own) and the game phases live in their own file, `modes.yml`, and are described in [Game modes and phases](game-modes.md). Only `DefaultGeneratorConfig` and `DefaultGamePhase` (see [Arena defaults](#arena-defaults)) and the Ender Dragon settings stay in `config.yml`; the dragons are explained on the [same page](game-modes.md#ender-dragons).

## Map voting

Arenas can be put into groups (`/bw group`). When a game in a grouped arena ends, everyone still there gets a vote item and votes for the next map among the group's other free arenas during `AfterGameWatchTime`. When the time is up, everyone joins the map with the most votes (a tie or no votes picks randomly). If no arena of the group is free, everyone goes to the lobby as usual. Turn it off per arena with the `MapVote` gamerule.

| Setting | Default | Meaning |
|---|---|---|
| `MapVote.Item.Slot` | `1` | Hotbar slot of the vote item. Slots 0, 4 and 8 hold spectator items, so they fall back to 2 |
| `MapVote.Item.Material` | `PAPER` | Material of the vote item |

## Team selector

With the gamerule `TeamSelection` (off by default) players in the waiting lobby get a team selector item (slot 0 by default, see the settings below) and can use `/bw team`. The menu shows one wool per team with the players who picked it, the players out of the maximum and the status; a "Random team" item clears the pick. After picking, the item turns into the wool of the team. Players who don't pick are placed automatically at the start of the game, as before (`RandomTeams`, parties).

Turn it on in advanced setup with `/bw gamerule TeamSelection true`. Two more gamerules fine-tune it:

| Gamerule | Default | Meaning |
|---|---|---|
| `TeamSelection` | `false` | Players pick their team in the waiting lobby |
| `TeamSelectionBalanced` | `true` | A team can only be picked while it is one of the least picked teams, so the teams stay even; `false` = any team with a free slot |
| `TeamSelectionPartyLeader` | `true` | Needs `AllowParties`. Only the party leader picks and the whole party (members in the arena) goes to that team; `false` = every member picks on their own and picked members are split from their party |

If the picks would leave fewer than two teams with players (for example everyone picked the same team with `TeamSelectionBalanced` off), the game keeps waiting, or the countdown is cancelled, until someone switches. Players without the permission `newbedwars.teamselect` get no selector and are always placed automatically.

| Setting | Default | Meaning |
|---|---|---|
| `TeamSelector.Item.Slot` | `0` | Hotbar slot of the selector item (0-7; slot 8 is the leave item) |
| `TeamSelector.Item.Material` | `WHITE_WOOL` | Material of the selector item. After picking, it turns into the wool of the picked team |

## Maps and backups

The map of every arena is kept as a clean template in `data/maps/<arena>/template`. After each game the arena world is replaced by a fresh copy of it, so a crash or an accidental save can never damage the map. Edit the map in setup mode, then `/bw save`.

| Setting | Default | Meaning |
|---|---|---|
| `Rollback.UseLegacySystem` | `false` | `true` = use the old system (reload the world from the server folder, no templates) |
| `Rollback.AsyncCopy` | `true` | Copy the template on a separate thread (recommended for big maps) |
| `Rollback.RestoreOnShutdown` | `false` | Also restore maps when the server stops (slower stop). When `false`, a map that was in use is restored on the next start |
| `Rollback.UnloadRetryTicks` | `10` | Ticks between attempts when an arena world can't be unloaded yet |
| `Rollback.TemplateExcludes` | `session.lock`, `uid.dat`, `playerdata`, `stats`, `advancements` | Files and folders not copied into the template |
| `Backups.Keep` | `5` | How many automatic backups of the arena file and map are kept per arena |

Before a version update rewrites `config.yml`, a copy of the old one is kept once per version in `data/backups/config/<version>/config.yml`. These copies contain the MySQL password and the network secret as they were. If you change either of them (for example after a leak), delete the old folders in `data/backups/config/` too.

## Automatic arena setup

Settings for `/bw startAutomaticSetup` ([Arena setup](arena-setup.md#automatic-setup)).

| Setting | Default | Meaning |
|---|---|---|
| `AutomaticSetup.DefaultRadius` | `150` | Scan radius in blocks when none is given |
| `AutomaticSetup.MaxRadius` | `400` | Largest radius allowed |
| `AutomaticSetup.GeneratorSearchRadius` | `20` | How many blocks around a bed an iron or gold block counts as that team's generator |
| `AutomaticSetup.BasePadding` | `8` | Blocks added around a team's points on the sides for its base area |
| `AutomaticSetup.BaseBelow` | `5` | Blocks added below |
| `AutomaticSetup.BaseAbove` | `15` | Blocks added above |

## Join NPCs

Lobby NPCs that join a game when clicked. Make one with Citizens (`/npc create`, `/npc select`) and attach it with `/bw npc set <GROUP|ARENA|SELECTOR> [target]`, or without Citizens with `/bw npc create <entityType> <action> [target]`.

| Setting | Default | Meaning |
|---|---|---|
| `JoinNpc.UpdateSeconds` | `2` | How often the holograms above the NPCs update |
| `JoinNpc.LeftClick` | `false` | Also react to a left click (right click always works) |
| `JoinNpc.Hologram.Offset` | `0.0` | Move the hologram up (positive) or down (negative), e.g. `-0.3` when the NPC name is hidden |
| `JoinNpc.Hologram.GROUP` / `ARENA` / `SELECTOR` | 3 lines each | Hologram lines per action (empty list = no hologram) |

Hologram placeholders: `/group/`, `/arena/`, `/playing/`, `/waiting/`, `/arenas_free/`, `/players/`, `/max/`, `/status/`.

## Storage

Where player data (language, quick buy) and stats are kept. Details and when to use MySQL: [Storage](storage.md).

| Setting | Default | Meaning |
|---|---|---|
| `Storage.Type` | `JSON` | `JSON` = files in `data/` (one server). `MYSQL` = the database below; use it on every server of a network so stats are shared. On the first start with an empty database, the JSON data of this server is imported |
| `MySQL.Host` / `Port` / `Database` / `User` / `Password` | `localhost` / `3306` / `newbedwars` / `root` / empty | Connection, also used by `Network.MySQL`. Uses the database driver that ships with the server |
| `MySQL.SslMode` | `PREFERRED` | `DISABLED`, `PREFERRED` (encrypt when the server supports it), `REQUIRED`, `VERIFY_CA` or `VERIFY_IDENTITY` |
| `MySQL.AllowPublicKeyRetrieval` | `false` | Only for MySQL 8 accounts with `caching_sha2_password` on a connection without SSL. Less secure |

## Leaderboards

| Setting | Default | Meaning |
|---|---|---|
| `Leaderboards.RefreshSeconds` | `60` | How often the [leaderboard placeholders](placeholders.md#leaderboards) are refreshed, in seconds (at least 5) |

## Updates

NewBedwars looks for new versions on Modrinth (GitHub as a fallback). Nothing about your server is sent.

| Setting | Default | Meaning |
|---|---|---|
| `Updates.Check` | `true` | `false` = never contact Modrinth or GitHub (also disables `/bw update`) |
| `Updates.Notify` | `true` | Tell the console and admins (`newbedwars.update.notify`, one chat line on join) about a new version |
| `Updates.AutoDownload` | `false` | Download new versions (checksum verified) into `plugins/update/`; installed on the next restart |
| `Updates.Channel` | `RELEASE` | Versions to offer: `RELEASE`, `BETA` (releases and betas) or `ALPHA` (everything). Servers installed before 3.0.0 keep `BETA` until you change it |
| `Updates.CheckIntervalHours` | `12` | Hours between checks |

## Network mode

Only used with a Velocity proxy and the `NewBedwars-Proxy` plugin. The full guide is [Network mode](network.md).

| Setting | Default | Meaning |
|---|---|---|
| `Network.Mode` | `NONE` | `NONE` = single server (nothing below is used). `GAME` = this server hosts arenas. `LOBBY` = no arenas here; joins send players to game servers |
| `Network.ServerId` | empty | The name of this server in `velocity.toml` (`[servers]`) |
| `Network.LobbyServer` | empty | `GAME`: lobby server to send players to. Empty = the proxy picks the least full lobby |
| `Network.LocalLobby` | `false` | `GAME`: `false` = players waiting to be put into an arena wait invisibly at the world spawn. `true` = they are teleported to this server's `/bw setLobby` location |
| `Network.LobbyJoinMessages` | `true` | `LOBBY`: show "<player> joined/left the game" in the lobby |
| `Network.RestartAfterGames` | `0` | `GAME`: restart the server after this many games, as soon as every arena is empty (`0` = never). Your start script must start it again |
| `Network.TicketTimeoutSeconds` | `10` | `GAME`: how long a player from the proxy waits for their arena before going back |
| `Network.StatePublishSeconds` | `5` | `GAME`: how often the arena list is sent to the proxy while players are online |
| `Network.MySQL.Enabled` | `false` | `GAME`: shared status table so the proxy sees game servers with no players online. Uses the `MySQL` connection |
| `Network.MySQL.HeartbeatSeconds` | `5` | How often that table is updated |
