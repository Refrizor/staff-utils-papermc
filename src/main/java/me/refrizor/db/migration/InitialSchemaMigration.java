package me.refrizor.db.migration;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public class InitialSchemaMigration implements Migration {

  @Override
  public int version() {
    return 1;
  }

  @Override
  public String name() {
    return "initial_schema";
  }

  @Override
  public void apply(Connection connection) throws SQLException {
    try (Statement statement = connection.createStatement()) {
      statement.executeUpdate(
          """

            CREATE TABLE audit_logs (
            id UUID PRIMARY KEY,
            subjectActorId STRING NOT NULL,
            action STRING NOT NULL,
            worldName STRING NULL,
            result  STRING NOT NULL,
            reason  STRING NULL,
            metadata  STRING NULL,
            createdAtMs BIGINT NOT NULL
          );

          CREATE TABLE staff_players (
            mojang_id UUID PRIMARY KEY,
            mojang_username STRING NOT NULL,
            role STRING NOT NULL,
            added_at_ms BIGINT NOT NULL,
            added_by_mojang_id UUID NULL
          );
          CREATE INDEX idx_staff_player_role ON staff_players (role);

          CREATE TABLE staff_actions (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              player_uuid TEXT NOT NULL,
              action TEXT NOT NULL,
              created_at INTEGER NOT NULL
          );

          """);
    }
  }
}
