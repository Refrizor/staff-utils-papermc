package me.refrizor.developer;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;

public class DeveloperOptions {
  private final List<DeveloperFlag> developerFlags;

  public DeveloperOptions() {
    developerFlags = new ArrayList<>();
  }

  public DeveloperOptions setOptions(DeveloperFlag... options) {
    developerFlags.clear();
    developerFlags.addAll(Arrays.stream(options).toList());
    return this;
  }

  public DeveloperOptions addOption(DeveloperFlag option) {
    developerFlags.add(option);
    return this;
  }

  public DeveloperOptions removeOption(DeveloperFlag option) {
    developerFlags.remove(option);
    return this;
  }

  public void loadOptions(FileConfiguration config, Logger logger) {
    List<String> flags = config.getStringList("developer.flags");

    for (String flag : flags) {
      try {
        DeveloperFlag option = DeveloperFlag.valueOf(flag);
        addOption(option);
        logger.info("Developer flag loaded: " + option);

      } catch (IllegalArgumentException e) {
        logger.warning("Unknown flag: " + flag);
      }
    }
  }

  public boolean hasFlag(DeveloperFlag option) {
    return developerFlags.contains(option);
  }
}
