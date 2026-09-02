package me.refrizor;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import me.refrizor.db.DatabaseManager;
import me.refrizor.db.migration.DatabaseMigrator;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;

public class StaffToolsPlugin extends JavaPlugin {
  private CommandRegistry commandRegistry;

  @SuppressWarnings("unused")
  private EventRegistry eventRegistry;

  private DatabaseMigrator migrator;
  private DatabaseManager databaseManager;

  @Override
  public void onEnable() {
    super.onEnable();

    commandRegistry = new CommandRegistry(this);
    getLifecycleManager()
        .registerEventHandler(
            LifecycleEvents.COMMANDS, event -> commandRegistry.registerCommands(event.registrar()));

    eventRegistry = new EventRegistry(this);

    getOrCreateDataFolder();
    saveDefaultConfig();

    databaseManager =
        new DatabaseManager(getOrCreateDataFolder().resolve("stafftools.db"), getLogger());
    migrator = new DatabaseMigrator(databaseManager, getLogger());

    try {
      databaseManager.initialize();
      migrator.migrate();
    } catch (SQLException e) {
      throw new RuntimeException("Database initialization or migration failed", e);
    }
  }

  private Path getOrCreateDataFolder() {
    Path dataFolder = getDataFolder().toPath();

    try {
      if (!Files.exists(dataFolder)) {
        Files.createDirectories(dataFolder);
        getLogger().info("Creating data directory at: " + dataFolder);
      }
    } catch (IOException e) {
      throw new IllegalStateException("Failed to create plugin data folder", e);
    }

    return dataFolder;
  }

  @Override
  public void onDisable() {
    super.onDisable();
  }
}
