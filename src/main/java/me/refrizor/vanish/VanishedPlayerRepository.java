package me.refrizor.vanish;

import me.refrizor.db.DatabaseManager;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executor;

/** SQL operations owned by the vanish feature. Called by VanishService on the database executor. */
public final class VanishedPlayerRepository {
  private final DatabaseManager databaseManager;

  public VanishedPlayerRepository(DatabaseManager databaseManager) {
    this.databaseManager = databaseManager;
  }

  List<VanishedPlayerRecord> findAll() throws SQLException {
    try (var connection = databaseManager.getConnection();
        var statement =
            connection.prepareStatement(
                "SELECT playerId, flags, createdAtMs FROM vanished_players");
        var rows = statement.executeQuery()) {
      List<VanishedPlayerRecord> records = new ArrayList<>();
      while (rows.next()) {
        records.add(VanishedPlayerMapper.map(rows));
      }
      return records;
    }
  }

  // Enforce the staff membership requirement even if SQLite foreign keys are disabled.
  boolean insert(VanishedPlayerRecord record) throws SQLException {
    try (var connection = databaseManager.getConnection();
        var statement =
            connection.prepareStatement(
                """
            INSERT INTO vanished_players (playerId, flags, createdAtMs)
            SELECT ?, ?, ?
            WHERE EXISTS (SELECT 1 FROM staff_players WHERE mojang_id = ?)
            """)) {
      statement.setString(1, record.playerId().toString());
      statement.setLong(2, record.flags());
      statement.setLong(3, record.createdAtMs());
      statement.setString(4, record.playerId().toString());
      return statement.executeUpdate() == 1;
    }
  }

  void delete(UUID playerId) throws SQLException {
    try (var connection = databaseManager.getConnection();
        var statement =
            connection.prepareStatement("DELETE FROM vanished_players WHERE playerId = ?")) {
      statement.setString(1, playerId.toString());
      statement.executeUpdate();
    }
  }

  void updateFlags(UUID playerId, long flags) throws SQLException {
    try (var connection = databaseManager.getConnection();
        var statement =
            connection.prepareStatement(
                "UPDATE vanished_players SET flags = ? WHERE playerId = ?")) {
      statement.setLong(1, flags);
      statement.setString(2, playerId.toString());
      if (statement.executeUpdate() != 1) {
        throw new SQLException("Vanish record no longer exists: " + playerId);
      }
    }
  }

  Executor executor() {
    return databaseManager.getExecutor();
  }
}
