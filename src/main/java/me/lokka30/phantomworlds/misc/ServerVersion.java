package me.lokka30.phantomworlds.misc;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Compares Bukkit versions such as "1.8.8-R0.1-SNAPSHOT" or "26.1.2.build.5-stable" by number.
 */
public final class ServerVersion {

  private static final Pattern NUMBERS = Pattern.compile("^(\\d+)\\.(\\d+)(?:\\.(\\d+))?");

  private ServerVersion() {
  }

  /** An unknown format counts as a new server. */
  public static boolean isBefore(final String bukkitVersion, final int major, final int minor, final int patch) {

    final Matcher matcher = NUMBERS.matcher(bukkitVersion);
    if(!matcher.find()) {
      return false;
    }
    final int[] actual = {
            Integer.parseInt(matcher.group(1)),
            Integer.parseInt(matcher.group(2)),
            (matcher.group(3) == null)? 0 : Integer.parseInt(matcher.group(3))
    };
    final int[] wanted = { major, minor, patch };
    for(int i = 0; i < wanted.length; i++) {
      if(actual[i] != wanted[i]) {
        return actual[i] < wanted[i];
      }
    }
    return false;
  }
}
