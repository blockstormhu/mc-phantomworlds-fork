package me.lokka30.phantomworlds.misc;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.FileVisitOption;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Iterator;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Copies, zips and deletes world folders. Every problem is thrown: a caller must be able to tell a
 * complete result from a partial one.
 */
public final class FolderFiles {

  private FolderFiles() {
  }

  /** Copies a world without the files that identify and lock the original. */
  public static void copyWorld(final Path source, final Path target) throws IOException {

    if(target.toAbsolutePath().normalize().startsWith(source.toAbsolutePath().normalize())) {
      throw new IOException("A world cannot be copied into itself: " + target);
    }
    Files.createDirectories(target);
    try(final Stream<Path> files = Files.walk(source, FileVisitOption.FOLLOW_LINKS)) {
      for(final Iterator<Path> it = files.iterator(); it.hasNext(); ) {
        final Path file = it.next();
        final Path copy = target.resolve(source.relativize(file).toString());
        if(Files.isDirectory(file)) {
          Files.createDirectories(copy);
        } else if(!isNamed(file, "session.lock") && !isIdentity(source, file)) {
          Files.copy(file, copy, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
        }
      }
    } catch(final UncheckedIOException ex) {
      throw ex.getCause();
    }
  }

  /** The zip only gets its name once it is complete. */
  public static void zip(final Path source, final Path zip) throws IOException {

    final Path partial = zip.resolveSibling(zip.getFileName() + ".part");
    try {
      try(final OutputStream out = Files.newOutputStream(partial);
          final ZipOutputStream entries = new ZipOutputStream(out);
          final Stream<Path> files = Files.walk(source, FileVisitOption.FOLLOW_LINKS)) {
        for(final Iterator<Path> it = files.iterator(); it.hasNext(); ) {
          addToZip(source, it.next(), entries);
        }
      } catch(final UncheckedIOException ex) {
        throw ex.getCause();
      }
      Files.move(partial, zip);
    } finally {
      Files.deleteIfExists(partial);
    }
  }

  private static void addToZip(final Path source, final Path file, final ZipOutputStream entries) throws IOException {

    if(isNamed(file, "session.lock")) {
      return; // locked by the server on Windows, and useless in a backup
    }
    final String inside = source.relativize(file).toString().replace('\\', '/');
    final String name = source.getFileName() + "/" + inside;
    if(Files.isDirectory(file)) {
      entries.putNextEntry(new ZipEntry(name.endsWith("/")? name : name + "/"));
    } else {
      try(final InputStream in = Files.newInputStream(file)) {
        entries.putNextEntry(new ZipEntry(name));
        final byte[] buffer = new byte[8192];
        for(int read = in.read(buffer); read != -1; read = in.read(buffer)) {
          entries.write(buffer, 0, read);
        }
      } catch(final NoSuchFileException ex) {
        return; // a loaded world: the server removed its temporary file in the meantime
      }
    }
    entries.closeEntry();
  }

  /** @return false if the folder was still changing after the longest wait */
  public static boolean waitUntilUnchanged(final Path folder, final long quietMs, final long longestMs) throws IOException {

    final long start = System.nanoTime();
    long quietSince = start;
    long before = state(folder);
    try {
      while(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - quietSince) < quietMs) {
        if(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start) >= longestMs) {
          return false;
        }
        Thread.sleep(50);
        final long now = state(folder);
        if(now != before) {
          before = now;
          quietSince = System.nanoTime();
        }
      }
      return true;
    } catch(final InterruptedException ex) {
      Thread.currentThread().interrupt();
      return false;
    }
  }

  private static long state(final Path folder) throws IOException {

    long state = 1;
    try(final Stream<Path> files = Files.walk(folder)) {
      for(final Iterator<Path> it = files.iterator(); it.hasNext(); ) {
        final File file = it.next().toFile(); // a file that is gone counts as empty, not as a problem
        state = 31 * (31 * state + file.lastModified()) + file.length();
      }
    } catch(final UncheckedIOException ex) {
      throw ex.getCause();
    }
    return state;
  }

  /** Deletes links themselves, never what they point to. */
  public static void delete(final Path folder) throws IOException {

    if(!Files.exists(folder, LinkOption.NOFOLLOW_LINKS)) {
      return;
    }
    Files.walkFileTree(folder, new SimpleFileVisitor<Path>() {
      @Override
      public FileVisitResult visitFile(final Path file, final BasicFileAttributes attributes) throws IOException {

        Files.delete(file);
        return FileVisitResult.CONTINUE;
      }

      @Override
      public FileVisitResult postVisitDirectory(final Path directory, final IOException problem) throws IOException {

        if(problem != null) {
          throw problem;
        }
        Files.delete(directory);
        return FileVisitResult.CONTINUE;
      }
    });
  }

  /** The world's unique id: uid.dat, and since 26.1 data/paper/metadata.dat. */
  private static boolean isIdentity(final Path world, final Path file) {

    return isNamed(file, "uid.dat") || world.relativize(file).equals(Paths.get("data", "paper", "metadata.dat"));
  }

  private static boolean isNamed(final Path file, final String name) {

    return file.getFileName().toString().equalsIgnoreCase(name);
  }
}
