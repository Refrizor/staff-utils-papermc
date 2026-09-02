package me.refrizor.db;

import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Logger;

public class DatabaseManager {
  private final SQLiteDataSource dataSource;
  private final Logger logger;
  private final ExecutorService executor =
    Executors.newSingleThreadExecutor();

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
    Connection connection = getConnection();
    if (!connection.isClosed()) {
      logger.info(
          "Database connection established. Driver: "
              + connection.getMetaData().getDriverVersion());
    } else {
      logger.warning("Database connection could not be established.");
    }
  }
}
