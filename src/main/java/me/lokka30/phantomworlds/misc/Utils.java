package me.lokka30.phantomworlds.misc;

import me.lokka30.microlib.messaging.MessageUtils;
import me.lokka30.microlib.messaging.MultiMessage;
import me.lokka30.phantomworlds.PhantomWorlds;
import me.lokka30.phantomworlds.managers.WorldEntries;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Properties;
import java.util.logging.Level;

/**
 * This class contains Utility methods which are public & static which are used by multiple classes.
 * If a method is only used by one class then it is advised to keep it in the class to avoid
 * bloating this class.
 *
 * @author lokka30
 * @since v2.0.0
 */
public class Utils {

  private static final String TELEPORT_OTHER = "phantomworlds.command.phantomworlds.teleport.other";

  /**
   * This is used for tab completion where numbers are expected, for example, coordinates in the
   * setspawn subcommand.
   */
  public static final List<String> ZERO_THRU_NINE = Arrays.asList("0", "1", "2", "3", "4", "5",
                                                                  "6", "7", "8", "9");

  /**
   * This method returns a list of the names of worlds that are loaded on the server. Used in tab
   * completion, for example.
   *
   * @return set of world names
   *
   * @since v2.0.0
   */
  public static HashSet<String> getLoadedWorldsNameList() {

    final HashSet<String> loadedWorlds = new HashSet<>();
    Bukkit.getWorlds().forEach(world->loadedWorlds.add(world.getName()));
    return loadedWorlds;
  }

  public static boolean copyFolder(final Path source, final Path target) throws IOException {

    if(!Files.isDirectory(source)) {
      return false;
    }
    FolderFiles.copyWorld(source, target);
    return true;
  }

  /**
   * Attempts to register specified command. Sends status to console as logs.
   *
   * @param clazz   CommandExecutor to be registered
   * @param command Name of the command as stated in plugin.yml
   *
   * @since v2.0.0
   */
  public static void registerCommand(@NotNull final CommandExecutor clazz, @NotNull final String command) {

    if(PhantomWorlds.instance().getCommand(command) == null) {
      PhantomWorlds.logger().severe("Unable to register command '/" + command + "' - PluginCommand "
                                    + "is null. Was plugin.yml tampered with?");
    } else {
      //noinspection ConstantConditions
      PhantomWorlds.instance().getCommand(command).setExecutor(clazz);
      PhantomWorlds.logger().info("Registered command '/" + command + "'.");
    }
  }

  /**
   * Tells the server to unload specified world so it can be deleted. Additionally: -> Kicks all
   * players from it before unloading. -> It does not transfer users to other worlds for security
   * purposes. This may be changed in the future.
   *
   * @param world World to be unloaded
   *
   * @since v2.0.0
   */
  public static void unloadWorld(@NotNull final World world) {
    // inform console
    PhantomWorlds.logger().info(String.format(
            "Unloading world %s; kicking %s players from the world...",
            world.getName(),
            world.getPlayers().size()
                                             ));

    // kick players in world
    // using an iterator to avoid a possible ConcurrentModificationException
    world.getPlayers().iterator().forEachRemaining(player->
                                                           // yikes, this gets messy. :P
                                                           player.kickPlayer(MessageUtils.colorizeAll(
                                                                   String.join("\n",
                                                                               PhantomWorlds.instance().messages.getConfig()
                                                                                       .getStringList("command.phantomworlds.subcommands.unload.kick")
                                                                              )
                                                                           .replace("%prefix%",
                                                                                    PhantomWorlds.instance().messages.getConfig()
                                                                                            .getString("common.prefix", "PhantomWorlds: "))
                                                                           .replace("%world%", world.getName())
                                                                                                     ))
                                                  );

    // time to unload the world
    try {
      Bukkit.unloadWorld(world, true);
    } catch(final Exception ignore) {
    }
  }

  /**
   * For the CommandSender specified, this method will list every player that the tab list will show
   * them. This does not work with vanish plugins that **exclusively** use packets, as it relies on
   * Bukkit's 'hidePlayer' system.
   *
   * @param sender commandsender to check. if console, all players are visible.
   *
   * @return list of usernames
   *
   * @since v2.0.0
   */
  public static List<String> getPlayersCanSeeList(@NotNull final CommandSender sender) {

    final List<String> suggestions = new ArrayList<>();

    if(!sender.hasPermission("phantomworlds.knows-vanished-users")
       && sender instanceof Player) {
      final Player player = (Player)sender;
      for(final Player listedPlayer : Bukkit.getOnlinePlayers()) {
        if(player.canSee(listedPlayer)) {
          suggestions.add(listedPlayer.getName());
        }
      }
    } else {
      for(final Player listedPlayer : Bukkit.getOnlinePlayers()) {
        suggestions.add(listedPlayer.getName());
      }
    }

    return suggestions;
  }

