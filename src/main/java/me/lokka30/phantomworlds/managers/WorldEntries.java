package me.lokka30.phantomworlds.managers;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Lists and removes the worlds in data.yml. Bukkit reads a dot in a key as a separator, so the world
 * "my.world" is stored as the section "world" inside the section "my".
 */
public final class WorldEntries {

  public static final String ROOT = "worlds-to-load";

  /** Sections that belong to a world instead of being a world themselves. */
  private static final Set<String> SETTINGS = new HashSet<>(Arrays.asList("spawn", "effects", "alias"));

  /** Everything that is saved for a world. A world "lobby.spawn" would overwrite the spawn of "lobby". */
  private static final Set<String> KEYS = new HashSet<>(Arrays.asList(
          "environment", "generateStructures", "generator", "generatorSettings", "hardcore", "seed", "worldType", "spawnMobs",
          "spawnAnimals", "keepSpawnInMemory", "allowPvP", "difficulty", "gameMode", "spawn", "effects", "alias", "whitelist",
          "nether", "end", "nethertransfer", "endtransfer", "backup", "skip-autoload"
  ));

  private WorldEntries() {
  }

  /** Whether the name cannot be stored, because a part of it is the key of a setting. */
  public static boolean isTaken(final String world) {

    final String[] parts = world.split("\\.", -1);
    for(int i = 0; i < parts.length; i++) {
      if(parts[i].isEmpty() || i > 0 && KEYS.contains(parts[i])) {
        return true;
      }
    }
    return false;
  }

  public static List<String> names(final ConfigurationSection data) {

    final List<String> names = new ArrayList<>();
    final ConfigurationSection root = data.getConfigurationSection(ROOT);
    if(root != null) {
      for(final String key : root.getKeys(false)) {
        collect(root, key, key, names);
      }
    }
    return names;
  }

  public static boolean contains(final ConfigurationSection data, final String world) {

    return names(data).contains(world);
  }

  /** Removes one world and keeps the worlds stored inside its section. */
  public static void remove(final ConfigurationSection data, final String world) {

    final String path = ROOT + "." + world;
    final ConfigurationSection entry = data.getConfigurationSection(path);
    if(entry == null) {
      data.set(path, null);
      return;
    }
    for(final String key : entry.getKeys(false)) {
      if(!isWorldInside(entry, key)) {
        entry.set(key, null);
      }
    }
    // "my.world" leaves the empty section "my" behind, which would count as a world.
    String empty = path;
    while(!empty.equals(ROOT) && data.getConfigurationSection(empty).getKeys(false).isEmpty()) {
      data.set(empty, null);
      empty = empty.substring(0, empty.lastIndexOf('.'));
    }
  }

  private static void collect(final ConfigurationSection parent, final String key, final String name, final List<String> names) {

    final ConfigurationSection entry = parent.getConfigurationSection(key);
    if(entry == null) {
      return;
    }
    boolean world = entry.getKeys(false).isEmpty();
    for(final String child : entry.getKeys(false)) {
      if(isWorldInside(entry, child)) {
        collect(entry, child, name + "." + child, names);
      } else {
        world = true;
      }
    }
    if(world) {
      names.add(name);
    }
  }

  private static boolean isWorldInside(final ConfigurationSection entry, final String key) {

    return !SETTINGS.contains(key) && entry.isConfigurationSection(key)
           && holdsEnvironment(entry.getConfigurationSection(key));
  }

  /** Every saved world has an environment. A section without one is a setting this version does not know. */
  private static boolean holdsEnvironment(final ConfigurationSection section) {

    for(final String key : section.getKeys(true)) {
      if(key.equals("environment") || key.endsWith(".environment")) {
        return true;
      }
    }
    return false;
  }
}
