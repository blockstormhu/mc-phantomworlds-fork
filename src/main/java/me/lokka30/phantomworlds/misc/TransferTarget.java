package me.lokka30.phantomworlds.misc;

import org.jetbrains.annotations.Nullable;

/**
 * The server a portal sends players to, written as "host" or "host:port".
 */
public final class TransferTarget {

  public static final int DEFAULT_PORT = 25565;

  private final String host;
  private final int port;

  private TransferTarget(final String host, final int port) {

    this.host = host;
    this.port = port;
  }

  /** @return null if the text is not a valid target */
  @Nullable
  public static TransferTarget parse(@Nullable final String text) {

    if(text == null) {
      return null;
    }
    final String[] parts = text.trim().split(":", -1);
    if(parts.length > 2 || parts[0].isEmpty()) {
      return null;
    }
    if(parts.length == 1) {
      return new TransferTarget(parts[0], DEFAULT_PORT);
    }
    try {
      final int port = Integer.parseInt(parts[1]);
      return (port < 1 || port > 65535)? null : new TransferTarget(parts[0], port);
    } catch(final NumberFormatException ignored) {
      return null;
    }
  }

  public String host() {

    return host;
  }

  public int port() {

    return port;
  }
}
