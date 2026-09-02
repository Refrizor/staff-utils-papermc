package me.refrizor.developer;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.*;
import java.util.logging.Logger;

public class DeveloperOptions {
  private final Set<DeveloperFlag> developerFlags;

  public DeveloperOptions() {
    developerFlags = EnumSet.noneOf(DeveloperFlag.class);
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
    developerFlags.clear();

    for (String flag : config.getStringList("developer.flags")) {
      try {
        DeveloperFlag option = DeveloperFlag.valueOf(flag);
        developerFlags.add(option);
        logger.info("Developer flag loaded: " + option);
      } catch (IllegalArgumentException e) {
        logger.warning("Unknown developer flag: " + flag);
      }
    }
  }

  public boolean hasFlag(DeveloperFlag option) {
    return developerFlags.contains(option);
  }
}
