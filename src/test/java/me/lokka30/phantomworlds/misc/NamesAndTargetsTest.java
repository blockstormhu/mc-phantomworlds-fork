package me.lokka30.phantomworlds.misc;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NamesAndTargetsTest {

  @ParameterizedTest
  @ValueSource(strings = { "world", "my.world", "World 2", "bedwars_mapok/Castle", "a/b/c", "..world", "világ" })
  void usableNames(final String name) {

    assertTrue(WorldNames.isValid(name));
  }

  @ParameterizedTest
  @ValueSource(strings = { "", " ", ".", "..", "../other", "a/../../b", "a\\..\\b", "/etc", "a//b", "a/", "C:\\x", "a:b", "a\nb", "a\u0000b" })
  void namesThatLeaveTheServerFolderOrBreakIt(final String name) {

    assertFalse(WorldNames.isValid(name));
  }

  @Test
  void aNewWorldNeverTakesOverAFolderInUse(@TempDir final Path container) throws IOException {

    Files.createDirectories(container.resolve("plugins"));
    assertTrue(WorldNames.isFolderFree(new File(container.toFile(), "new")));
    assertTrue(WorldNames.isFolderFree(new File(container.toFile(), "plugins")));
    Files.createFile(container.resolve("plugins").resolve("Some.jar"));
    assertFalse(WorldNames.isFolderFree(new File(container.toFile(), "plugins")));
    assertFalse(WorldNames.isFolderFree(new File(container.toFile(), "plugins" + File.separator + "Some.jar")));
  }

  @Test
  void since261AWorldIsAFolderInsideTheDefaultWorld() {

    assertEquals(new File("lobby/dimensions/minecraft/sub/my_world"), WorldFolders.modernFolder(new File("."), "lobby", "sub/My World").toPath().normalize().toFile());
  }

  @Test
  void theLastPartIsUsedForFileNames() {

    assertEquals("Castle", WorldNames.simpleName("bedwars_mapok/Castle"));
    assertEquals("world", WorldNames.simpleName("world"));
  }

  @Test
  void transferTargets() {

    final TransferTarget plain = TransferTarget.parse("play.example.com");
    assertNotNull(plain);
    assertEquals(25565, plain.port());
    final TransferTarget withPort = TransferTarget.parse("play.example.com:25577");
    assertNotNull(withPort);
    assertEquals("play.example.com", withPort.host());
    assertEquals(25577, withPort.port());
  }

  @ParameterizedTest
  @ValueSource(strings = { "", ":25565", "host:", "host:abc", "host:0", "host:65536", "host:1:2" })
  void brokenTransferTargets(final String text) {

    assertNull(TransferTarget.parse(text));
  }
}
