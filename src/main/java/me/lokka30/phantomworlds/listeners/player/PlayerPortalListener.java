package me.lokka30.phantomworlds.listeners.player;
/*
 * Phantom Worlds
 * Copyright (C) 2023 - 2024 Daniel "creatorfromhell" Vidmar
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

import me.lokka30.microlib.messaging.MultiMessage;
import me.lokka30.phantomworlds.PhantomWorlds;
import me.lokka30.phantomworlds.misc.TransferTarget;
import me.lokka30.phantomworlds.misc.Utils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerPortalEvent;

import java.util.Arrays;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;

import static org.bukkit.event.player.PlayerTeleportEvent.TeleportCause.END_PORTAL;

/**
 * EntityPortalListener
 *
 * @author creatorfromhell
 * @since 2.0.5.0
 */
public class PlayerPortalListener implements Listener {

  final PhantomWorlds plugin;

  public PlayerPortalListener(final PhantomWorlds plugin) {

    this.plugin = plugin;
  }

  @EventHandler
  public void onPortal(final PlayerPortalEvent event) {

    redirect(event, PhantomWorlds.instance().data.getConfig(), Bukkit::getWorld, Utils::mayEnter, plugin.getLogger()::warning);
  }

  static void redirect(final PlayerPortalEvent event, final ConfigurationSection data, final Function<String, World> worlds,
                       final BiPredicate<Player, World> mayEnter, final Consumer<String> warn) {

    if(event.getFrom().getWorld() == null) return;

    final String cfgPath = "worlds-to-load." + event.getFrom().getWorld().getName();

    final boolean end = event.getCause().equals(END_PORTAL);
    final String config = (end)? ".end" : ".nether";

    if(data.contains(cfgPath + config)) {
      final String to = data.getString(cfgPath + config);
      final World world = (to == null)? null : worlds.apply(to);
      final Location toLocation = event.getTo();

      // A wrong setting leaves the normal destination, so the check at the end still has to run.
      if(world == null || toLocation == null) {
        warn.accept("Configured portal world doesn't exist! Not changing player portal location.");
      } else {
        toLocation.setWorld(world);
        event.setTo(toLocation); // newer servers hand out a copy
      }
    }

    final String transferConfig = (end)? ".endtransfer" : ".nethertransfer";

    if(data.contains(cfgPath + transferConfig)) {
      final String to = data.getString(cfgPath + transferConfig);
      final TransferTarget target = TransferTarget.parse(to);

      if(target != null) {
        transfer(event, target);
        return;
      }
      warn.accept("The transfer target '" + to + "' of world '" + event.getFrom().getWorld().getName() + "' is not a valid host:port.");
    }

    // A portal has its own event, which the teleport listener does not get.
    if(event.getTo() != null && event.getTo().getWorld() != null && !event.getTo().getWorld().equals(event.getFrom().getWorld())
       && !mayEnter.test(event.getPlayer(), event.getTo().getWorld())) {
      event.setCancelled(true);
    }
  }

  private static void transfer(final PlayerPortalEvent event, final TransferTarget target) {

    try {
      event.setCancelled(true);
      event.getPlayer().transfer(target.host(), target.port());
    } catch(final NoSuchMethodError ignore) {
      (new MultiMessage(
              PhantomWorlds.instance().messages.getConfig()
                      .getStringList("common.invalidtransfer"), Arrays.asList(
              new MultiMessage.Placeholder("prefix",
                                           PhantomWorlds.instance().messages.getConfig().getString("common.prefix", "&b&lPhantomWorlds: &7"),
                                           true)
                                                                             ))).send(event.getPlayer());
    }
  }
}
