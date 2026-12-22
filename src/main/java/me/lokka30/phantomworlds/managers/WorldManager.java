package me.lokka30.phantomworlds.managers;

import me.lokka30.microlib.messaging.MultiMessage;
import me.lokka30.phantomworlds.PhantomWorlds;
import me.lokka30.phantomworlds.misc.FolderFiles;
import me.lokka30.phantomworlds.misc.Utils;
import me.lokka30.phantomworlds.misc.WorldCopyResponse;
import me.lokka30.phantomworlds.misc.WorldFolders;
import me.lokka30.phantomworlds.misc.WorldLoadResponse;
import me.lokka30.phantomworlds.misc.WorldNames;
import me.lokka30.phantomworlds.world.PhantomWorld;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

import static me.lokka30.phantomworlds.misc.Utils.zipFolder;

/**
 * Contains an assortment of methods to handle world management in PW.
 *
 * @author lokka30
 * @since v2.0.0
 */
public class WorldManager {

  private static final long QUIET_MS = 750;
  private static final long LONGEST_WAIT_MS = 5_000;

  public final Map<String, String> aliases = new LinkedHashMap<>();

  public final Map<UUID, MultiMessage> tpAwaiting = new ConcurrentHashMap<>();

  /** The server loads its default world with nether and end by itself. */
  static boolean isServerWorld(final String worldName, final String defaultWorld) {

    return worldName.equalsIgnoreCase(defaultWorld)
           || worldName.equalsIgnoreCase(defaultWorld + "_nether")
           || worldName.equalsIgnoreCase(defaultWorld + "_the_end");
  }

  /**
   * For all worlds listed in PW's data file, if they aren't already loaded by Bukkit, then tell
   * Bukkit to load them
   *
   * @since v2.0.0
   */
  public void loadManagedWorlds() {

    PhantomWorlds.logger().info("Loading managed worlds...");

    if(!PhantomWorlds.instance().data.getConfig().contains("worlds-to-load")) {
      return;
    }

    final List<String> worldsToDiscardFromDataFile = new ArrayList<>();
    final String defaultWorld = Utils.defaultWorld();

    for(final String worldName : WorldEntries.names(PhantomWorlds.instance().data.getConfig())) {

      if(isServerWorld(worldName, defaultWorld)) {
        continue;
      }

      if(PhantomWorlds.instance().data.getConfig().getBoolean("worlds-to-load." + worldName + ".skip-autoload", false)) {
        PhantomWorlds.logger().info("Skipping autoload of world '" + worldName + "'.");
        continue;
      }

      if(loadWorld(worldName) == WorldLoadResponse.INVALID) {
        worldsToDiscardFromDataFile.add(worldName);
      }
    }

    if(worldsToDiscardFromDataFile.isEmpty()) {
      return;
    }

    for(final String worldName : worldsToDiscardFromDataFile) {
      WorldEntries.remove(PhantomWorlds.instance().data.getConfig(), worldName);
    }

    try {
      PhantomWorlds.instance().data.save();
    } catch(final IOException ex) {
      PhantomWorlds.logger().severe("Unable to save data file. Stack trace:");
      ex.printStackTrace();
    }
  }

