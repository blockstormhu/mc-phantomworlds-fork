package me.lokka30.phantomworlds.managers;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldEntriesTest {

  private final YamlConfiguration data = new YamlConfiguration();

  @Test
  void worldsWithDotsAreFoundAgain() throws InvalidConfigurationException {

    add("my");
    add("my.world");
    add("1.8.arena");
    add("maps/castle");
    data.set("worlds-to-load.my.spawn.x", 1.5);
    data.set("worlds-to-load.my.effects.speed.duration", -1);
    data.set("worlds-to-load.my.alias.lobby", true);
    reload();
    assertEquals(new TreeSet<>(Arrays.asList("my", "my.world", "1.8.arena", "maps/castle")), new TreeSet<>(WorldEntries.names(data)));
    assertTrue(WorldEntries.contains(data, "my.world"));
    assertFalse(WorldEntries.contains(data, "1"));
    assertFalse(WorldEntries.contains(data, "my.spawn"));
  }

  @Test
  void removingAWorldKeepsItsNeighbours() {

    add("my");
    add("my.world");
    WorldEntries.remove(data, "my");
    assertEquals(Collections.singletonList("my.world"), WorldEntries.names(data));
    WorldEntries.remove(data, "my.world");
    assertTrue(WorldEntries.names(data).isEmpty());
    WorldEntries.remove(data, "never-there");
  }

  @Test
  void aSettingThisVersionDoesNotKnowIsNotAWorld() {

    add("world2");
    data.set("worlds-to-load.world2.gamerules.doFireTick", false);
    assertEquals(Collections.singletonList("world2"), WorldEntries.names(data));
  }

  @Test
  void noWorldsAtAll() {

    assertTrue(WorldEntries.names(data).isEmpty());
  }

  @Test
  void onlyTheWorldsTheServerLoadsAreSkipped() {

    for(final String name : Arrays.asList("world", "World", "world_nether", "world_the_end")) {
      assertTrue(WorldManager.isServerWorld(name, "world"), name);
    }
    for(final String name : Arrays.asList("world_friends", "world_legends", "world2_nether", "worldend")) {
      assertFalse(WorldManager.isServerWorld(name, "world"), name);
    }
  }

  private void add(final String world) {

    data.set("worlds-to-load." + world + ".environment", "NORMAL");
  }

  private void reload() throws InvalidConfigurationException {

    data.loadFromString(data.saveToString());
  }

  @Test
  void aNameMustNotOverwriteTheSettingsOfAnotherWorld() {

    assertTrue(WorldEntries.isTaken("lobby.spawn"));
    assertTrue(WorldEntries.isTaken("lobby.environment"));
    assertTrue(WorldEntries.isTaken("lobby..x"));
    assertFalse(WorldEntries.isTaken("spawn"));
    assertFalse(WorldEntries.isTaken("my.world"));
    assertFalse(WorldEntries.isTaken("maps/spawn"));
  }
}
