package me.lokka30.phantomworlds.misc;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class FolderFilesTest {

  @TempDir
  Path temp;
  private Path world;
  private Path region;

  @BeforeEach
  void createWorld() throws IOException {

    world = Files.createDirectory(temp.resolve(".world"));
    region = Files.createDirectory(world.resolve("region")).resolve("r.0.0.mca");
    Files.write(region, new byte[]{ 1, 2, 3 });
    Files.write(world.resolve("level.dat"), new byte[]{ 4 });
    Files.write(world.resolve("uid.dat"), new byte[]{ 5 });
    Files.write(world.resolve("session.lock"), new byte[]{ 6 });
  }

  @Test
  void aCopyLeavesOutTheIdentityOfTheOriginal() throws IOException {

    final Path paper = Files.createDirectories(world.resolve("data").resolve("paper"));
    Files.createFile(paper.resolve("metadata.dat"));
    Files.createFile(paper.resolve("level_overrides.dat"));
    final Path copy = temp.resolve("copies").resolve("uid.dat-world");
    FolderFiles.copyWorld(world, copy);
    assertEquals(new TreeSet<>(Arrays.asList("data", "level.dat", "region")), list(copy));
    assertEquals(new TreeSet<>(Collections.singletonList("level_overrides.dat")), list(copy.resolve("data").resolve("paper")));
    assertArrayEquals(new byte[]{ 1, 2, 3 }, Files.readAllBytes(copy.resolve("region").resolve("r.0.0.mca")));
  }

  @Test
  void aFileThatCannotBeReadFailsTheCopyAndTheZip() throws IOException {

    makeUnreadable();
    assertThrows(IOException.class, ()->FolderFiles.copyWorld(world, temp.resolve("copy")));
    final Path zip = temp.resolve("world.zip");
    assertThrows(IOException.class, ()->FolderFiles.zip(world, zip));
    assertFalse(Files.exists(zip));
    assertFalse(Files.exists(temp.resolve("world.zip.part")));
  }

  @Test
  void aWorldIsNotCopiedIntoItself() {

    assertThrows(IOException.class, ()->FolderFiles.copyWorld(world, world.resolve("copy")));
  }

  @Test
  void theZipHoldsEveryFileExceptTheLock() throws IOException {

    final Path zip = temp.resolve("world.zip");
    FolderFiles.zip(world, zip);
    try(final ZipFile file = new ZipFile(zip.toFile())) {
      final TreeSet<String> names = file.stream().map(ZipEntry::getName).collect(Collectors.toCollection(TreeSet::new));
      assertEquals(new TreeSet<>(Arrays.asList(".world/", ".world/level.dat", ".world/region/", ".world/region/r.0.0.mca", ".world/uid.dat")), names);
      assertEquals(3, file.getEntry(".world/region/r.0.0.mca").getSize());
    }
  }

  @Test
  void deletingAWorldKeepsWhatItsLinksPointTo() throws IOException {

    final Path outside = Files.createDirectory(temp.resolve("outside"));
    Files.createFile(outside.resolve("important.txt"));
    Files.createSymbolicLink(world.resolve("link"), outside);
    FolderFiles.delete(world);
    assertFalse(Files.exists(world));
    assertEquals(new TreeSet<>(Collections.singletonList("important.txt")), list(outside));
    FolderFiles.delete(world); // nothing left to do
  }

  @Test
  void theZipFollowsLinksSoNothingIsMissing() throws IOException {

    final Path outside = Files.createDirectory(temp.resolve("outside"));
    Files.createFile(outside.resolve("r.1.1.mca"));
    Files.createSymbolicLink(world.resolve("DIM1"), outside);
    final Path zip = temp.resolve("world.zip");
    FolderFiles.zip(world, zip);
    try(final ZipFile file = new ZipFile(zip.toFile())) {
      assertTrue(file.stream().anyMatch(entry->entry.getName().equals(".world/DIM1/r.1.1.mca")));
    }
  }

  @Test
  void aWorldInsideAnotherOneIsFound() throws IOException {

    assertNull(WorldFolders.levelInside(world));
    final Path inner = Files.createDirectories(world.resolve("maps").resolve("inner"));
    assertTrue(WorldFolders.isInsideWorld(inner.toFile(), temp.toFile()));
    assertFalse(WorldFolders.isInsideWorld(world.toFile(), temp.toFile()));
    Files.createFile(inner.resolve("level.dat"));
    assertEquals(Paths.get("maps", "inner").toString(), WorldFolders.levelInside(world));
  }

  @Test
  void itWaitsUntilTheServerStopsWriting() throws Exception {

    assertTrue(FolderFiles.waitUntilUnchanged(world, 50, 5_000));
    final AtomicBoolean finished = new AtomicBoolean();
    final Thread server = new Thread(()->{
      try {
        for(int i = 0; i < 10; i++) {
          Files.write(region, new byte[10 + i]);
          Thread.sleep(40);
        }
        finished.set(true);
      } catch(final IOException | InterruptedException ex) {
        throw new IllegalStateException(ex);
      }
    });
    server.start();
    final boolean gaveUpEarly = !FolderFiles.waitUntilUnchanged(world, 1_000, 60);
    final boolean quiet = FolderFiles.waitUntilUnchanged(world, 1_000, 30_000);
    assertTrue(gaveUpEarly && quiet && finished.get());
    server.join();
  }

  private void makeUnreadable() {

    assertTrue(region.toFile().setReadable(false, false));
    assumeFalse(Files.isReadable(region), "runs as root, which can read everything");
  }

  private static TreeSet<String> list(final Path folder) throws IOException {

    try(final Stream<Path> files = Files.list(folder)) {
      return files.map(file->file.getFileName().toString()).collect(Collectors.toCollection(TreeSet::new));
    }
  }
}
