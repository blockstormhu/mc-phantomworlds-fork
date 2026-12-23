# Changelogs

## 2.2.0-bs.3 (BlockStorm fork, not released yet)

### Fixes
- The world whitelist did not hold at a portal whose configured world is missing or whose transfer address is wrong.

## 2.2.0-bs.2 (BlockStorm fork, 2026-12-22)

Based on upstream 2.2.0. One jar for 1.8 to 26.1.

### Fixes: worlds and files
- `/pw delete` made the archive before the world was saved and ignored mistakes while zipping, so a world could be deleted with an incomplete archive. Now the world is saved and unloaded first, archived, and only then deleted. When the archive fails, the world is loaded again and kept.
- `/pw delete` followed symbolic links and deleted what they pointed to. Now only the link is removed, and a world folder that is a link itself is refused.
- `/pw delete` left the world in `data.yml`. Now its entry is removed too.
- A world inside the folder of another world (`arena` and `arena/small`) was deleted together with it. Such a delete is refused, and so is creating one.
- World names could leave the server folder (`../x`) or take over folders like `plugins`. Subfolders such as `maps/castle` still work.
- `/pw copy` reported success when files were missing, lost the generator and the game mode, and copied files the server was still writing. Now it waits for the save. Older servers without a way to wait, such as every 1.8, get a note that the newest blocks may be missing.
- On 26.1, `/pw copy` put the copy into a folder the server does not use, and then could not load it.
- Worlds in subfolders, and on 26.1 worlds with capital letters, were not found, so their settings were dropped at the next start.
- A broken `data.yml` was read as an empty one and then overwritten. Now it stays untouched until it is fixed, and `/pw reload` says so.
- One world that failed to load stopped all worlds after it and lost its settings.
- Worlds with a dot in their name were not loaded at startup.
- At startup, every loaded world started the loading of all worlds again.
- A failed backup leaves no half zip behind.

### Fixes: players
- The world whitelist did not hold at nether and end portals.
- `/pw set portal` had no effect on newer servers.
- A player's last location was saved even when the teleport was refused, and stayed in memory forever.
- `/pw spawn` went to the last location instead of the spawn.
- Endless effects (`-1`) ended at once on servers before 1.19.4.
- `/pw tp <world> <player>` without the permission teleported the sender. Now it is refused.

### Fixes: commands and messages
- `/pw set ...` said "success" for worlds PhantomWorlds does not manage, and saved nothing. Now it says so.
- `/pw set transfer` accepts only a real `host[:port]`.
- `/pw setspawn` and `/pw spawn` give a clear answer in the console.
- `copy`, `delete` and `set.transfer` have permissions in `plugin.yml` (default: operators) and are part of the `*` permission, and so is `teleport.other`.
- 1.21.7, 1.21.8, 1.21.10 and 1.21.11 were taken for 1.17.
- The update check has a time limit and compares the upstream version.
- The start-up time in the log is correct.

### Development
- The project has tests now. One of them checks every Bukkit call in the jar against the 1.8.8 API.

## 2.2.0-bs.1 (BlockStorm fork, 2026-11-19)

- Creating and loading worlds works on 1.8 servers.

## 2.1.0

### Major Changes
- Added Folia Support

### Minor Changes
- Internally moved all teleportation calls to a utility method, which will call it async if possible, otherwise sync
- Implemented a temporary cache for last player location per world, note this doesn't persist on restarts
- Removed custom environment option as it caused more confusion than it was worth
- Added serverProperties as a commandline argument for servers that have server.properties in a different location, add: -DserverProperties=location here(config/server.properties as example) to your server startup script.
- 
### Fixes
- Fixed issues with respawns after death
- Fixed issue with gamemode/effects set on spawn in