  /**
   * @param values Enum#values() call
   *
   * @return a list of string conversions of each enum value
   *
   * @since v2.0.0
   */
  public static List<String> enumValuesToStringList(final Object[] values) {

    final List<String> strings = new ArrayList<>();
    for(final Object value : values) {
      strings.add(value.toString());
    }
    return strings;
  }

  /**
   * Credit: <a href="https://stackoverflow.com/q/11701399">StackOverflow</a>
   *
   * @param val value to round
   *
   * @return val, rounded to 2 decimal places.
   */
  public static double roundTwoDecimalPlaces(final double val) {

    return Math.round(val * 100) / 100.0;
  }

  public static Optional<Boolean> parseFromString(final CommandSender sender, final StringBuilder value, final String option) {

    switch(value.toString().toLowerCase(Locale.ROOT)) {
      case "false":
      case "f":
      case "no":
      case "n":
        return Optional.of(false);
      case "true":
      case "t":
      case "yes":
      case "y":
        return Optional.of(true);
      default:
        (new MultiMessage(
                PhantomWorlds.instance().messages.getConfig().getStringList(
                        "command.phantomworlds.subcommands.create.options.invalid-value"),
                Arrays.asList(
                        new MultiMessage.Placeholder("prefix",
                                                     PhantomWorlds.instance().messages.getConfig().getString("common.prefix",
                                                                                                             "&b&lPhantomWorlds: &7"), true),
                        new MultiMessage.Placeholder("value", value.toString(),
                                                     false),
                        new MultiMessage.Placeholder("option", option, false),
                        new MultiMessage.Placeholder("expected",
                                                     "Boolean (true/false)", false)
                             ))).send(sender);
        return Optional.empty();
    }
  }

  /** @throws IOException if any file is missing from the zip; no zip is left behind then */
  public static void zipFolder(final File sourceFolder, final String destinationZipFile) throws IOException {

    FolderFiles.zip(sourceFolder.toPath(), new File(destinationZipFile).toPath());
  }

  /** Deletes a folder without following links. @return whether all of it is gone */
  public static boolean deleteFolder(final File folder) {

    try {
      FolderFiles.delete(folder.toPath());
      return true;
    } catch(final IOException ex) {
      PhantomWorlds.logger().log(Level.WARNING, "Could not delete all of " + folder.getPath() + ".", ex);
      return false;
    }
  }

  public static void teleportToWorld(@NotNull final CommandSender sender, @NotNull final String subCommand,
                                     @NotNull final String label, @Nullable final String targetPlayerName,
                                     @Nullable final String worldName) {

    teleportToWorld(sender, subCommand, label, targetPlayerName, worldName, true);
  }

