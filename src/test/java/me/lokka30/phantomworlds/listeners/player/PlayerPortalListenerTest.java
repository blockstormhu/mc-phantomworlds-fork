package me.lokka30.phantomworlds.listeners.player;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerPortalListenerTest {

  private final World overworld = world("world");
  private final World nether = world("world_nether");
  private final World arena = world("arena");
  private final YamlConfiguration data = new YamlConfiguration();
  private final List<String> warnings = new ArrayList<>();

  @Test
  void aMissingPortalWorldDoesNotOpenAWhitelistedOne() {

    data.set("worlds-to-load.world.nether", "deleted-world");
    final PlayerPortalEvent event = portal();
    assertTrue(event.isCancelled());
    assertEquals(nether, event.getTo().getWorld());
    assertEquals(1, warnings.size());
  }

  @Test
  void aWrongTransferTargetDoesNotOpenAWhitelistedWorld() {

    data.set("worlds-to-load.world.nethertransfer", "host:port");
    assertTrue(portal().isCancelled());
    assertEquals(1, warnings.size());
  }

  @Test
  void aConfiguredWorldIsTheOneThatIsChecked() {

    data.set("worlds-to-load.world.nether", "arena");
    final PlayerPortalEvent event = portal();
    assertFalse(event.isCancelled());
    assertEquals(arena, event.getTo().getWorld());
    assertTrue(warnings.isEmpty());
  }

  /** Goes through a nether portal; everybody may enter every world except the nether. */
  private PlayerPortalEvent portal() {

    final PlayerPortalEvent event = new PlayerPortalEvent(proxy(Player.class, "player"), new Location(overworld, 0, 64, 0),
                                                          new Location(nether, 0, 64, 0), TeleportCause.NETHER_PORTAL);
    PlayerPortalListener.redirect(event, data, name->name.equals("arena")? arena : null,
                                  (player, world)->!world.equals(nether), warnings::add);
    return event;
  }

  private static World world(final String name) {

    return proxy(World.class, name);
  }

  private static <T> T proxy(final Class<T> type, final String name) {

    return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{ type }, (self, method, arguments)->{
      switch(method.getName()) {
        case "getName":
        case "toString":
          return name;
        case "equals":
          return self == arguments[0];
        case "hashCode":
          return name.hashCode();
        default:
          throw new UnsupportedOperationException(method.getName());
      }
    }));
  }
}
