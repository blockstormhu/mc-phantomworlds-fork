package me.lokka30.phantomworlds.managers;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataFileTest {

  private static final String GOOD = "worlds-to-load:\n  arena:\n    environment: NORMAL\n";
  private static final String BROKEN = "worlds-to-load:\n  arena:\n   environment: NORMAL\n     seed: 5\n";

  @TempDir
  Path folder;

  @Test
  void aBrokenFileIsNeverOverwritten() throws IOException {

    write(BROKEN);
    final DataFile data = new DataFile(null, file().toFile());
    assertThrows(IOException.class, data::load);
    data.getConfig().set("worlds-to-load.new.environment", "NORMAL");
    assertThrows(IOException.class, data::save);
    assertEquals(BROKEN, read());

    write(GOOD);
    data.load();
    data.getConfig().set("worlds-to-load.new.environment", "NORMAL");
    data.save();
    assertTrue(read().contains("arena") && read().contains("new"));
  }

  @Test
  void aReloadWithAMistakeKeepsTheWorldsInMemory() throws IOException {

    write(GOOD);
    final DataFile data = new DataFile(null, file().toFile());
    data.load();
    write(BROKEN);
    assertThrows(IOException.class, data::load);
    assertTrue(WorldEntries.contains(data.getConfig(), "arena"));
    assertThrows(IOException.class, data::save);
  }

  @Test
  void savingLeavesNoTemporaryFile() throws IOException {

    write(GOOD);
    final DataFile data = new DataFile(null, file().toFile());
    data.load();
    data.save();
    assertFalse(Files.exists(folder.resolve("data.yml.tmp")));
  }

  private Path file() {

    return folder.resolve("data.yml");
  }

  private void write(final String text) throws IOException {

    Files.write(file(), text.getBytes(StandardCharsets.UTF_8));
  }

  private String read() throws IOException {

    return new String(Files.readAllBytes(file()), StandardCharsets.UTF_8);
  }
}