  /** @param lastLocation whether a player who was in the world before returns to that place */
  public static void teleportToWorld(@NotNull final CommandSender sender, @NotNull final String subCommand,
                                     @NotNull final String label, @Nullable final String targetPlayerName,
                                     @Nullable String worldName, final boolean lastLocation) {

    if(targetPlayerName != null && sender instanceof Player && !targetPlayerName.equalsIgnoreCase(sender.getName())
       && !sender.hasPermission(TELEPORT_OTHER)) {
      Messages.send(sender, "common.no-permission", "%prefix% You don't have access to that. &8(%permission%)", "permission", TELEPORT_OTHER);
      return;
    }

    final Player targetPlayer;
    if(targetPlayerName != null && !(sender instanceof Player)
       || targetPlayerName != null && sender.hasPermission(TELEPORT_OTHER)) {

      targetPlayer = Bukkit.getPlayer(targetPlayerName);

      // If the target is offline or invisible to the sender, then stop
      if(targetPlayer == null || !Utils.getPlayersCanSeeList(sender)
              .contains(targetPlayer.getName())) {
        (new MultiMessage(
                PhantomWorlds.instance().messages.getConfig()
                        .getStringList("command.phantomworlds.subcommands.common.player-offline"),
                Arrays.asList(
                        new MultiMessage.Placeholder("prefix", PhantomWorlds.instance().messages.getConfig()
                                .getString("common.prefix", "&b&lPhantomWorlds: &7"), true),
                        new MultiMessage.Placeholder("player", targetPlayerName, false)
                             ))).send(sender);
        return;
      }
    } else {
      if(sender instanceof Player) {

        targetPlayer = (Player)sender;
      } else {

        (new MultiMessage(
                PhantomWorlds.instance().messages.getConfig().getStringList(
                        "command.phantomworlds.subcommands." + subCommand + ".usage-console"),
                Arrays.asList(
                        new MultiMessage.Placeholder("prefix", PhantomWorlds.instance().messages.getConfig()
                                .getString("common.prefix", "&b&lPhantomWorlds: &7"), true),
                        new MultiMessage.Placeholder("label", label, false)
                             ))).send(sender);
        return;
      }
    }

    if(worldName == null) {
      worldName = targetPlayer.getWorld().getName();
    }

    final World world = Bukkit.getWorld(worldName);
    if(world == null) {
      (new MultiMessage(
              PhantomWorlds.instance().messages.getConfig()
                      .getStringList("command.phantomworlds.subcommands.common.invalid-world"),
              Arrays.asList(
                      new MultiMessage.Placeholder("prefix", PhantomWorlds.instance().messages.getConfig()
                              .getString("common.prefix", "&b&lPhantomWorlds: &7"), true),
                      new MultiMessage.Placeholder("world", worldName, false)
                           ))).send(sender);
      return;
    }

    final MultiMessage success = new MultiMessage(
            PhantomWorlds.instance().messages.getConfig()
                    .getStringList("command.phantomworlds.subcommands." + subCommand + ".success"),
            Arrays.asList(
                    new MultiMessage.Placeholder("prefix",
                                                 PhantomWorlds.instance().messages.getConfig().getString("common.prefix", "&b&lPhantomWorlds: &7"),
                                                 true),
                    new MultiMessage.Placeholder("player", targetPlayer.getName(), false),
                    new MultiMessage.Placeholder("world", worldName, false)
                         ));

    final Location last = lastLocation? PhantomWorlds.instance().lastLocations().get(targetPlayer.getUniqueId() + "-" + world.getName()) : null;
    final Location location = (last == null)? parseSpawn(world) : last;

    if(world.equals(targetPlayer.getWorld())) {
      // The listener that sends this message only sees changes between worlds.
      teleport(targetPlayer, location);
      success.send(targetPlayer);
      return;
    }
    PhantomWorlds.worldManager().tpAwaiting.put(targetPlayer.getUniqueId(), success);
    teleport(targetPlayer, location);
  }

  public static Location parseSpawn(final World world) {

    final String cfgPath = "worlds-to-load." + world.getName() + ".spawn";
    if(PhantomWorlds.instance().data.getConfig().contains(cfgPath)) {
      final double x = PhantomWorlds.instance().data.getConfig().getDouble(cfgPath + ".x", world.getSpawnLocation().getX());
      final double y = PhantomWorlds.instance().data.getConfig().getDouble(cfgPath + ".y", world.getSpawnLocation().getY());
      final double z = PhantomWorlds.instance().data.getConfig().getDouble(cfgPath + ".z", world.getSpawnLocation().getZ());
      final float yaw = (float)PhantomWorlds.instance().data.getConfig().getDouble(cfgPath + ".yaw", world.getSpawnLocation().getYaw());
      final float pitch = (float)PhantomWorlds.instance().data.getConfig().getDouble(cfgPath + ".pitch", world.getSpawnLocation().getPitch());

      return new Location(world, x, y, z, yaw, pitch);
    }
    return world.getSpawnLocation();
  }

  public static boolean checkWorld(@NotNull final CommandSender sender, final String usage, @Nullable final World world) {

    if(world == null) {

      (new MultiMessage(
              PhantomWorlds.instance().messages.getConfig()
                      .getStringList(usage), Arrays.asList(
              new MultiMessage.Placeholder("prefix",
                                           PhantomWorlds.instance().messages.getConfig().getString("common.prefix", "&b&lPhantomWorlds: &7"),
                                           true),
              new MultiMessage.Placeholder("label", "pw", false)
                                                          ))).send(sender);

      return false;
    }
    return true;
  }

  /** @return the game mode saved for the world, or null if there is none or it does not exist */
  @Nullable
  public static GameMode worldGameMode(final String world) {

    final String mode = PhantomWorlds.instance().data.getConfig().getString("worlds-to-load." + world + ".gameMode");
    if(mode == null) {
      return null;
    }
    try {
      return GameMode.valueOf(mode.toUpperCase(Locale.ROOT));
    } catch(final IllegalArgumentException ex) {
      PhantomWorlds.logger().warning("World '" + world + "' has an unknown game mode in data.yml: " + mode);
      return null;
    }
  }

