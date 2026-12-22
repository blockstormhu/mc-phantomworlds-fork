package me.lokka30.phantomworlds.misc;
/*
 * Phantom Worlds
 * Copyright (C) 2026 Daniel "creatorfromhell" Vidmar
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

import com.vdurmont.semver4j.Semver;
import me.lokka30.phantomworlds.PhantomWorlds;
import me.lokka30.phantomworlds.managers.WorldEntries;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * WorldFolders
 *
 * @author creatorfromhell
 * @since 2.2.0
 */
public final class WorldFolders {

  private static final Semver PAPER_26_1 = new Semver("26.1.0", Semver.SemverType.LOOSE);
  private static final Pattern DIGITS = Pattern.compile("\\d+");

  private WorldFolders() {
  }

  public static boolean usesModernLayout() {
    final Semver current = new Semver(version(), Semver.SemverType.LOOSE
    );

    return current.isGreaterThanOrEqualTo(PAPER_26_1);
  }

  /**
   * Resolves a world folder by name.
   *
   * Loaded worlds are resolved through Bukkit, which should always be preferred.
   * Unloaded worlds are located by scanning the filesystem.
   */
  @Nullable
  public static File find(final String worldName) {
    final World loadedWorld = Bukkit.getWorld(worldName);

    if(loadedWorld != null) {
      return loadedWorld.getWorldFolder();
    }

    final File found = availableWorldFolders().get(worldName);
    if(found != null || !WorldNames.isValid(worldName)) {
      return found;
    }

    // Worlds in sub folders are not listed, but can be named.
    final File legacy = new File(Bukkit.getWorldContainer(), worldName);
    if(isLevelRoot(legacy)) {
      return legacy;
    }
    final File modern = modernFolder(Bukkit.getWorldContainer(), Utils.defaultWorld(), worldName);
    return usesModernLayout() && isDimensionFolder(modern)? modern : null;
  }

  /**
   * Resolves a folder for a world that may not exist yet.
   *
   * This should be used for creating or copying a named plugin world.
   */
  public static File resolveForCreation(final String worldName) {
    final File existing = find(worldName);

    if(existing != null) {
      return existing;
    }

    return usesModernLayout()
           ? modernFolder(Bukkit.getWorldContainer(), Utils.defaultWorld(), worldName)
           : new File(Bukkit.getWorldContainer(), worldName);
  }

  /**
   * Whether a new world may get this name: its folder holds nothing yet, and it is not inside the folder
   * of another world, because deleting that one would delete both.
   */
  public static boolean isFree(final String worldName) {

    if(!WorldNames.isValid(worldName) || WorldEntries.isTaken(worldName)) {
      return false;
    }
    final File container = Bukkit.getWorldContainer();
    final File legacy = new File(container, worldName);
    if(!WorldNames.isFolderFree(legacy) || isInsideWorld(legacy, container)) {
      return false;
    }
    if(!usesModernLayout()) {
      return true;
    }
    final File modern = modernFolder(container, Utils.defaultWorld(), worldName);
    return WorldNames.isFolderFree(modern) && !isInsideWorld(modern, modernFolder(container, Utils.defaultWorld(), ""));
  }

  static boolean isInsideWorld(final File folder, final File container) {

    for(File parent = folder.getParentFile(); parent != null && !parent.equals(container); parent = parent.getParentFile()) {
      if(isLevelRoot(parent) || isDimensionFolder(parent)) {
        return true;
      }
    }
    return false;
  }

  /** The name of another world whose folder is somewhere inside this world's folder. */
  @Nullable
  public static String worldInside(final World world) throws IOException {

    final Path folder = normalized(world.getWorldFolder());
    final Map<String, File> others = new LinkedHashMap<>();
    for(final World loaded : Bukkit.getWorlds()) {
      others.put(loaded.getName(), loaded.getWorldFolder());
    }
    for(final String managed : WorldEntries.names(PhantomWorlds.instance().data.getConfig())) {
      final File found = others.containsKey(managed)? null : find(managed);
      if(found != null) {
        others.put(managed, found);
      }
    }
    others.remove(world.getName());
    for(final Map.Entry<String, File> other : others.entrySet()) {
      if(normalized(other.getValue()).startsWith(folder) && !normalized(other.getValue()).equals(folder)) {
        return other.getKey();
      }
    }
    return levelInside(folder);
  }

  /** Finds worlds nobody has loaded or managed. */
  @Nullable
  static String levelInside(final Path folder) throws IOException {

    try(final Stream<Path> files = Files.walk(folder)) {
      return files.filter(file->file.getFileName().toString().equals("level.dat") && !folder.equals(file.getParent()))
              .map(file->folder.relativize(file.getParent()).toString()).findFirst().orElse(null);
    } catch(final UncheckedIOException ex) {
      throw ex.getCause();
    }
  }

  private static Path normalized(final File file) {

    return file.toPath().toAbsolutePath().normalize();
  }

