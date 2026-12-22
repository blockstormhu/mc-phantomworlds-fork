package me.lokka30.phantomworlds.misc;

import me.lokka30.microlib.messaging.MultiMessage;
import me.lokka30.phantomworlds.PhantomWorlds;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Sends a message from messages.yml. An existing messages.yml does not get new entries, so newer
 * messages carry their default text.
 */
public final class Messages {

  private Messages() {
  }

  /** @param placeholders name and value in turn, without the percent signs */
  public static void send(final CommandSender sender, final String key, final String fallback, final String... placeholders) {

    List<String> text = PhantomWorlds.instance().messages.getConfig().getStringList(key);
    if(text.isEmpty()) {
      text = Collections.singletonList(fallback);
    }
    final List<MultiMessage.Placeholder> values = new ArrayList<>();
    values.add(new MultiMessage.Placeholder("prefix", PhantomWorlds.instance().messages.getConfig()
            .getString("common.prefix", "&b&lPhantomWorlds: &7"), true));
    values.add(new MultiMessage.Placeholder("label", "pw", false));
    for(int i = 0; i + 1 < placeholders.length; i += 2) {
      values.add(new MultiMessage.Placeholder(placeholders[i], placeholders[i + 1], false));
    }
    new MultiMessage(text, values).send(sender);
  }
}
