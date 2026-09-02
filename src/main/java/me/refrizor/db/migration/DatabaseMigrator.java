package me.refrizor.db.migration;

import me.refrizor.db.DatabaseManager;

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
  private final List<Migration> migrations =
      List.of(new InitialSchemaMigration(), new Migration002DevStuff());

  public DatabaseMigrator(DatabaseManager databaseManager, Logger logger) {
    this.databaseManager = databaseManager;
    this.logger = logger;
  }

  public void migrate() throws SQLException {
    try (Connection connection = databaseManager.getConnection()) {
      createMigrationTable(connection);

      int currentVersion = getCurrentVersion(connection);

      List<Migration> orderedMigrations =
          migrations.stream().sorted(Comparator.comparingInt(Migration::version)).toList();

      for (Migration migration : orderedMigrations) {
        if (migration.version() <= currentVersion) {
          continue;
        }

        applyMigration(connection, migration);
        logger.info(
            "Applied migration: " + migration.name() + " (version " + migration.version() + ")");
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

    } catch (SQLException e) {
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