  /** -1 means "never ends", which servers before 1.19.4 only know as a very long time. */
  public static int effectDuration(final int duration, final String bukkitVersion) {

    return duration < 0 && ServerVersion.isBefore(bukkitVersion, 1, 19, 4)? Integer.MAX_VALUE : duration;
  }

  /** The whitelist of a world, for commands and portals. */
  public static boolean mayEnter(final Player player, final World world) {

    return player.isOp() || !PhantomWorlds.instance().data.getConfig().getBoolean("worlds-to-load." + world.getName() + ".whitelist", false)
           || player.hasPermission("phantomworlds.world.access." + world.getName());
  }

  /** Saves data.yml, and tells the sender when that fails. */
  public static boolean saveData(final CommandSender sender) {

    try {
      PhantomWorlds.instance().data.save();
      return true;
    } catch(final IOException ex) {
      PhantomWorlds.logger().log(Level.SEVERE, "The change could not be saved to data.yml.", ex);
      Messages.send(sender, "common.failure-saving",
                    "%prefix% The change could not be saved to data.yml. The server log has the reason.");
      return false;
    }
  }

  /** Per-world settings only have an effect in a world that PhantomWorlds manages. */
  public static boolean checkManaged(final CommandSender sender, final World world) {

    if(WorldEntries.contains(PhantomWorlds.instance().data.getConfig(), world.getName())) {
      return true;
    }
    Messages.send(sender, "common.not-managed", "%prefix% World '&b%world%&7' is not managed by PhantomWorlds, so nothing was changed. "
                                                + "Import it first with '&b/%label% import %world%&7'.", "world", world.getName());
    return false;
  }

  public static void applyWorldEffects(final Player player, final String world) {

    final String cfgPath = "worlds-to-load." + world;
    
    final GameMode mode = worldGameMode(world);
    if(mode != null && !player.hasPermission("phantomworlds.world.bypass.gamemode")) {
      player.setGameMode(mode);
    }

    if(PhantomWorlds.instance().data.getConfig().contains(cfgPath + ".effects") &&
       PhantomWorlds.instance().data.getConfig().isConfigurationSection(cfgPath + ".effects") && !player.hasPermission("phantomworlds.world.bypass.effects")) {

      for(final String effName : PhantomWorlds.instance().data.getConfig().getConfigurationSection(cfgPath + ".effects").getKeys(false)) {
        final int duration = PhantomWorlds.instance().data.getConfig().getInt(cfgPath + ".effects." + effName + ".duration", -1);
        final int amplifier = PhantomWorlds.instance().data.getConfig().getInt(cfgPath + ".effects." + effName + ".amplifier", 1);

        final PotionEffectType type = PhantomWorlds.compatibility().findType(effName);
        if(type != null) {
          final PotionEffect effect = new PotionEffect(type, effectDuration(duration, Bukkit.getBukkitVersion()), amplifier);
          player.addPotionEffect(effect);
        }
      }
    }
  }

  public static String defaultWorld() {

    final String property = stripLeadingSlash(System.getProperty("serverProperties", "server.properties"));
    try(final InputStream input = Files.newInputStream(new File(PhantomWorlds.instance().getDataFolder(), "../../" + property).toPath())) {

      final Properties prop = new Properties();
      prop.load(input);

      return prop.getProperty("level-name", "world");
    } catch(final Exception ignore) {
      return "world";
    }
  }

  public static String stripLeadingSlash(final String input) {
    final StringBuilder sb = new StringBuilder(input);
    while(sb.length() > 0 && sb.charAt(0) == '/') {

      sb.deleteCharAt(0);
    }
    return sb.toString();
  }

  public static void teleport(final Player targetPlayer, final Location location) {

    try {
      final Method teleportAsync = targetPlayer.getClass().getMethod("teleportAsync", Location.class);
      teleportAsync.invoke(targetPlayer, location);
    } catch (final NoSuchMethodException | NoSuchMethodError ignored) {
      //Fallback if teleportAsync doesn't exist
      targetPlayer.teleport(location);
    } catch (final Exception ignored) {
      //Catch any reflection invocation errors and fallback
      targetPlayer.teleport(location);
    }
  }

  /** Whether the server is 1.17 or older. */
  public static boolean isOneSeventeen(final String version) {

    return ServerVersion.isBefore(version, 1, 18, 0);
  }

  public static boolean isTwentyFive(final String version) {

    return version.contains("1.20.5");
  }
}