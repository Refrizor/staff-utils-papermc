package me.refrizor;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import me.refrizor.bootstrap.DIContainer;
import me.refrizor.commands.CommandRegistry;
import me.refrizor.db.DatabaseManager;
import me.refrizor.db.audit.AuditLogRepository;
import me.refrizor.db.DatabaseMigrator;
import me.refrizor.developer.DeveloperFlag;
import me.refrizor.developer.DeveloperOptions;
import me.refrizor.events.EventRegistry;
import me.refrizor.messages.MessageService;
import org.bukkit.configuration.InvalidConfigurationException;
import me.refrizor.player.StaffPlayerCache;
import me.refrizor.player.StaffPlayerRepository;
import me.refrizor.player.StaffPlayerService;
import me.refrizor.vanish.VanishedPlayerRepository;
import me.refrizor.vanish.VanishService;
import me.refrizor.vanish.VanishVisibility;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.UUID;

public class StaffToolsPlugin extends JavaPlugin {
  private final DeveloperOptions developerOptions = new DeveloperOptions();
  private DIContainer diContainer;
  private CommandRegistry commandRegistry;

  @SuppressWarnings("unused")
  private EventRegistry eventRegistry;

  private DatabaseMigrator migrator;
  private DatabaseManager databaseManager;
  private VanishVisibility vanishVisibility;

  @Override
  public void onEnable() {
    super.onEnable();

    getOrCreateDataFolder();
    saveDefaultConfig();

    // Factory reset logic from sufficient flag
    if (getConfig().getStringList("developer.flags").contains("FORCE_FACTORY_NEW_ON_BOOT")) {
      handleFactoryReset();

      saveDefaultConfig();
      reloadConfig();
    }

    MessageService messages;
    try {
      messages = new MessageService(getOrCreateDataFolder().resolve("messages.yml"), getLogger());
    } catch (IOException | InvalidConfigurationException e) {
      throw new IllegalStateException("Unable to load messages.yml", e);
    }

    developerOptions.loadOptions(getConfig(), getLogger());
    databaseManager =
        new DatabaseManager(getOrCreateDataFolder().resolve("stafftools.db"), getLogger());
    migrator = new DatabaseMigrator(databaseManager, getLogger());

    // DI
    try {
      databaseManager.initialize();
      migrator.migrate();

      diContainer =
          new DIContainer(
              databaseManager,
              new StaffPlayerService(
                  new StaffPlayerRepository(databaseManager), new StaffPlayerCache()),
              new AuditLogRepository(databaseManager),
              new VanishService(
                  new VanishedPlayerRepository(databaseManager), this::refreshVanishVisibility),
              messages);
    } catch (SQLException e) {
      throw new RuntimeException("Database initialization or migrations failed", e);
    }

    // Commands & events
    commandRegistry = new CommandRegistry(this, diContainer);
    getLifecycleManager()
        .registerEventHandler(
            LifecycleEvents.COMMANDS, event -> commandRegistry.registerCommands(event.registrar()));

    eventRegistry = new EventRegistry(this);
    vanishVisibility = new VanishVisibility(this, diContainer.getVanishService());
    getServer().getPluginManager().registerEvents(vanishVisibility, this);
    vanishVisibility.refreshAll();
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

  private boolean isFactoryResetEnabled() {
    return developerOptions.hasFlag(DeveloperFlag.FORCE_FACTORY_NEW_ON_BOOT);
  }

  private void handleFactoryReset() {
    Path dataFolder = getDataFolder().toPath();

    try {
      Files.deleteIfExists(dataFolder.resolve("config.yml"));

      Files.deleteIfExists(dataFolder.resolve("stafftools.db"));
      Files.deleteIfExists(dataFolder.resolve("stafftools.db-wal"));
      Files.deleteIfExists(dataFolder.resolve("stafftools.db-shm"));

      getLogger().warning("Factory reset completed.");
    } catch (IOException e) {
      getLogger().severe("Failed to perform factory reset: " + e.getMessage());
    }
  }

  @Override
  public void onDisable() {
    if (databaseManager != null) databaseManager.close();
    if (vanishVisibility != null) vanishVisibility.restoreAll();
    super.onDisable();
  }

  // Refresh vanish visibility on main thread
  private void refreshVanishVisibility(UUID playerId) {
    if (isEnabled()) {
      getServer()
          .getScheduler()
          .runTask(
              this,
              () -> {
                var player = getServer().getPlayer(playerId);
                if (player != null) vanishVisibility.refresh(player);
              });
    }
  }
}
