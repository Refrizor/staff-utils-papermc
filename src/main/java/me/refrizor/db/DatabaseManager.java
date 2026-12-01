package me.refrizor.db;

import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Logger;

public class DatabaseManager implements AutoCloseable {
  public static final String CONNECTION_ESTABLISHED_TEXT = "Database connection established.";
  public static final String CONNECTION_FAILED_TEXT = "Failed to establish database connection.";
  public static final String CONNECTION_META_DRIVER_TEXT = "Driver:";
  private final SQLiteDataSource dataSource;
  private final Logger logger;
  private final ExecutorService executor = Executors.newSingleThreadExecutor();

  public DatabaseManager(Path databasePath, Logger logger) {
    SQLiteConfig config = new SQLiteConfig();
    config.setJournalMode(SQLiteConfig.JournalMode.WAL);
    config.setBusyTimeout(5000);

    this.logger = logger;
    this.dataSource = new SQLiteDataSource(config);
    this.dataSource.setUrl("jdbc:sqlite:" + databasePath);
  }

  public Connection getConnection() throws SQLException {
    return dataSource.getConnection();
  }

  public ExecutorService getExecutor() {
    return executor;
  }

  public void initialize() throws SQLException {
    try (Connection connection = getConnection()) {
      logger.info(DbMessageHelper.getConnectionStatus(connection.getMetaData()));
    }
  }

  @Override
  public void close() {
    executor.shutdown();
    try {
      if (!executor.awaitTermination(30, java.util.concurrent.TimeUnit.SECONDS)) {
        logger.severe("Database tasks did not finish within 30 seconds during shutdown.");
        executor.shutdownNow();
      }
    } catch (InterruptedException e) {
      executor.shutdownNow();
      Thread.currentThread().interrupt();
    }
  }

  public static class DbMessageHelper {
    public static String getConnectionStatus(DatabaseMetaData databaseMetaData)
        throws SQLException {
      return "%s %s %s (%s)"
          .formatted(
              CONNECTION_ESTABLISHED_TEXT,
              CONNECTION_META_DRIVER_TEXT,
              databaseMetaData.getDriverName(),
              databaseMetaData.getDriverVersion());
    }
  }
}
