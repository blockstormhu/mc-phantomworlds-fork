package me.lokka30.phantomworlds.managers;

import me.lokka30.microlib.files.YamlConfigFile;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * data.yml. Bukkit reads a file with a mistake in it as an empty one, and the next save would then
 * overwrite every world. So while the file cannot be read, nothing is saved.
 */
public class DataFile extends YamlConfigFile {

  private final Plugin plugin;
  private YamlConfiguration config = new YamlConfiguration();
  private boolean readable = true;

  public DataFile(final Plugin plugin, final File file) {

    super(plugin, file);
    this.plugin = plugin;
  }

  @Override
  public void load() throws IOException {

    readable = false;
    if(!getConfigFile().exists()) {
      plugin.saveResource(getConfigFile().getName(), false);
    }
    final YamlConfiguration loaded = new YamlConfiguration();
    try {
      loaded.load(getConfigFile());
    } catch(final InvalidConfigurationException ex) {
      throw new IOException("There is a mistake in " + getConfigFile().getName() + ". No worlds are loaded from it and "
                            + "nothing is saved to it until it is fixed and '/pw reload' is run. " + ex.getMessage(), ex);
    }
    config = loaded;
    readable = true;
  }

  @Override
  public void save() throws IOException {

    if(!readable) {
      throw new IOException(getConfigFile().getName() + " could not be read, so it is not overwritten. Fix it and run '/pw reload'.");
    }
    final Path target = getConfigFile().toPath();
    final Path temporary = target.resolveSibling(target.getFileName() + ".tmp");
    config.save(temporary.toFile());
    try {
      Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    } catch(final AtomicMoveNotSupportedException ignored) {
      Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
    }
  }

  @Override
  public YamlConfiguration getConfig() {

    return config;
  }
}
