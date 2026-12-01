package me.refrizor.db;

import me.refrizor.db.migrations.InitialSchemaMigration;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.logging.Logger;

public class DatabaseMigrator {
  private final DatabaseManager databaseManager;
  private final Logger logger;
  private final List<Migration> migrations;

  public DatabaseMigrator(DatabaseManager databaseManager, Logger logger) {
    this(databaseManager, logger, registeredMigrations());
  }

  // Runner constructor
  DatabaseMigrator(DatabaseManager databaseManager, Logger logger, List<Migration> migrations) {
    this.migrations = migrations.stream().sorted(Comparator.comparingInt(Migration::version)).toList();
    var versions = new java.util.HashSet<Integer>();
    var names = new java.util.HashSet<String>();
    for (Migration migration : this.migrations) {
      if (migration.version() <= 0 || !versions.add(migration.version())) {
        throw new IllegalArgumentException("Migration versions must be positive and unique");
      }
      if (migration.name() == null || migration.name().isBlank() || !names.add(migration.name())) {
        throw new IllegalArgumentException("Migration names must be nonblank and unique");
      }
    }
    this.databaseManager = databaseManager;
    this.logger = logger;
  }

  static List<Migration> registeredMigrations() {
    return List.of(new InitialSchemaMigration());
  }

  public void migrate() throws SQLException {
    try (Connection connection = databaseManager.getConnection()) {
      createMigrationTable(connection);

      int currentVersion = getCurrentVersion(connection);

      for (Migration migration : migrations) {
        if (migration.version() <= currentVersion) {
          continue;
        }

        applyMigration(connection, migration);
        logger.info(
            "Applied migrations: " + migration.name() + " (version " + migration.version() + ")");
      }
    }
  }

  private void createMigrationTable(Connection connection) throws SQLException {
    try (Statement statement = connection.createStatement()) {
      statement.executeUpdate(
          """
          CREATE TABLE IF NOT EXISTS schema_migrations (
              version INTEGER PRIMARY KEY,
              name TEXT NOT NULL,
              applied_at INTEGER NOT NULL
          )
          """);
    }
  }

  private int getCurrentVersion(Connection connection) throws SQLException {
    try (Statement statement = connection.createStatement();
        ResultSet resultSet =
            statement.executeQuery(
                """
             SELECT COALESCE(MAX(version), 0)
             FROM schema_migrations
             """)) {

      return resultSet.next() ? resultSet.getInt(1) : 0;
    }
  }

  private void applyMigration(Connection connection, Migration migration) throws SQLException {

    try {
      connection.setAutoCommit(false);

      migration.apply(connection);
      recordMigration(connection, migration);

      connection.commit();

    } catch (SQLException | RuntimeException e) {
      try {
        connection.rollback();
      } catch (SQLException rollbackException) {
        e.addSuppressed(rollbackException);
      }

      throw e;

    } finally {
      connection.setAutoCommit(true);
    }
  }

  private void recordMigration(Connection connection, Migration migration) throws SQLException {

    try (PreparedStatement statement =
        connection.prepareStatement(
            """
        INSERT INTO schema_migrations (version, name, applied_at)
        VALUES (?, ?, ?)
        """)) {

      statement.setInt(1, migration.version());
      statement.setString(2, migration.name());
      statement.setLong(3, Instant.now().getEpochSecond());

      statement.executeUpdate();
    }
  }
}
