<p align="center">
  <picture><img src="https://raw.githubusercontent.com/blockstormhu/.github/main/profile/assets/hero.svg" width="100%" alt="BlockStorm"></picture>
</p>

<h1 align="center">PhantomWorlds</h1>

<p align="center">
  Create, load, copy, back up and teleport between worlds on Bukkit-based servers.
</p>

<p align="center">
  <a href="https://openjdk.org/"><img src="https://raw.githubusercontent.com/blockstormhu/.github/main/profile/assets/badges/java.svg" height="24" alt="Java"></a>
  <a href="https://papermc.io/software/paper"><img src="https://raw.githubusercontent.com/blockstormhu/.github/main/profile/assets/badges/paper.svg" height="24" alt="Paper"></a>
</p>

PhantomWorlds is a world manager plugin for server administrators. Everything runs through one command, `/pw`. Worlds
made or imported with PhantomWorlds are loaded again on every start, together with their per-world settings.

> BlockStorm's fork of [TheNewEconomy/PhantomWorlds](https://github.com/TheNewEconomy/PhantomWorlds).

## Features

| Feature | What it does |
| --- | --- |
| Worlds | Create with environment, type, seed, generator, structures, mobs, PvP and difficulty options |
| Managing | Load, unload, import, copy and delete; deleted worlds are zipped first by default |
| Backups | Manual and scheduled zip backups per world |
| Spawns | Custom spawn points, a default world for new players and respawn handling |
| Per-world rules | Game mode, potion effects and access whitelist |
| Portals | Redirect nether and end portals, or transfer players to another server |
| PlaceholderAPI | Placeholders for the player's world name, time and environment |

## What this fork changes

This fork modifies the original project (first on 2026-11-19, last on 2026-12-23). The changes are on `master` and in the
[releases](https://github.com/blockstormhu/mc-phantomworlds-fork/releases); the [changelog](changelog.md) lists every one:

- **Plugin code:** creating worlds and loading managed worlds at startup work on 1.8 servers
  ([PR #2](https://github.com/blockstormhu/mc-phantomworlds-fork/pull/2)).
- **Bug fixes since `v2.2.0-bs.2`:** deleting and copying worlds without losing data, world names that stay inside the
  server folder, a broken `data.yml` that is never overwritten, the world whitelist at portals, and more.
- **Tests:** unit tests, and a check of every Bukkit call against the 1.8.8 API.
- **Build:** CI builds every commit, a release workflow, Dependabot, and a dependency fix so the project builds again
  ([PR #1](https://github.com/blockstormhu/mc-phantomworlds-fork/pull/1)).

[The full difference from upstream](https://github.com/TheNewEconomy/PhantomWorlds/compare/master...blockstormhu:mc-phantomworlds-fork:master).

## Requirements

| What | Notes |
| --- | --- |
| Server | Spigot, Paper and their forks |
| Java | 8 or newer (the Folia classes need Java 17) |
| PlaceholderAPI | Optional |

## Documentation

| Page | What is in it |
| --- | --- |
| [Wiki](https://github.com/blockstormhu/mc-phantomworlds-fork/wiki) | Start page |
| [Installation](https://github.com/blockstormhu/mc-phantomworlds-fork/wiki/Installation) | Requirements, downloads and building |
| [Commands and Permissions](https://github.com/blockstormhu/mc-phantomworlds-fork/wiki/Commands-and-Permissions) | Every `/pw` command |
| [Configuration](https://github.com/blockstormhu/mc-phantomworlds-fork/wiki/Configuration) | `settings.yml` and `data.yml` |
| [Placeholders](https://github.com/blockstormhu/mc-phantomworlds-fork/wiki/Placeholders) | PlaceholderAPI placeholders |
| [Original README](https://github.com/blockstormhu/mc-phantomworlds-fork/wiki/Original-README) | Upstream's README, unchanged |
| [Releases](https://github.com/blockstormhu/mc-phantomworlds-fork/releases) | Built jars of this fork |
| [AGENTS.md](AGENTS.md) | Branch, build and rules for working on the fork |

## License

GNU AGPL v3.0 or later, see [LICENSE](LICENSE.md).

<sub>Created by lokka30 and creatorfromhell ([TheNewEconomy](https://github.com/TheNewEconomy)) and contributors.
Maintained in this fork by BlockStorm.</sub>
