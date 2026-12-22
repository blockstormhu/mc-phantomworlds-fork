<div align="center">

# 🌍 PhantomWorlds

**Create, load, copy, back up and teleport between worlds on Bukkit-based Minecraft servers.**

![Spigot / Paper](https://img.shields.io/badge/server-Spigot%20%7C%20Paper-f59e0b)
![Java 8+](https://img.shields.io/badge/Java-8%2B-orange?logo=openjdk&logoColor=white)
![PlaceholderAPI](https://img.shields.io/badge/PlaceholderAPI-optional-0891b2)
[![License: AGPL-3.0-or-later](https://img.shields.io/badge/license-AGPL--3.0--or--later-blue)](LICENSE.md)

> BlockStorm's fork of [TheNewEconomy/PhantomWorlds](https://github.com/TheNewEconomy/PhantomWorlds).

</div>

---

PhantomWorlds is a world manager plugin for server administrators. Everything runs through one command, `/pw`:
create a world with its generator options, load and unload it, copy or delete it, back it up, and send players to
it. Worlds made or imported with PhantomWorlds are loaded again on every start, together with their per-world
settings.

## ✨ At a glance

- 🌱 Create worlds with environment, type, seed, generator, structures, mobs, PvP and difficulty options
- 📂 Load, unload, import, copy and delete worlds; deleted worlds are archived as a zip first by default
- 💾 Manual and scheduled zip backups per world
- 📍 Custom spawn points, a default world for new players, and respawn handling
- 🎮 Per-world game mode, potion effects and access whitelist
- 🌀 Redirect nether and end portals to another world, or transfer players to another server
- 🏷️ PlaceholderAPI placeholders for the player's world name, time and environment

## 🔧 What this fork changes

This fork modifies the original project (first on 2026-11-19, last on 2026-12-22). The changes are on `master` and in
the [releases](https://github.com/BlockStormHU/mc-phantomworlds-fork/releases); the
[changelog](https://github.com/BlockStormHU/mc-phantomworlds-fork/blob/master/changelog.md) lists every one:

- 🛠️ **Plugin code:** creating worlds and loading managed worlds at startup work on 1.8 servers. 1.8 has no
  `World.Environment.CUSTOM`, so the environment is compared by name instead
  ([PR #2](https://github.com/BlockStormHU/mc-phantomworlds-fork/pull/2)).
- 🐛 **Bug fixes since `v2.2.0-bs.2`:** deleting and copying worlds without losing data, world names that stay inside
  the server folder, a broken `data.yml` that is never overwritten, the world whitelist at portals, and more.
- 🧪 **Tests:** unit tests, and a check of every Bukkit call against the 1.8.8 API.
- ⚙️ **Build:** CI builds every commit, a release workflow, Dependabot, and a dependency fix so the project builds
  again ([PR #1](https://github.com/BlockStormHU/mc-phantomworlds-fork/pull/1)).

The full difference from upstream:
[TheNewEconomy/PhantomWorlds `master` compared with this fork](https://github.com/TheNewEconomy/PhantomWorlds/compare/master...BlockStormHU:mc-phantomworlds-fork:master).

## 📖 Documentation

Everything else is in the [wiki](https://github.com/BlockStormHU/mc-phantomworlds-fork/wiki):

- [Installation](https://github.com/BlockStormHU/mc-phantomworlds-fork/wiki/Installation): requirements, downloads and
  building from source
- [Commands and Permissions](https://github.com/BlockStormHU/mc-phantomworlds-fork/wiki/Commands-and-Permissions)
- [Configuration](https://github.com/BlockStormHU/mc-phantomworlds-fork/wiki/Configuration): `settings.yml` and the
  per-world settings in `data.yml`
- [Placeholders](https://github.com/BlockStormHU/mc-phantomworlds-fork/wiki/Placeholders)
- [Original README](https://github.com/BlockStormHU/mc-phantomworlds-fork/wiki/Original-README) of the upstream project

---

<div align="center">
<sub>Created by <b>lokka30</b> and <b>creatorfromhell</b> (<a href="https://github.com/TheNewEconomy">TheNewEconomy</a>) and contributors · Maintained in this fork by <b>BlockStorm</b> · Licensed under the <a href="LICENSE.md">GNU AGPL v3.0 or later</a></sub>
</div>
