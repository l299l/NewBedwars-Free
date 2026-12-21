# NewBedwars

NewBedwars is a free Bedwars plugin for **Paper 1.21.4 to 26.x** (Paper or a Paper fork such as Purpur; Spigot is not supported). Arenas are built and configured in-game, the shop, scoreboards and boss bars are YAML files, and the same plugin runs on a single server or behind a Velocity proxy. PlaceholderAPI, WorldEdit and Citizens are supported but never required.

[:material-download: Download on Modrinth](https://modrinth.com/plugin/new-bedwars){ .md-button .md-button--primary }
[:material-rocket-launch: Get started](installation.md){ .md-button }
[:fontawesome-brands-github: Source on GitHub](https://github.com/l299l/NewBedwars-Free){ .md-button }

!!! note "Stable release"
    NewBedwars 3.0.0 is the first stable release. Please report problems on the [issue tracker](https://github.com/l299l/NewBedwars-Free/issues).

## Where to start

<div class="grid cards" markdown>

-   :material-download-box:{ .lg .middle } **Installation**

    ---

    Requirements, first start, the plugin's files, updating and [upgrading from a beta](upgrading.md).

    [:octicons-arrow-right-24: Install](installation.md)

-   :material-bed:{ .lg .middle } **Arena setup**

    ---

    Build your first arena by hand or let the automatic setup find beds, generators and signs.

    [:octicons-arrow-right-24: Set up an arena](arena-setup.md)

-   :material-store:{ .lg .middle } **Shop and upgrades**

    ---

    Shop items, shop and upgrade menus, upgrade prices and generators.

    [:octicons-arrow-right-24: Edit the shop](shop-and-upgrades.md)

-   :material-cog:{ .lg .middle } **Configuration**

    ---

    Every setting in `config.yml`, with its default and what it does.

    [:octicons-arrow-right-24: Configure](configuration.md)

-   :material-console:{ .lg .middle } **Commands and permissions**

    ---

    Everything players and admins can type, and who may use it.

    [:octicons-arrow-right-24: Commands](commands.md)

-   :material-monitor-dashboard:{ .lg .middle } **Web panel**

    ---

    The optional browser admin panel: live arenas, stats and a visual shop editor.

    [:octicons-arrow-right-24: Web panel](panel.md)

</div>

## Features

<div class="grid cards" markdown>

-   :material-sword-cross:{ .lg .middle } **Gameplay**

    ---

    Several arenas at once, each in its own world. Teams, generators, upgrades, traps and custom items such as golems, silverfish and bridge eggs. Rejoin, spectators, quick void and build protection.

-   :material-hammer-wrench:{ .lg .middle } **Setup**

    ---

    In-game setup with a checklist, or an automatic setup. Build from a schematic, copy arenas, and back up, restore, export and import them. Every game starts from a clean copy of the map.

-   :material-account-group:{ .lg .middle } **Players**

    ---

    Parties with clickable invites, arena groups with map voting, per-arena and team chat, isolated tab lists, stats with win streaks and playtime, and leaderboards. English, Polish, German, Spanish, French and Russian, plus your own languages (2.9-beta).

-   :material-palette:{ .lg .middle } **Customization**

    ---

    YAML shop, upgrade menus, scoreboards and boss bars with placeholders. MiniMessage, hex colors and gradients in every text, name tags, tab list sorting, animations and team names, colors and armor trims (2.9-beta). Game phases, dragons, generator speeds and upgrade prices are all configurable.

-   :material-server-network:{ .lg .middle } **Networks**

    ---

    JSON or MySQL/MariaDB storage, and a Velocity network mode with lobby and game servers. See [Storage](storage.md) and [Network mode](network.md).

-   :material-puzzle:{ .lg .middle } **Extensible**

    ---

    An [addon API](api/index.md) with events and registries, update notifications, and the optional [web panel](panel.md).

</div>

## Help and support

- Bugs: [GitHub issues](https://github.com/l299l/NewBedwars-Free/issues)
- Ideas and feature requests: [GitHub discussions](https://github.com/l299l/NewBedwars-Free/discussions)
- Planned and finished features: [roadmap](https://github.com/l299l/NewBedwars-Free/issues/7)
- Changes in every version: [changelog](https://github.com/l299l/NewBedwars-Free/blob/master/CHANGELOG.md)
- Supported versions: [support policy](installation.md#support-policy)
- License: GPLv3
