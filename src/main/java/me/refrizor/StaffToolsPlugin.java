package me.refrizor;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import me.refrizor.db.DatabaseManager;
import me.refrizor.db.audit.AuditLogRepository;
import me.refrizor.db.migration.DatabaseMigrator;
import me.refrizor.developer.DeveloperFlag;
import me.refrizor.developer.DeveloperOptions;
import me.refrizor.staff.StaffPlayerCache;
import me.refrizor.staff.StaffPlayerRepository;
import me.refrizor.staff.StaffPlayerService;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;

public class StaffToolsPlugin extends JavaPlugin {
  private final DeveloperOptions developerOptions = new DeveloperOptions();
  private DIContainer diContainer;
  private CommandRegistry commandRegistry;

  @SuppressWarnings("unused")
  private EventRegistry eventRegistry;

  private DatabaseMigrator migrator;
  private DatabaseManager databaseManager;

  @Override
  public void onEnable() {
    super.onEnable();

    developerOptions.loadOptions(getConfig(), getLogger());
    handleFactoryReset();

    databaseManager =
        new DatabaseManager(getOrCreateDataFolder().resolve("stafftools.db"), getLogger());
    migrator = new DatabaseMigrator(databaseManager, getLogger());

    diContainer =
        new DIContainer(
            databaseManager,
            new StaffPlayerService(
                new StaffPlayerRepository(databaseManager), new StaffPlayerCache()),
            new AuditLogRepository(databaseManager));

    commandRegistry = new CommandRegistry(this, diContainer);
    getLifecycleManager()
        .registerEventHandler(
            LifecycleEvents.COMMANDS, event -> commandRegistry.registerCommands(event.registrar()));

    eventRegistry = new EventRegistry(this);

    getOrCreateDataFolder();
    saveDefaultConfig();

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

  private void handleFactoryReset() {
    if (developerOptions.hasFlag(DeveloperFlag.FORCE_FACTORY_NEW_ON_BOOT)) {
      try {
        Files.deleteIfExists(getDataPath().resolve("config.yml"));

        if (databaseManager != null) {
          throw new IllegalStateException(
              "Database Manager should be inactive before deleting the database file.");
        }

        Files.deleteIfExists(getDataPath().resolve("stafftools.db"));

        getLogger().warning("[Factory Reset] Config and database deleted.");
      } catch (IOException e) {
        throw new RuntimeException(e);
      }
    }
  }

  @Override
  public void onDisable() {
    super.onDisable();
  }
}
