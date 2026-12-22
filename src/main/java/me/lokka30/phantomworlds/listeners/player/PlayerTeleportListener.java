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
import me.lokka30.phantomworlds.misc.Messages;
import me.lokka30.phantomworlds.misc.Utils;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent;

/**
 * PlayerTeleportEvent
 *
 * @author creatorfromhell
 * @since 2.0.5.0
 */
public class PlayerTeleportListener implements Listener {

  final PhantomWorlds plugin;

  public PlayerTeleportListener(final PhantomWorlds plugin) {

    this.plugin = plugin;
  }

  @EventHandler
  public void onTP(final PlayerTeleportEvent event) {

    if(event.getTo() == null || event.getTo().getWorld() == null || event.getFrom().getWorld() == null) {
      return;
    }

    if(event.getFrom().getWorld().getUID().equals(event.getTo().getWorld().getUID())) {
      return;
    }

    if(!Utils.mayEnter(event.getPlayer(), event.getTo().getWorld())) {
      event.setCancelled(true);
    }

    /*if(!event.getPlayer().isOp() && event.getPlayer().hasPermission("phantomworlds.world.deny." + event.getTo().getWorld().getName())) {
      event.setCancelled(true);
    }*/
  }

  /** Runs last, when no plugin can change the teleport any more. */
  @EventHandler(priority = EventPriority.MONITOR)
  public void afterTP(final PlayerTeleportEvent event) {

    if(event.getTo() == null || event.getTo().getWorld() == null || event.getFrom().getWorld() == null
       || event.getFrom().getWorld().getUID().equals(event.getTo().getWorld().getUID())) {
      return;
    }

    final MultiMessage success = plugin.worldManager.tpAwaiting.remove(event.getPlayer().getUniqueId());
    if(event.isCancelled()) {
      if(success != null) {
        Messages.send(event.getPlayer(), "common.denied", "%prefix% You do not have access to the world '&b%world%&7'.",
                      "world", event.getTo().getWorld().getName());
      }
      return;
    }

    if(success != null) {
      success.send(event.getPlayer());
    }
    plugin.lastLocations().put(event.getPlayer().getUniqueId() + "-" + event.getFrom().getWorld().getName(), event.getFrom().clone());
  }
}