  /**
   * Used to load a world based on the name.
   *
   * @param worldName The name of the world.
   *
   * @return The {@link WorldLoadResponse response} from the loading process.
   */
  public WorldLoadResponse loadWorld(final String worldName) {

    if(Bukkit.getWorld(worldName) != null) {
      return WorldLoadResponse.ALREADY_LOADED;
    }

    final File worldFolder = WorldFolders.find(worldName);

    if(worldFolder == null || !worldFolder.exists()) {

      if(!PhantomWorlds.instance().settings.getConfig().getBoolean("regenerate-missing-worlds", false)) {
        // The world was deleted/moved by the user, so PW should no longer attempt to load it.
        PhantomWorlds.logger().info("Discarding world '" + worldName + "' from PhantomWorlds' "
                + "data file as it no longer exists on the server.");
        return WorldLoadResponse.INVALID;
      }
      if(!WorldNames.isValid(worldName)) {
        PhantomWorlds.logger().severe("World '" + worldName + "' in data.yml is not created again, because its name leaves the server folder.");
        return WorldLoadResponse.FAILED;
      }
      // PW should regenerate new world data as per the user's configuration.
      PhantomWorlds.logger().info("Can not find world '" + worldName + "' from PhantomWorlds' "
              + "data file! Regenerating world... ");
    } else {
      PhantomWorlds.logger().info("Loading world '" + worldName + "'...");
    }

    // One world that fails must not stop the others, and it keeps its settings for the next try.
    try {
      getPhantomWorldFromData(worldName).create();
    } catch(final RuntimeException ex) {
      PhantomWorlds.logger().log(Level.SEVERE, "World '" + worldName + "' could not be loaded. Its settings stay in data.yml.", ex);
      return WorldLoadResponse.FAILED;
    }

    final World world = Bukkit.getWorld(worldName);
    if(world == null) {
      PhantomWorlds.logger().warning("World '" + worldName + "' did not load successfully.");
      return WorldLoadResponse.FAILED;
    }

    if(PhantomWorlds.instance().settings.getConfig().getBoolean("import-auto", true)
       && !WorldEntries.contains(PhantomWorlds.instance().data.getConfig(), worldName)) {
      describe(world, world.getName(), GameMode.SURVIVAL).save();
      PhantomWorlds.logger().info("Imported world '" + worldName + "'...");
    }

    return WorldLoadResponse.LOADED;
  }

  /** The settings of a loaded world. What Bukkit does not tell is taken from data.yml. */
  public PhantomWorld describe(final World world, final String name, final GameMode gameMode) {

    final String cfgPath = "worlds-to-load." + world.getName() + ".";
    final String generator = PhantomWorlds.instance().data.getConfig().getString(cfgPath + "generator", null);
    if(generator == null && world.getGenerator() != null) {
      PhantomWorlds.logger().warning("World '" + world.getName() + "' uses a generator that PhantomWorlds does not know the name of. "
              + "Set 'generator' for '" + name + "' in data.yml, or new chunks will have normal terrain.");
    }
    return new PhantomWorld(
            name, world.getEnvironment(), world.canGenerateStructures(), generator,
            PhantomWorlds.instance().data.getConfig().getString(cfgPath + "generatorSettings", null),
            PhantomWorlds.compatibility().hardcore(world), world.getSeed(),
            (world.getWorldType() == null)? WorldType.NORMAL : world.getWorldType(), world.getAllowMonsters(),
            world.getAllowAnimals(), world.getKeepSpawnInMemory(), world.getPVP(), world.getDifficulty(), gameMode
    );
  }

  /**
   * Servers write a part of the world in the background, and until that is done its files are old or half
   * empty. Paper can wait for it: World#save(boolean flush).
   */
  private static void saveCompletely(final World world) {

    try {
      World.class.getMethod("save", boolean.class).invoke(world, true);
    } catch(final ReflectiveOperationException ignored) {
      world.save();
      waitForFiles(world.getWorldFolder());
    }
  }

  /**
   * For servers without that method. WorldServer#flushSave of 1.8 is no way out: it never returns once
   * everything is saved.
   */
  private static void waitForFiles(final File worldFolder) {

    try {
      if(!FolderFiles.waitUntilUnchanged(worldFolder.toPath(), QUIET_MS, LONGEST_WAIT_MS)) {
        PhantomWorlds.logger().warning("The server is still writing to '" + worldFolder.getPath() + "'. The newest changes may be missing.");
      }
    } catch(final IOException ex) {
      PhantomWorlds.logger().log(Level.WARNING, "Unable to see whether '" + worldFolder.getPath() + "' is saved.", ex);
    }
  }

  /** Whether the server can say that a world is completely on disk. Carbon 1.8 needs up to half a minute after a save. */
  public static boolean canWaitForSave() {

    try {
      World.class.getMethod("save", boolean.class);
      return true;
    } catch(final NoSuchMethodException ex) {
      return false;
    }
  }

