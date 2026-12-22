package me.lokka30.phantomworlds.listeners.player;

import me.lokka30.phantomworlds.PhantomWorlds;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.WorldUnloadEvent;

/**
 * Forgets what is remembered about players once it is of no use. A saved location holds on to its
 * world, so an unloaded world would otherwise stay in memory until the server stops.
 */
public class PlayerMemoryListener implements Listener {

  private static final int UUID_LENGTH = 36;

  private final PhantomWorlds plugin;

  public PlayerMemoryListener(final PhantomWorlds plugin) {

    this.plugin = plugin;
  }

  @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
  public void onUnload(final WorldUnloadEvent event) {

    final String world = event.getWorld().getName();
    plugin.lastLocations().keySet().removeIf(key->isForWorld(key, world));
  }

  @EventHandler
  public void onQuit(final PlayerQuitEvent event) {

    plugin.worldManager.tpAwaiting.remove(event.getPlayer().getUniqueId());
  }

  /** Keys are written as "player id-world name". */
  static boolean isForWorld(final String key, final String world) {

    return key.length() > UUID_LENGTH && key.substring(UUID_LENGTH + 1).equals(world);
  }
}
