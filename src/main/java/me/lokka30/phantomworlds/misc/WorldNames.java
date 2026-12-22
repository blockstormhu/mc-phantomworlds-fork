package me.lokka30.phantomworlds.misc;

import java.io.File;

/**
 * Decides which world names may be turned into folders. A name may contain sub folders
 * ("arenas/castle"), but it never leaves the world container.
 */
public final class WorldNames {

  private WorldNames() {
  }

  public static boolean isValid(final String name) {

    if(name == null || name.isEmpty()) {
      return false;
    }
    for(final String part : name.split("[/\\\\]", -1)) {
      if(part.trim().isEmpty() || part.equals(".") || part.equals("..")) {
        return false;
      }
    }
    for(int i = 0; i < name.length(); i++) {
      if(name.charAt(i) == ':' || Character.isISOControl(name.charAt(i))) {
        return false;
      }
    }
    return true;
  }

  /**
   * A new world must not take over a folder that holds something else, like "plugins": deleting the
   * world later would delete that too.
   */
  public static boolean isFolderFree(final File folder) {

    if(!folder.exists()) {
      return true;
    }
    final String[] content = folder.list();
    return content != null && content.length == 0;
  }

  /** The last part of a name with sub folders, usable as a file name. */
  public static String simpleName(final String name) {

    return name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);
  }
}