  public WorldCopyResponse copyWorld(final String worldName, final String newWorldName) {

    final World world = Bukkit.getWorld(worldName);
    if(world == null) {
      return WorldCopyResponse.INVALID;
    }

    if(!WorldFolders.isFree(newWorldName)) {
      return WorldCopyResponse.INVALID;
    }
    final File newWorldFolder = WorldFolders.resolveForCreation(newWorldName);

    saveCompletely(world);

    try {
      FolderFiles.copyWorld(world.getWorldFolder().toPath(), newWorldFolder.toPath());
      final GameMode gameMode = Utils.worldGameMode(worldName);
      describe(world, newWorldName, (gameMode == null)? GameMode.SURVIVAL : gameMode).save();
    } catch(final IOException | RuntimeException ex) {
      PhantomWorlds.logger().log(Level.SEVERE, "World '" + worldName + "' could not be copied completely, so the copy is removed.", ex);
      Utils.deleteFolder(newWorldFolder);
      return WorldCopyResponse.INVALID;
    }

    return loadWorld(newWorldName) == WorldLoadResponse.LOADED? WorldCopyResponse.COPIED : WorldCopyResponse.NOT_LOADED;
  }

  /**
   * This creates a PhantomWorld object by scanning the data file by the specified name. Developers
   * are expected to make sure the specified world exists prior to retrieving it.
   *
   * @since v2.0.0
   */
  public PhantomWorld getPhantomWorldFromData(final String name) {

    final String cfgPath = "worlds-to-load." + name + ".";

    if(PhantomWorlds.instance().data.getConfig().contains(cfgPath + "alias")) {
      for(final String alias : PhantomWorlds.instance().data.getConfig().getConfigurationSection(cfgPath + "alias").getKeys(false)) {
        aliases.put(alias, name);
      }
    }

    final PhantomWorld world = new PhantomWorld(
            name,
            World.Environment.valueOf(
                    PhantomWorlds.instance().data.getConfig().getString(cfgPath + "environment", "NORMAL")
                                     ),
            PhantomWorlds.instance().data.getConfig().getBoolean(cfgPath + "generateStructures", true),
            PhantomWorlds.instance().data.getConfig().getString(cfgPath + "generator", null),
            PhantomWorlds.instance().data.getConfig().getString(cfgPath + "generatorSettings", null),
            PhantomWorlds.instance().data.getConfig().getBoolean(cfgPath + "hardcore", false),
            PhantomWorlds.instance().data.getConfig().getLong(cfgPath + "seed", 0),
            WorldType.valueOf(
                    PhantomWorlds.instance().data.getConfig().getString(cfgPath + "worldType", "NORMAL")
                             ),
            PhantomWorlds.instance().data.getConfig().getBoolean(cfgPath + "spawnMobs", true),
            PhantomWorlds.instance().data.getConfig().getBoolean(cfgPath + "spawnAnimals", true),
            PhantomWorlds.instance().data.getConfig().getBoolean(cfgPath + "keepSpawnInMemory", false),
            PhantomWorlds.instance().data.getConfig().getBoolean(cfgPath + "allowPvP", true),
            Difficulty.valueOf(
                    PhantomWorlds.instance().data.getConfig().getString(cfgPath + "difficulty", "NORMAL")
                              ),
            GameMode.valueOf(
                    PhantomWorlds.instance().data.getConfig().getString(cfgPath + "gameMode", "SURVIVAL")
                            )
    );
    return world;
  }

  @Nullable
  public World findWorld(final String name) {

    return Bukkit.getWorld(aliases.getOrDefault(name, name));
  }

  public boolean backupWorld(final String worldName) {

    return backupWorld(worldName, new File(PhantomWorlds.instance().getDataFolder(), PhantomWorlds.BACKUP_FOLDER));
  }

  public boolean backupWorld(final String worldName, final File backupFolder) {

    final File worldFolder = WorldFolders.find(worldName);

    if(worldFolder == null) {
      PhantomWorlds.logger().warning("Unable to locate folder for world '" + worldName + "'.");
      return false;
    }

    return backupWorld(worldName, worldFolder, backupFolder);
  }

  private boolean backupWorld(final String worldName, final File worldFolder, final File backupFolder) {

    if(!worldFolder.isDirectory()) {
      PhantomWorlds.logger().warning("Unable to locate folder for world '" + worldName + "'.");
      return false;
    }

    try {
      final File worldBackupFolder = new File(backupFolder, worldName);

      if(!worldBackupFolder.exists() && !worldBackupFolder.mkdirs()) {
        PhantomWorlds.logger().warning("Unable to create backup directory: " + worldBackupFolder.getPath());
        return false;
      }

      final File zipFile = new File(worldBackupFolder, WorldNames.simpleName(worldName) + "-" + System.currentTimeMillis() + ".zip");

      zipFolder(worldFolder, zipFile.getPath());
      PhantomWorlds.logger().info("World '" + worldName + "' backed up to: " + zipFile.getPath());

      return true;
    } catch(final IOException ex) {
      PhantomWorlds.logger().severe("Unable to back up world '" + worldName + "'.");
      ex.printStackTrace();
      return false;
    }
  }