  /** Since 26.1 a world is a dimension inside the default world, and its folder is the world's key. */
  static File modernFolder(final File container, final String defaultWorld, final String worldName) {

    return new File(container, defaultWorld + "/dimensions/minecraft/" + worldName.toLowerCase(Locale.ROOT).replace(' ', '_'));
  }

  /**
   * Returns discoverable world folders keyed by the Bukkit-compatible name
   * currently used by PhantomWorlds.
   */
  public static Map<String, File> availableWorldFolders() {
    final Map<String, File> worlds = new LinkedHashMap<>();

    // Loaded worlds are authoritative.
    for(final World world : Bukkit.getWorlds()) {
      worlds.put(world.getName(), world.getWorldFolder());
    }

    if(usesModernLayout()) {
      discoverModernWorlds(worlds);
    } else {
      discoverLegacyWorlds(worlds);
    }

    return worlds;
  }

  public static Collection<String> availableWorldNames() {
    return availableWorldFolders().keySet();
  }

  private static void discoverLegacyWorlds(final Map<String, File> worlds) {
    final File[] entries = Bukkit.getWorldContainer().listFiles(File::isDirectory);

    if(entries == null) {
      return;
    }

    for(final File entry : entries) {
      if(isLevelRoot(entry)) {
        worlds.putIfAbsent(entry.getName(), entry);
      }
    }
  }

  private static void discoverModernWorlds(final Map<String, File> worlds) {
    final File container = Bukkit.getWorldContainer();
    final File[] levelRoots = container.listFiles(File::isDirectory);

    if(levelRoots == null) {
      return;
    }

    for(final File levelRoot : levelRoots) {
      if(!isLevelRoot(levelRoot)) {
        continue;
      }

      final String levelName = levelRoot.getName();

      // Fallback for layouts where the root itself represents the overworld.
      worlds.putIfAbsent(levelName, levelRoot);

      final File dimensionsDirectory = new File(levelRoot, "dimensions");
      final File[] namespaces = dimensionsDirectory.listFiles(File::isDirectory);

      if(namespaces == null) {
        continue;
      }

      for(final File namespace : namespaces) {
        final File[] dimensions = namespace.listFiles(File::isDirectory);

        if(dimensions == null) {
          continue;
        }

        for(final File dimension : dimensions) {
          if(!isDimensionFolder(dimension)) {
            continue;
          }

          final String worldName = modernWorldName(
                  levelName,
                  namespace.getName(),
                  dimension.getName()
                                                  );

          worlds.putIfAbsent(worldName, dimension);
        }
      }
    }
  }

  private static String modernWorldName(
          final String levelName,
          final String namespace,
          final String dimension
                                       ) {
    if(namespace.equals("minecraft")) {
      switch(dimension) {
        case "overworld":
          return levelName;

        case "the_nether":
          return levelName + "_nether";

        case "the_end":
          return levelName + "_the_end";

        default:
          return dimension;
      }
    }

    return dimension;
  }

  private static boolean isLevelRoot(final File directory) {
    return directory.isDirectory()
           && new File(directory, "level.dat").isFile();
  }

  private static boolean isDimensionFolder(final File directory) {
    if(!directory.isDirectory()) {
      return false;
    }

    return new File(directory, "region").isDirectory()
           || new File(directory, "entities").isDirectory()
           || new File(directory, "poi").isDirectory();
  }

  private static void scanRecursively(final File directory, final Map<String, File> worlds, final int depth) {

    if(depth < 0 || !directory.isDirectory()) {
      return;
    }

    if(isLevelFolder(directory)) {
      worlds.putIfAbsent(directory.getName(), directory);
    }

    final File[] children = directory.listFiles(File::isDirectory);

    if(children == null) {
      return;
    }

    for(final File child : children) {
      if(shouldIgnore(child)) {
        continue;
      }

      scanRecursively(child, worlds, depth - 1);
    }
  }

  private static boolean isLevelFolder(final File directory) {
    return directory.isDirectory() && new File(directory, "level.dat").isFile();
  }

  private static boolean shouldIgnore(final File directory) {
    final String name = directory.getName();

    return name.equals("plugins") || name.equals("logs") || name.equals("cache") || name.equals("libraries") || name.equals("versions") || name.equals(".git");
  }

  private static String version() {

    String version = Bukkit.getServer().getBukkitVersion();
    if (version.indexOf('-') != -1)
      version = version.substring(0, version.indexOf('-'));

    final String[] split = version.split("\\.");
    if(split.length == 1) {
      return split[0] + ".0.0";
    }

    if (split.length == 2) {
      return split[0] + "." + split[1] + ".0";
    }

    String minorSlice = split[2];
    if (minorSlice.indexOf('-') != -1)
      minorSlice = minorSlice.substring(0, minorSlice.indexOf('-'));

    int patch = 0;
    if (DIGITS.matcher(minorSlice).matches()) {
      patch = Integer.parseInt(minorSlice);
    }
    return split[0] + "." + split[1] + "." + patch;
  }
}