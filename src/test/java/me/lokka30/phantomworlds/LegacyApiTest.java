package me.lokka30.phantomworlds;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The plugin is compiled against a newer API, so the compiler does not notice a call that a 1.8
 * server does not have. This compares every Bukkit class, method and field used with Spigot 1.8.8.
 */
class LegacyApiTest {

  /** Missing on 1.8, and each one is caught or only reached on newer servers. */
  private static final Set<String> HANDLED = new TreeSet<>(Arrays.asList(
          "VersionCompatibility: org/bukkit/NamespacedKey",
          "VersionCompatibility: org/bukkit/NamespacedKey.fromString(Ljava/lang/String;)Lorg/bukkit/NamespacedKey;",
          "VersionCompatibility: org/bukkit/World.isHardcore()Z",
          "VersionCompatibility: org/bukkit/World.setHardcore(Z)V",
          "VersionCompatibility: org/bukkit/potion/PotionEffectType.getByKey(Lorg/bukkit/NamespacedKey;)Lorg/bukkit/potion/PotionEffectType;",
          "VersionCompatibility: org/bukkit/potion/PotionEffectType.getKey()Lorg/bukkit/NamespacedKey;",
          "SetSpawnCommand: org/bukkit/World.setSpawnLocation(Lorg/bukkit/Location;)Z",
          "PhantomWorld: org/bukkit/WorldCreator.hardcore(Z)Lorg/bukkit/WorldCreator;",
          "PlayerPortalListener: org/bukkit/entity/Player.transfer(Ljava/lang/String;I)V"
  ));

  @Test
  void everyBukkitCallExistsOnSpigot188() throws IOException {

    final Map<String, ClassInfo> api = new HashMap<>();
    try(final JarFile jar = new JarFile(Paths.get("target", "legacy-api", "spigot-api-1.8.8.jar").toFile())) {
      for(final Iterator<JarEntry> it = jar.stream().iterator(); it.hasNext(); ) {
        final JarEntry entry = it.next();
        if(entry.getName().endsWith(".class")) {
          try(final InputStream in = jar.getInputStream(entry)) {
            final ClassInfo info = new ClassInfo(in);
            api.put(info.name, info);
          }
        }
      }
    }
    assertTrue(api.containsKey("org/bukkit/World"));

    final Set<String> missing = new TreeSet<>();
    int checked = 0;
    final List<Path> classes = new ArrayList<>();
    try(final Stream<Path> files = Files.walk(Paths.get("target", "classes"))) {
      files.filter(file->file.toString().endsWith(".class")).forEach(classes::add);
    }
    for(final Path file : classes) {
      final ClassInfo own = new ClassInfo(new ByteArrayInputStream(Files.readAllBytes(file)));
      for(final String[] use : own.uses) {
        if(!use[0].startsWith("org/bukkit/")) {
          continue;
        }
        checked++;
        final String member = use[1];
        if(member == null? !api.containsKey(use[0]) : !exists(api, use[0], member)) {
          missing.add(own.name.substring(own.name.lastIndexOf('/') + 1) + ": " + use[0] + (member == null? "" : "." + member));
        }
      }
    }
    assertTrue(checked > 300, "only " + checked + " calls were checked");
    assertEquals(HANDLED, missing);
  }

  private static boolean exists(final Map<String, ClassInfo> api, final String type, final String member) {

    if(type.startsWith("java/")) {
      try {
        return Arrays.stream(Class.forName(type.replace('/', '.')).getMethods()).anyMatch(method->member.startsWith(method.getName() + "("));
      } catch(final ClassNotFoundException ex) {
        throw new IllegalStateException(ex);
      }
    }
    final ClassInfo info = api.get(type);
    if(info == null) {
      return false;
    }
    return info.members.contains(member) || info.parents.stream().anyMatch(parent->exists(api, parent, member));
  }

  /** The parts of a class file that are needed here. */
  private static final class ClassInfo {

    private final String name;
    private final List<String> parents = new ArrayList<>();
    private final Set<String> members = new HashSet<>();
    private final List<String[]> uses = new ArrayList<>();

    private ClassInfo(final InputStream stream) throws IOException {

      final DataInputStream in = new DataInputStream(stream);
      in.readInt();
      in.readInt();
      final int count = in.readUnsignedShort();
      final int[] tags = new int[count];
      final int[][] refs = new int[count][];
      final String[] text = new String[count];
      for(int i = 1; i < count; i++) {
        tags[i] = in.readUnsignedByte();
        switch(tags[i]) {
          case 1:
            text[i] = in.readUTF();
            break;
          case 7: case 8: case 16: case 19: case 20:
            refs[i] = new int[]{ in.readUnsignedShort() };
            break;
          case 15:
            in.readUnsignedByte();
            in.readUnsignedShort();
            break;
          case 5: case 6:
            in.readLong();
            i++;
            break;
          case 3: case 4:
            in.readInt();
            break;
          default: // 9 to 12, 17 and 18: two references
            refs[i] = new int[]{ in.readUnsignedShort(), in.readUnsignedShort() };
        }
      }
      in.readUnsignedShort();
      name = text[refs[in.readUnsignedShort()][0]];
      final int parent = in.readUnsignedShort();
      if(parent != 0) {
        parents.add(text[refs[parent][0]]);
      }
      for(int i = in.readUnsignedShort(); i > 0; i--) {
        parents.add(text[refs[in.readUnsignedShort()][0]]);
      }
      for(int kind = 0; kind < 2; kind++) { // fields, then methods
        for(int i = in.readUnsignedShort(); i > 0; i--) {
          in.readUnsignedShort();
          final String member = text[in.readUnsignedShort()];
          members.add(member + (kind == 0? " " : "") + text[in.readUnsignedShort()]);
          for(int a = in.readUnsignedShort(); a > 0; a--) {
            in.readUnsignedShort();
            in.readFully(new byte[in.readInt()]);
          }
        }
      }
      for(int i = 1; i < count; i++) {
        if(tags[i] == 7) {
          uses.add(new String[]{ text[refs[i][0]], null });
        } else if(tags[i] >= 9 && tags[i] <= 11) {
          final int[] signature = refs[refs[i][1]];
          uses.add(new String[]{ text[refs[refs[i][0]][0]], text[signature[0]] + (tags[i] == 9? " " : "") + text[signature[1]] });
        }
      }
    }
  }
}
