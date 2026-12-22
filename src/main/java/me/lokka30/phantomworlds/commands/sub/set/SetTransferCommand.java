package me.lokka30.phantomworlds.commands.sub.set;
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
import me.lokka30.phantomworlds.misc.TransferTarget;
import me.lokka30.phantomworlds.misc.Utils;
import org.bukkit.PortalType;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;

/**
 * SetTransferCommand
 *
 * @author creatorfromhell
 * @since 2.0.5.0
 */
public class SetTransferCommand {

  public static void onCommand(final CommandSender sender, final World world, final PortalType portal, final String ip) {

    if(!Utils.checkWorld(sender, "command.phantomworlds.subcommands.settransfer.usage", world)) {
      return;
    }

    if(TransferTarget.parse(ip) == null) {
      Messages.send(sender, "command.phantomworlds.subcommands.settransfer.usage",
                    "%prefix% Invalid usage, try '&b/%label% set transfer <world> <portal type> <ip:port>&7'.");
      return;
    }

    final String type = (portal.equals(PortalType.ENDER))? "endtransfer" : "nethertransfer";

    final World finalWorld = (world == null)? ((Player)sender).getWorld() : world;
    if(!Utils.checkManaged(sender, finalWorld)) {
      return;
    }

    final String cfgPath = "worlds-to-load." + finalWorld.getName();
    PhantomWorlds.instance().data.getConfig().set(cfgPath + "." + type, ip);

    if(!Utils.saveData(sender)) {
      return;
    }

    (new MultiMessage(
            PhantomWorlds.instance().messages.getConfig()
                    .getStringList("command.phantomworlds.subcommands.settransfer.success"), Arrays.asList(
            new MultiMessage.Placeholder("prefix",
                                         PhantomWorlds.instance().messages.getConfig().getString("common.prefix", "&b&lPhantomWorlds: &7"),
                                         true),
            new MultiMessage.Placeholder("world", finalWorld.getName(), false),
            new MultiMessage.Placeholder("portal", portal.name(), false),
            new MultiMessage.Placeholder("transfer", ip, false)
                                                                                                          ))).send(sender);
  }
}