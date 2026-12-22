package me.lokka30.phantomworlds.listeners.player;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerMemoryListenerTest {

  @Test
  void onlyPlacesInTheUnloadedWorldAreForgotten() {

    final String key = new UUID(1L, 2L) + "-maps/my-world";
    assertTrue(PlayerMemoryListener.isForWorld(key, "maps/my-world"));
    assertFalse(PlayerMemoryListener.isForWorld(key, "world"));
    assertFalse(PlayerMemoryListener.isForWorld(key, "my-world"));
    assertFalse(PlayerMemoryListener.isForWorld("short", "world"));
  }
}