  /** Everything that would leave a half deleted world is checked while the world is still loaded. */
  private static boolean canBeDeleted(final World world, final File worldFolder) {

    if(Files.isSymbolicLink(worldFolder.toPath())) {
      PhantomWorlds.logger().warning("The folder of world '" + world.getName() + "' is a link, so the world is not deleted. Unload it and "
                                     + "delete it by hand: " + worldFolder.getPath());
      return false;
    }
    try {
      final String inside = WorldFolders.worldInside(world);
      if(inside != null) {
        PhantomWorlds.logger().warning("World '" + world.getName() + "' is not deleted, because world '" + inside + "' is inside its folder.");
        return false;
      }
      PhantomWorlds.instance().data.save();
    } catch(final IOException ex) {
      PhantomWorlds.logger().log(Level.SEVERE, "World '" + world.getName() + "' is not deleted, because its folder or data.yml cannot be used.", ex);
      return false;
    }
    return true;
  }

  private void loadAgain(final String worldName, final WorldCreator original) {

    try {
      // data.yml also knows the difficulty, PvP and mob settings, which a WorldCreator does not.
      if(WorldEntries.contains(PhantomWorlds.instance().data.getConfig(), worldName) && loadWorld(worldName) == WorldLoadResponse.LOADED
         || original.createWorld() != null) {
        return;
      }
      PhantomWorlds.logger().severe("World '" + worldName + "' could not be loaded again. Its folder is still there.");
    } catch(final RuntimeException ex) {
      PhantomWorlds.logger().log(Level.SEVERE, "World '" + worldName + "' could not be loaded again. Its folder is still there.", ex);
    }
  }

  public boolean backupAndDeleteWorld(final String worldName) {

    final World world = Bukkit.getWorld(worldName);

    if(world == null) {
      PhantomWorlds.logger().warning("Unable to locate world '" + worldName + "'! Halting deletion.");
      return false;
    }

    final File worldFolder = world.getWorldFolder();
    if(!canBeDeleted(world, worldFolder)) {
      return false;
    }

    // Capture what is needed to put the world back before unloading it.
    final WorldCreator original = new WorldCreator(worldName).copy(world);

    saveCompletely(world);

    // Unloading first writes everything to disk, so the archive has the final state.
    if(!Bukkit.unloadWorld(world, true)) {
      PhantomWorlds.logger().warning("Unable to unload world '" + worldName + "'! Halting deletion.");
      return false;
    }

    if(!canWaitForSave()) {
      waitForFiles(worldFolder);
    }

    if(!worldFolder.exists()) {
      PhantomWorlds.logger().warning("Unable to locate folder for world '" + worldName + "'! Halting deletion.");
      return false;
    }

    if(PhantomWorlds.instance().settings.getConfig().getBoolean("delete-archive", true)
       && !backupWorld(worldName, worldFolder, new File(PhantomWorlds.instance().getDataFolder(), PhantomWorlds.ARCHIVE_FOLDER))) {
      PhantomWorlds.logger().warning("Unable to archive world '" + worldName + "'! It is not deleted and is loaded again.");
      loadAgain(worldName, original);
      return false;
    }

    if(!Utils.deleteFolder(worldFolder)) {
      PhantomWorlds.logger().warning("Unable to delete world '" + worldName + "' completely! Check its folder: " + worldFolder.getPath());
      return false;
    }

    aliases.values().removeIf(worldName::equals);
    WorldEntries.remove(PhantomWorlds.instance().data.getConfig(), worldName);
    try {
      PhantomWorlds.instance().data.save();
    } catch(final IOException ex) {
      PhantomWorlds.logger().log(Level.SEVERE, "World '" + worldName + "' is deleted, but data.yml could not be saved.", ex);
    }

    return true;
  }
}
